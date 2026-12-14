package com.cyberheist.liveroom;

import com.cyberheist.liveroom.dto.CreateLiveRoomRequest;
import com.cyberheist.liveroom.dto.LiveRoomPlayerView;
import com.cyberheist.liveroom.dto.LiveRoomResponse;
import com.cyberheist.liveroom.dto.SubmitLiveRoomResult;
import com.cyberheist.mission.MissionDifficulty;
import com.cyberheist.player.PlayerProfileRepository;
import com.cyberheist.progression.LevelCurve;
import com.cyberheist.puzzle.GeneratedPuzzle;
import com.cyberheist.puzzle.PuzzleService;
import com.cyberheist.puzzle.PuzzleType;
import com.cyberheist.puzzle.dto.PuzzleChallengeView;
import com.cyberheist.user.UserRepository;
import java.security.SecureRandom;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Locale;
import java.util.UUID;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Live rooms (Phase 124): host-created, code-joined races through a
 * fixed run of generated puzzles, scored entirely server-side.
 *
 * <p>The room advances when every current player has answered the
 * live question; the advance, the finish and the awards all happen
 * under the room row lock, so concurrent submissions cannot
 * double-deal a question or pay prizes twice. Answers are judged
 * by regenerating the challenge from its stored seed - the client
 * never sees one. Correct answers score a base 100 plus up to 50
 * for speed; finishing pays participation and placement rewards
 * through the ordinary profile writers.
 */
@Service
public class LiveRoomService {

    private static final int MAX_PLAYERS = 50;
    private static final int MAX_QUESTIONS = 20;
    private static final int CODE_LENGTH = 6;
    private static final String CODE_ALPHABET = "ABCDEFGHJKMNPQRSTUVWXYZ23456789";
    private static final int BASE_POINTS = 100;
    private static final int SPEED_BONUS_MAX = 50;
    private static final long[] PLACEMENT_XP = {100, 60, 30};
    private static final long[] PLACEMENT_COINS = {50, 30, 15};

    private final LiveRoomRepository rooms;
    private final LiveRoomPlayerRepository players;
    private final PuzzleService puzzles;
    private final UserRepository users;
    private final PlayerProfileRepository profiles;
    private final LevelCurve levelCurve;
    private final Clock clock;
    private final SecureRandom codeRandom = new SecureRandom();

    @Autowired
    public LiveRoomService(LiveRoomRepository rooms,
                           LiveRoomPlayerRepository players,
                           PuzzleService puzzles,
                           UserRepository users,
                           PlayerProfileRepository profiles,
                           LevelCurve levelCurve) {
        this(rooms, players, puzzles, users, profiles, levelCurve, Clock.systemUTC());
    }

    LiveRoomService(LiveRoomRepository rooms,
                    LiveRoomPlayerRepository players,
                    PuzzleService puzzles,
                    UserRepository users,
                    PlayerProfileRepository profiles,
                    LevelCurve levelCurve,
                    Clock clock) {
        this.rooms = rooms;
        this.players = players;
        this.puzzles = puzzles;
        this.users = users;
        this.profiles = profiles;
        this.levelCurve = levelCurve;
        this.clock = clock;
    }

    @Transactional
    public LiveRoomResponse create(UUID hostId, CreateLiveRoomRequest request) {
        MissionDifficulty difficulty = parseDifficulty(request.difficulty());
        PuzzleType type = parseType(request.puzzleType());
        int questionCount = request.questionCount() == null ? 5
                : Math.max(1, Math.min(MAX_QUESTIONS, request.questionCount()));

        String code;
        do {
            code = generateCode();
        } while (rooms.existsByCode(code));

        LiveRoom room = new LiveRoom(UUID.randomUUID(), code, hostId, type, difficulty, questionCount);
        rooms.save(room);
        players.save(new LiveRoomPlayer(UUID.randomUUID(), room.getId(), hostId, displayNameOf(hostId), clock.instant()));
        return view(room, hostId);
    }

    @Transactional
    public LiveRoomResponse join(UUID userId, String rawCode) {
        LiveRoom room = requireRoom(normalize(rawCode));
        if (room.getStatus() == LiveRoomStatus.FINISHED) {
            throw LiveRoomException.alreadyFinished();
        }
        if (players.findByRoomIdAndUserId(room.getId(), userId).isEmpty()) {
            if (players.countByRoomId(room.getId()) >= MAX_PLAYERS) {
                throw LiveRoomException.roomFull();
            }
            players.save(new LiveRoomPlayer(UUID.randomUUID(), room.getId(), userId, displayNameOf(userId), clock.instant()));
        }
        return view(room, userId);
    }

    @Transactional(readOnly = true)
    public LiveRoomResponse view(UUID userId, String rawCode) {
        LiveRoom room = requireRoom(normalize(rawCode));
        if (players.findByRoomIdAndUserId(room.getId(), userId).isEmpty()) {
            throw LiveRoomException.notParticipant();
        }
        return view(room, userId);
    }

    @Transactional
    public LiveRoomResponse start(UUID userId, String rawCode) {
        LiveRoom room = requireRoomForUpdate(normalize(rawCode));
        requireHost(room, userId);
        if (room.getStatus() != LiveRoomStatus.WAITING) {
            throw LiveRoomException.alreadyStarted();
        }
        room.activate();
        dealNextQuestion(room, clock.instant());
        rooms.save(room);
        return view(room, userId);
    }

    @Transactional
    public SubmitLiveRoomResult submit(UUID userId, String rawCode, String answer) {
        LiveRoom room = requireRoomForUpdate(normalize(rawCode));
        LiveRoomPlayer player = players.findByRoomIdAndUserId(room.getId(), userId)
                .orElseThrow(LiveRoomException::notParticipant);
        if (room.getStatus() != LiveRoomStatus.ACTIVE) {
            throw LiveRoomException.notActive();
        }
        if (player.getLastAnsweredIndex() == room.getCurrentQuestionIndex()) {
            return new SubmitLiveRoomResult(false, 0, true, view(room, userId));
        }

        Instant now = clock.instant();
        GeneratedPuzzle generated = puzzles.regenerate(room.getPuzzleType(), room.getDifficulty(), room.getCurrentSeed());
        Instant deadline = room.getCurrentStartedAt().plus(generated.window());
        boolean correct = puzzles.isCorrect(room.getPuzzleType(), room.getDifficulty(), room.getCurrentSeed(), answer)
                && !now.isAfter(deadline);
        int points = 0;
        if (correct) {
            long remainingMillis = Math.max(0, Duration.between(now, deadline).toMillis());
            double fraction = Math.min(1.0, (double) remainingMillis / generated.window().toMillis());
            points = BASE_POINTS + (int) Math.round(SPEED_BONUS_MAX * fraction);
        }
        player.recordAnswer(room.getCurrentQuestionIndex(), correct, points);
        players.save(player);

        advanceIfComplete(room, now);
        rooms.save(room);
        return new SubmitLiveRoomResult(correct, points, false, view(room, userId));
    }

    @Transactional
    public LiveRoomResponse finish(UUID userId, String rawCode) {
        LiveRoom room = requireRoomForUpdate(normalize(rawCode));
        requireHost(room, userId);
        if (room.getStatus() != LiveRoomStatus.FINISHED) {
            room.finish();
            grantAwards(room);
            rooms.save(room);
        }
        return view(room, userId);
    }

    private void advanceIfComplete(LiveRoom room, Instant now) {
        List<LiveRoomPlayer> seated = players.findByRoomIdOrderByPointsDescCorrectCountDescDisplayNameAsc(room.getId());
        boolean everyoneAnswered = !seated.isEmpty() && seated.stream()
                .allMatch(player -> player.getLastAnsweredIndex() >= room.getCurrentQuestionIndex());
        if (!everyoneAnswered) {
            return;
        }
        if (room.getCurrentQuestionIndex() >= room.getQuestionCount()) {
            room.finish();
            grantAwards(room);
        } else {
            dealNextQuestion(room, now);
        }
    }

    private void dealNextQuestion(LiveRoom room, Instant now) {
        GeneratedPuzzle generated = puzzles.generate(room.getPuzzleType(), room.getDifficulty());
        room.dealQuestion(generated.seed(), UUID.randomUUID(), now);
    }

    private void grantAwards(LiveRoom room) {
        if (room.isAwardsGranted()) {
            return;
        }
        List<LiveRoomPlayer> standings = players.findByRoomIdOrderByPointsDescCorrectCountDescDisplayNameAsc(room.getId());
        for (int place = 0; place < standings.size(); place++) {
            LiveRoomPlayer player = standings.get(place);
            long placementXp = place < PLACEMENT_XP.length ? PLACEMENT_XP[place] : 0;
            long placementCoins = place < PLACEMENT_COINS.length ? PLACEMENT_COINS[place] : 0;
            long xp = 20 + 15L * player.getCorrectCount() + placementXp;
            long coins = 5L * player.getAnsweredCount() + 10L * player.getCorrectCount() + placementCoins;
            profiles.findByUserId(player.getUserId()).ifPresent(profile -> {
                int levelsGained = profile.addExperience(xp, levelCurve);
                profile.addCoins(coins);
                profile.addSkillPoints(levelsGained);
                profiles.save(profile);
            });
        }
        room.markAwardsGranted();
    }

    private LiveRoomResponse view(LiveRoom room, UUID userId) {
        List<LiveRoomPlayer> seated = players.findByRoomIdOrderByPointsDescCorrectCountDescDisplayNameAsc(room.getId());
        LiveRoomPlayer me = seated.stream().filter(p -> p.getUserId().equals(userId)).findFirst()
                .orElseThrow(LiveRoomException::notParticipant);

        PuzzleChallengeView challenge = null;
        Instant expiresAt = null;
        if (room.getStatus() == LiveRoomStatus.ACTIVE && room.getCurrentSeed() != null) {
            GeneratedPuzzle generated = puzzles.regenerate(room.getPuzzleType(), room.getDifficulty(), room.getCurrentSeed());
            expiresAt = room.getCurrentStartedAt().plus(generated.window());
            challenge = generated.viewOf(room.getCurrentPuzzleId(), room.getDifficulty(), room.getCurrentStartedAt(), expiresAt);
        }

        List<LiveRoomPlayerView> views = seated.stream()
                .map(p -> new LiveRoomPlayerView(p.getUserId(), p.getDisplayName(), p.getPoints(), p.getCorrectCount(), p.getAnsweredCount()))
                .toList();
        return new LiveRoomResponse(
                room.getCode(),
                room.getHostUserId(),
                room.getHostUserId().equals(userId),
                room.getStatus().name(),
                room.getPuzzleType().name(),
                room.getDifficulty().name(),
                room.getQuestionCount(),
                room.getCurrentQuestionIndex(),
                expiresAt,
                challenge,
                views,
                me.getLastAnsweredIndex() == room.getCurrentQuestionIndex() && room.getCurrentQuestionIndex() > 0,
                me.getPoints(),
                me.getCorrectCount(),
                me.getAnsweredCount());
    }

    private LiveRoom requireRoom(String code) {
        return rooms.findByCode(code).orElseThrow(LiveRoomException::roomNotFound);
    }

    private LiveRoom requireRoomForUpdate(String code) {
        return rooms.findByCodeForUpdate(code).orElseThrow(LiveRoomException::roomNotFound);
    }

    private static void requireHost(LiveRoom room, UUID userId) {
        if (!room.getHostUserId().equals(userId)) {
            throw LiveRoomException.onlyHost();
        }
    }

    private String displayNameOf(UUID userId) {
        return users.findById(userId).map(user -> user.getUsername()).orElse("Player");
    }

    private String generateCode() {
        StringBuilder code = new StringBuilder(CODE_LENGTH);
        for (int i = 0; i < CODE_LENGTH; i++) {
            code.append(CODE_ALPHABET.charAt(codeRandom.nextInt(CODE_ALPHABET.length())));
        }
        return code.toString();
    }

    private static String normalize(String code) {
        return code == null ? "" : code.trim().toUpperCase(Locale.ROOT);
    }

    private static MissionDifficulty parseDifficulty(String raw) {
        if (raw == null || raw.isBlank()) {
            return MissionDifficulty.MEDIUM;
        }
        try {
            return MissionDifficulty.valueOf(raw.trim().toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException unknown) {
            return MissionDifficulty.MEDIUM;
        }
    }

    private static PuzzleType parseType(String raw) {
        if (raw == null || raw.isBlank()) {
            return PuzzleType.SEQUENCE;
        }
        try {
            return PuzzleType.valueOf(raw.trim().toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException unknown) {
            return PuzzleType.SEQUENCE;
        }
    }
}
