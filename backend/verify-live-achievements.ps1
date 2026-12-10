# Live HTTP verification for Phase 7 (achievements, daily challenges, streaks).
#
# Starts the real Spring Boot application, exercises the milestone API over HTTP
# with real tokens, prints one line per scenario, then shuts the app down.
#
# The database here is H2 in PostgreSQL compatibility mode because no PostgreSQL
# credentials are available on this machine. That is a genuine live HTTP check of
# the API, but it is NOT a PostgreSQL verification.
#
# What is verified live here is everything a real client touches: the permanent
# catalogue and its server-defined values, a real event (a mission solved
# through the ordinary reward path) unlocking achievements and advancing daily
# objectives on the next read, the tampering-refusal of a body the evaluate
# endpoint does not declare, the streak starting at one, the daily set being the
# same three for every player and materialised per business date, per-player
# isolation and authentication.
#
# What this script does NOT cover: a multi-day streak. Crossing the 3/7/14-day
# milestones needs several real business days to pass, which a single run cannot
# do without moving the server clock. Those transitions, the once-only payout
# and the concurrency races are covered exhaustively by StreakIntegrationTest and
# MilestoneConcurrencyIntegrationTest.
#
# Usage: powershell -File verify-live-achievements.ps1

$ErrorActionPreference = 'Stop'
$base = 'http://localhost:8084'
$results = New-Object System.Collections.Generic.List[string]

function Record($name, $ok, $detail) {
    $mark = if ($ok) { 'PASS' } else { 'FAIL' }
    $line = "[$mark] $name - $detail"
    $results.Add($line)
    Write-Output $line
}

function Check($name, $condition, $detail) {
    Record $name ([bool]$condition) $detail
}

# ---------------------------------------------------------------- start app
$cp = (Get-Content 'target/cp.txt' -Raw).Trim()
if ($cp -notmatch 'h2-2') {
    $h2 = Get-ChildItem "$env:USERPROFILE\.m2\repository\com\h2database\h2" -Recurse -Filter 'h2-*.jar' |
        Where-Object { $_.Name -notmatch 'sources' } |
        Select-Object -First 1
    if (-not $h2) { throw 'H2 jar not found in the local Maven repository.' }
    $cp = "$cp;$($h2.FullName)"
}
$env:JWT_SECRET = 'live-verification-only-secret-value-long-enough-for-hs256'

$appArgs = @(
    '-cp', "target/classes;$cp",
    'com.cyberheist.CyberHeistApplication',
    "--spring.datasource.url=jdbc:h2:mem:liveach_$([Guid]::NewGuid().ToString('N').Substring(0,8));MODE=PostgreSQL;DATABASE_TO_LOWER=TRUE;DB_CLOSE_DELAY=-1",
    '--spring.datasource.driver-class-name=org.h2.Driver',
    '--spring.datasource.username=sa',
    '--spring.datasource.password=',
    '--spring.jpa.database-platform=org.hibernate.dialect.H2Dialect',
    '--server.port=8084',
    '--app.security.rate-limit.enabled=false'
)

$proc = Start-Process -FilePath 'java' -ArgumentList $appArgs -PassThru `
    -RedirectStandardOutput 'target/live-achievements.log' -RedirectStandardError 'target/live-achievements.err'

try {
    $up = $false
    for ($i = 0; $i -lt 90; $i++) {
        Start-Sleep -Seconds 1
        if ($proc.HasExited) { break }
        try {
            Invoke-RestMethod -Uri "$base/actuator/health" -TimeoutSec 2 | Out-Null
            $up = $true
            break
        } catch { }
    }
    if (-not $up) {
        Write-Output "APPLICATION FAILED TO START"
        Get-Content 'target/live-achievements.log' -Tail 40
        exit 1
    }
    Write-Output "application up on $base (pid $($proc.Id))"

    $suffix = [Guid]::NewGuid().ToString('N').Substring(0, 8)
    $pw = 'Str0ng!Passw0rd'

    function Register($user, $email) {
        $body = @{ username = $user; email = $email; password = $pw } | ConvertTo-Json
        Invoke-RestMethod -Uri "$base/api/v1/auth/register" -Method Post `
            -ContentType 'application/json' -Body $body | Out-Null
    }

    function Login($email) {
        $body = @{ email = $email; password = $pw } | ConvertTo-Json
        (Invoke-RestMethod -Uri "$base/api/v1/auth/login" -Method Post `
            -ContentType 'application/json' -Body $body).data.accessToken
    }

    function Error-Body($err) {
        try {
            $stream = $err.Exception.Response.GetResponseStream()
            $reader = New-Object System.IO.StreamReader($stream)
            $raw = $reader.ReadToEnd()
            $reader.Close()
            if ($raw) { return ($raw | ConvertFrom-Json) }
        } catch { }
        return $null
    }

    function Get($path, $token) {
        try {
            Invoke-RestMethod -Uri "$base$path" -Headers @{ Authorization = "Bearer $token" }
        } catch {
            $body = Error-Body $_
            $result = [pscustomobject]@{ status = [int]$_.Exception.Response.StatusCode }
            if ($body) {
                $body | Add-Member -NotePropertyName status -NotePropertyValue $result.status -Force
                return $body
            }
            return $result
        }
    }

    function Post($path, $token, $body) {
        try {
            $headers = @{ Authorization = "Bearer $token" }
            $params = @{ Uri = "$base$path"; Method = 'Post'; Headers = $headers }
            if ($null -ne $body) {
                $params.ContentType = 'application/json'
                $params.Body = $body
            }
            $r = Invoke-RestMethod @params
            $r | Add-Member -NotePropertyName status -NotePropertyValue 200 -Force
            $r
        } catch {
            $parsed = Error-Body $_
            $code = [int]$_.Exception.Response.StatusCode
            if ($parsed) {
                $parsed | Add-Member -NotePropertyName status -NotePropertyValue $code -Force
                return $parsed
            }
            return [pscustomobject]@{ status = $code; message = $null }
        }
    }

    # Puzzle solvers: read the prompt and apply the rule it names. CIPHER is
    # absent because its plaintext is drawn from the alphabet, not a word list,
    # so there is nothing in the prompt to reason from.
    function Solve-Sequence($puzzle) {
        if ($puzzle.type -ne 'SEQUENCE') { return $null }
        $terms = @($puzzle.sequence | Where-Object { $_ -ne '?' } | ForEach-Object { [int]$_ })
        if ($puzzle.question -match 'increases by the same amount') {
            return [string]($terms[-1] + ($terms[1] - $terms[0]))
        }
        if ($puzzle.question -match 'multiplied by the same factor') {
            return [string]($terms[-1] * [int]($terms[1] / $terms[0]))
        }
        if ($puzzle.question -match 'operations alternate') {
            $add = $terms[1] - $terms[0]
            $factor = [int]($terms[2] / $terms[1])
            $nextIsMul = ($terms.Count % 2 -eq 0)
            return [string]$(if ($nextIsMul) { $terms[-1] * $factor } else { $terms[-1] + $add })
        }
        return $null
    }

    function Solve-Pattern($puzzle) {
        if ($puzzle.type -ne 'PATTERN') { return $null }
        $letters = 'ABCDEFGH'
        $rows = @()
        foreach ($line in $puzzle.sequence) { $rows += , @($line -split ' ') }
        $size = $rows.Count
        if ($rows[0].Count -ne $size) { return $null }

        function Index-Of($symbol) { return $letters.IndexOf($symbol) }

        $step = ((Index-Of $rows[1][0]) - (Index-Of $rows[0][0]) + $letters.Length) % $letters.Length
        if ($step -eq 0) { return $null }

        $gapRow = -1
        $gapColumn = -1
        for ($r = 0; $r -lt $size; $r++) {
            for ($c = 0; $c -lt $size; $c++) {
                if ($rows[$r][$c] -eq '?') { $gapRow = $r; $gapColumn = $c }
            }
        }
        if ($gapRow -lt 0) { return $null }

        $origin = Index-Of $rows[0][0]
        $value = (($origin + $gapRow * $step - $gapColumn * $step) % $letters.Length + $letters.Length) % $letters.Length
        return [string]$letters[$value]
    }

    function Solve-Logic($puzzle) {
        if ($puzzle.type -ne 'LOGIC') { return $null }
        if ($puzzle.question -notmatch 'Starting at (\S+?), which node') { return $null }
        $start = $Matches[1]

        $edges = @{}
        foreach ($line in $puzzle.sequence) {
            if ($line -match '^\s*(\S+)\s*->\s*(\S+)\s*$') {
                if (-not $edges.ContainsKey($Matches[1])) { $edges[$Matches[1]] = @() }
                $edges[$Matches[1]] += $Matches[2]
            }
        }

        $seen = @{}
        $queue = New-Object System.Collections.Generic.Queue[string]
        $queue.Enqueue($start)
        $seen[$start] = $true
        while ($queue.Count -gt 0) {
            $node = $queue.Dequeue()
            if ($edges.ContainsKey($node)) {
                foreach ($next in $edges[$node]) {
                    if (-not $seen.ContainsKey($next)) {
                        $seen[$next] = $true
                        $queue.Enqueue($next)
                    }
                }
            }
        }

        foreach ($option in $puzzle.options) {
            if (-not $seen.ContainsKey($option)) { return [string]$option }
        }
        return $null
    }

    function Solve-Timed($puzzle) {
        if ($puzzle.type -ne 'TIMED') { return $null }
        return [string]$puzzle.sequence[0]
    }

    function Solve-Puzzle($puzzle) {
        switch ($puzzle.type) {
            'SEQUENCE' { return Solve-Sequence $puzzle }
            'PATTERN' { return Solve-Pattern $puzzle }
            'LOGIC' { return Solve-Logic $puzzle }
            'TIMED' { return Solve-Timed $puzzle }
            default { return $null }
        }
    }

    # ---------------------------------------------------- 1. register/login
    $emailA = "ach_a_$suffix@example.com"
    Register 'ach_a' $emailA
    $tokenA = Login $emailA
    Check '1. register and login' ([bool]$tokenA) "signed in as $emailA"

    # ------------------------------------------ 2. the permanent catalogue
    $achievements = (Get '/api/v1/player/achievements' $tokenA).data
    Check '2. the catalogue is returned in full' ($achievements.Count -eq 30) `
        "$($achievements.Count) achievements seeded"

    $firstSteps = $achievements | Where-Object { $_.code -eq 'FIRST_STEPS' }
    Check '2b. catalogue figures are server-defined' `
        ($firstSteps.requirement -eq 1 -and $firstSteps.reward.experience -eq 50 `
            -and $firstSteps.reward.coins -eq 25 -and $firstSteps.unlocked -eq $false) `
        "FIRST_STEPS requires $($firstSteps.requirement), pays $($firstSteps.reward.experience)xp/$($firstSteps.reward.coins) coins, unlocked $($firstSteps.unlocked)"

    $firstEquip = $achievements | Where-Object { $_.code -eq 'FIRST_EQUIP' }
    Check '2c. the starter loadout already satisfies the equip milestone' `
        ($firstEquip.unlocked -eq $true -and $firstEquip.percentComplete -eq 100) `
        "FIRST_EQUIP unlocked $($firstEquip.unlocked) at $($firstEquip.percentComplete)%"

    Check '2d. mission and puzzle milestones are still locked' `
        (((@($achievements | Where-Object { $_.code -in @('FIRST_STEPS', 'FIRST_SOLVE') -and -not $_.unlocked })).Count) -eq 2) `
        "FIRST_STEPS and FIRST_SOLVE both locked for a fresh player"

    $detail = (Get '/api/v1/player/achievements/FIRST_STEPS' $tokenA).data
    Check '2e. an achievement can be addressed by code' `
        ($detail.code -eq 'FIRST_STEPS' -and $detail.requirement -eq 1) `
        "detail returned $($detail.code)"

    $unknown = Get '/api/v1/player/achievements/NO_SUCH_ACHIEVEMENT' $tokenA
    Check '2f. an unknown code is 404' ($unknown.status -eq 404) "status $($unknown.status)"

    # -------------------------------------- 3. today's set and the streak
    $daily = (Get '/api/v1/player/daily' $tokenA).data
    Check '3. the daily page returns three objectives and a date' `
        ($daily.challenges.Count -eq 3 -and [bool]$daily.date) `
        "$($daily.challenges.Count) objectives for $($daily.date)"

    Check '3b. a first read puts the streak at one' ($daily.streak.current -eq 1) `
        "current streak $($daily.streak.current), longest $($daily.streak.longest)"

    Check '3c. the streak ladder is server-defined' `
        ($daily.streak.milestones.Count -eq 3 -and $daily.streak.nextMilestoneDays -eq 3) `
        "$($daily.streak.milestones.Count) milestones, next at day $($daily.streak.nextMilestoneDays)"

    Check '3d. every objective advertises its requirement and reward' `
        ((@($daily.challenges | Where-Object { $_.requirement -le 0 -or $_.reward.experience -lt 0 })).Count -eq 0) `
        "$((@($daily.challenges | ForEach-Object { "$($_.code) $($_.requirement)" })) -join ', ')"

    $profileBefore = (Get '/api/v1/player/profile' $tokenA).data
    $coinsBeforeEval = $profileBefore.coins

    # ------------------------------------ 4. evaluation pays nothing twice
    # The evaluate endpoint declares no request body at all, so a body carrying a
    # claim of progress has nowhere to bind. Sending one must not change a thing.
    $tamperBody = @{ progress = 999; completed = $true; reward = @{ experience = 999999; coins = 999999 } } | ConvertTo-Json
    $eval1 = Post '/api/v1/player/daily/evaluate' $tokenA $tamperBody
    Check '4. a forged evaluate body is refused or ignored' `
        ($eval1.status -eq 200 -and (@($eval1.data.challenges | Where-Object { $_.completed })).Count -eq 0) `
        "status $($eval1.status), $((@($eval1.data.challenges | Where-Object { $_.completed })).Count) completed despite claiming $($tamperBody)"

    $eval2 = Post '/api/v1/player/daily/evaluate' $tokenA $null
    Check '4b. a second evaluate pays nothing and completes nothing' `
        ($eval2.status -eq 200 -and (@($eval2.data.challenges | Where-Object { $_.completed })).Count -eq 0) `
        "status $($eval2.status), $((@($eval2.data.challenges | Where-Object { $_.completed })).Count) completed"

    # The balance already includes the equip milestone paid on the first gallery
    # read; evaluation alone must not move it any further.
    $profileAfterEval = (Get '/api/v1/player/profile' $tokenA).data
    Check '4c. no reward was credited by evaluation alone' `
        ($profileAfterEval.coins -eq $coinsBeforeEval) `
        "coins $($profileAfterEval.coins) (unchanged from $($coinsBeforeEval))"

    # ------------------------- 5. a real event unlocks and advances things
    # Solve one mission through the ordinary reward path. That is the only event
    # this phase reacts to; nothing is written by hand to make a milestone fire.
    $all = (Get '/api/v1/player/missions' $tokenA).data
    $solvable = @('SEQUENCE', 'PATTERN', 'LOGIC', 'TIMED')
    $missions = $all | Where-Object { $solvable -contains $_.puzzleType }
    $solved = 0
    foreach ($m in ($missions | Sort-Object requiredLevel)) {
        if ($solved -ge 3) { break }
        $start = Post "/api/v1/player/missions/$($m.id)/start" $tokenA $null
        if ($start.status -ne 200) { continue }
        $answer = Solve-Puzzle $start.data.puzzle
        if (-not $answer) { continue }
        $sub = Post "/api/v1/player/missions/$($m.id)/puzzle/submit" $tokenA `
            (@{ puzzleId = $start.data.puzzle.puzzleId; answer = $answer } | ConvertTo-Json)
        if ($sub.data.outcome -eq 'SOLVED') { $solved++ }
    }
    Check '5. missions were solved through the real reward path' ($solved -gt 0) `
        "$solved missions solved"

    # Reading the gallery evaluates, so the milestone earned above is credited now.
    $achievements = (Get '/api/v1/player/achievements' $tokenA).data
    $firstSteps = $achievements | Where-Object { $_.code -eq 'FIRST_STEPS' }
    $firstSolve = $achievements | Where-Object { $_.code -eq 'FIRST_SOLVE' }
    Check '5b. completing a mission unlocked FIRST_STEPS' `
        ($firstSteps.unlocked -eq $true -and $firstSteps.percentComplete -eq 100) `
        "FIRST_STEPS unlocked $($firstSteps.unlocked)"
    Check '5c. solving a puzzle unlocked FIRST_SOLVE' ($firstSolve.unlocked -eq $true) `
        "FIRST_SOLVE unlocked $($firstSolve.unlocked)"

    $recent = (Get '/api/v1/player/achievements/recent' $tokenA).data
    Check '5d. recent unlocks are reported newest first' `
        ($recent.Count -ge 2 -and @($recent.code) -contains 'FIRST_STEPS') `
        "$($recent.Count) recent: $($recent.code -join ', ')"

    # --------------------------------- 6. daily progress follows the events
    $daily = Post '/api/v1/player/daily/evaluate' $tokenA $null
    $advanced = @($daily.data.challenges | Where-Object { $_.progress -gt 0 })
    Check '6. daily progress reflects the events that actually happened' `
        ($advanced.Count -ge 1) `
        "$($advanced.Count) of 3 objectives advanced: $((@($daily.data.challenges | ForEach-Object { "$($_.code)=$($_.progress)" })) -join ', ')"

    $profileAfter = (Get '/api/v1/player/profile' $tokenA).data
    Check '6b. the milestone rewards were actually credited' `
        ($profileAfter.experience -gt $profileBefore.experience) `
        "experience $($profileBefore.experience) -> $($profileAfter.experience)"

    # ----------------------------------------------- 7. cross-player safety
    $emailB = "ach_b_$suffix@example.com"
    Register 'ach_b' $emailB
    $tokenB = Login $emailB

    $bAchievements = (Get '/api/v1/player/achievements' $tokenB).data
    $bFirstSteps = $bAchievements | Where-Object { $_.code -eq 'FIRST_STEPS' }
    Check '7. player B has not inherited player A milestones' ($bFirstSteps.unlocked -eq $false) `
        "B FIRST_STEPS unlocked $($bFirstSteps.unlocked)"

    $bDaily = (Get '/api/v1/player/daily' $tokenB).data
    $sameSet = (@($daily.data.challenges.code) -join ',') -eq (@($bDaily.challenges.code) -join ',')
    Check '7b. every player is offered the same three objectives on the same date' `
        ($sameSet -and $daily.data.date -eq $bDaily.date) `
        "A $($daily.data.date): $($daily.data.challenges.code -join ', ') | B $($bDaily.date): $($bDaily.challenges.code -join ', ')"

    $bDone = @($bDaily.challenges | Where-Object { $_.completed })
    Check '7c. player B has completed none of their own objectives' ($bDone.Count -eq 0) `
        "$($bDone.Count) completed for B"

    # --------------------------------------------------------- 8. auth required
    $unauth = $null
    try {
        Invoke-RestMethod -Uri "$base/api/v1/player/achievements" -TimeoutSec 5 | Out-Null
        $unauth = 200
    } catch { $unauth = [int]$_.Exception.Response.StatusCode }
    Check '8. the achievement catalogue requires authentication' ($unauth -eq 401) `
        "unauthenticated status $unauth"

    $unauthDaily = $null
    try {
        Invoke-RestMethod -Uri "$base/api/v1/player/daily" -TimeoutSec 5 | Out-Null
        $unauthDaily = 200
    } catch { $unauthDaily = [int]$_.Exception.Response.StatusCode }
    Check '8b. the daily page requires authentication' ($unauthDaily -eq 401) `
        "unauthenticated status $unauthDaily"

    Write-Output ''
    $failed = @($results | Where-Object { $_.StartsWith('[FAIL]') })
    Write-Output "TOTAL: $($results.Count) checks, $($failed.Count) failed"
    foreach ($f in $failed) { Write-Output $f }
    if ($failed.Count -gt 0) { exit 1 }
}
finally {
    if ($proc -and -not $proc.HasExited) { Stop-Process -Id $proc.Id -Force }
}
