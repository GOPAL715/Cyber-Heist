package com.cyberheist.boss;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.cyberheist.bonus.PlayerBonusService;
import com.cyberheist.energy.EnergyService;
import com.cyberheist.game.PlayerMilestoneService;
import com.cyberheist.mission.MissionDifficulty;
import com.cyberheist.player.PlayerProfile;
import com.cyberheist.puzzle.GeneratedPuzzle;
import com.cyberheist.puzzle.PuzzleAttempt;
import com.cyberheist.puzzle.PuzzleAttemptRepository;
import com.cyberheist.puzzle.PuzzleAttemptStatus;
import com.cyberheist.puzzle.PuzzleChallenge;
import com.cyberheist.puzzle.PuzzleService;
import com.cyberheist.puzzle.PuzzleType;
import com.cyberheist.reward.RewardService;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InOrder;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

/**
 * Pins the order the boss submission path takes its locks in, and the rule that
 * only the request that wins the transition to {@code SUCCEEDED} counts a puzzle.
 *
 * <p>The daily puzzle total is credited from the same place the stage is accepted,
 * so the order of the locks is what makes the total safe: the profile, then the
 * encounter, then the puzzle, and only then the count. Two submissions for one
 * stage therefore serialise on the puzzle row, and the second one finds the
 * puzzle already answered and never reaches the counting call at all.
 *
 * <p>This is the unit-level counterpart to the integration suite that drives the
 * same races over real HTTP. It exists to pin the <em>order</em>, which an
 * integration test can only observe as an outcome.
 */
@ExtendWith(MockitoExtension.class)
class BossEncounterServiceLockOrderTest {

    private static final UUID USER = UUID.fromString("11111111-1111-4111-8111-111111111111");
    private static final UUID BOSS = UUID.fromString("22222222-2222-4222-8222-222222222222");
    private static final UUID ENCOUNTER = UUID.fromString("33333333-3333-4333-8333-333333333333");
    private static final UUID PUZZLE = UUID.fromString("44444444-4444-4444-8444-444444444444");

    private static final Instant NOW = Instant.parse("2026-03-01T12:00:00Z");

    @Mock private BossRepository bossRepository;
    @Mock private BossStageRepository stageRepository;
    @Mock private BossEncounterRepository encounterRepository;
    @Mock private PuzzleAttemptRepository puzzleRepository;
    @Mock private PuzzleService puzzleService;
    @Mock private RewardService rewardService;
    @Mock private PlayerBonusService bonusService;
    @Mock private EnergyService energyService;
    @Mock private PlayerMilestoneService milestoneService;

    private BossEncounterService service() {
        return new BossEncounterService(bossRepository, stageRepository, encounterRepository,
                puzzleRepository, puzzleService, rewardService, bonusService, energyService,
                milestoneService, Clock.fixed(NOW, ZoneOffset.UTC));
    }

    @Test
    @DisplayName("the count is taken after the profile, the encounter and the puzzle are locked")
    void countComesAfterTheThreeLocks() {
        Boss boss = org.mockito.Mockito.mock(Boss.class);
        BossEncounter encounter = org.mockito.Mockito.mock(BossEncounter.class);
        BossStage stage = org.mockito.Mockito.mock(BossStage.class);
        PuzzleAttempt puzzle = org.mockito.Mockito.mock(PuzzleAttempt.class);
        PlayerProfile profile = org.mockito.Mockito.mock(PlayerProfile.class);

        when(energyService.lockAndRefresh(USER)).thenReturn(profile);
        when(encounterRepository.findActiveForUpdate(USER)).thenReturn(Optional.of(encounter));
        when(encounter.getId()).thenReturn(ENCOUNTER);
        when(encounter.getCurrentStage()).thenReturn(1);
        when(encounter.getBossId()).thenReturn(BOSS);
        when(encounter.isExpiredAt(NOW)).thenReturn(false);
        when(bossRepository.findById(BOSS)).thenReturn(Optional.of(boss));
        when(boss.getStageCount()).thenReturn(3);
        when(boss.getId()).thenReturn(BOSS);
        when(boss.getName()).thenReturn("The Firewall");
        when(boss.getDifficulty()).thenReturn(MissionDifficulty.EASY);
        when(puzzleRepository.findByPuzzleIdForUpdate(PUZZLE)).thenReturn(Optional.of(puzzle));
        when(puzzle.getUserId()).thenReturn(USER);
        when(puzzle.getBossEncounterId()).thenReturn(ENCOUNTER);
        when(puzzle.getAttemptNumber()).thenReturn(1);
        when(puzzle.getStatus()).thenReturn(PuzzleAttemptStatus.ACTIVE);
        when(puzzle.isExpiredAt(NOW)).thenReturn(false);
        when(puzzleService.isCorrect(any(), any(), any(Long.class), any())).thenReturn(true);
        when(stageRepository.findByBossIdAndStageNumber(any(), anyInt())).thenReturn(Optional.of(stage));
        when(stage.getDamageValue()).thenReturn(20);
        when(stage.getPuzzleType()).thenReturn(PuzzleType.PATTERN);
        when(stage.getDifficulty()).thenReturn(MissionDifficulty.EASY);
        when(stage.getTimeLimitSeconds()).thenReturn(120);
        when(puzzleService.generate(any(), any())).thenReturn(generated());

        service().submitStage(USER, new com.cyberheist.boss.dto.BossStageSubmission(PUZZLE, "42"));

        InOrder order = inOrder(energyService, encounterRepository, puzzleRepository, milestoneService);
        order.verify(energyService).lockAndRefresh(USER);
        order.verify(encounterRepository).findActiveForUpdate(USER);
        order.verify(puzzleRepository).findByPuzzleIdForUpdate(PUZZLE);
        // The count is taken last, while every one of those locks is still held.
        order.verify(milestoneService).bossStageSolved(USER);
    }

    @Test
    @DisplayName("a stage that has already been answered never reaches the count")
    void spentPuzzleNeverCounts() {
        Boss boss = org.mockito.Mockito.mock(Boss.class);
        BossEncounter encounter = org.mockito.Mockito.mock(BossEncounter.class);
        PuzzleAttempt puzzle = org.mockito.Mockito.mock(PuzzleAttempt.class);
        PlayerProfile profile = org.mockito.Mockito.mock(PlayerProfile.class);

        when(energyService.lockAndRefresh(USER)).thenReturn(profile);
        when(encounterRepository.findActiveForUpdate(USER)).thenReturn(Optional.of(encounter));
        when(encounter.getId()).thenReturn(ENCOUNTER);
        when(encounter.getCurrentStage()).thenReturn(1);
        when(encounter.getBossId()).thenReturn(BOSS);
        when(encounter.isExpiredAt(NOW)).thenReturn(false);
        when(bossRepository.findById(BOSS)).thenReturn(Optional.of(boss));
        when(boss.getId()).thenReturn(BOSS);
        when(boss.getStageCount()).thenReturn(3);
        when(boss.getName()).thenReturn("The Firewall");
        when(boss.getDifficulty()).thenReturn(MissionDifficulty.EASY);
        when(puzzleRepository.findByPuzzleIdForUpdate(PUZZLE)).thenReturn(Optional.of(puzzle));
        when(puzzle.getUserId()).thenReturn(USER);
        when(puzzle.getBossEncounterId()).thenReturn(ENCOUNTER);
        when(puzzle.getAttemptNumber()).thenReturn(1);
        // The answer was already given, so the stage is spent.
        when(puzzle.getStatus()).thenReturn(PuzzleAttemptStatus.SUCCEEDED);
        when(stageRepository.findByBossIdAndStageNumber(any(), anyInt())).thenReturn(Optional.empty());

        service().submitStage(USER, new com.cyberheist.boss.dto.BossStageSubmission(PUZZLE, "42"));

        verify(milestoneService, never()).bossStageSolved(any());
        verify(puzzleService, never()).isCorrect(any(), any(), any(Long.class), any());
    }

    private GeneratedPuzzle generated() {
        return new GeneratedPuzzle(7L,
                new PuzzleChallenge(PuzzleType.PATTERN, "title", "question",
                        List.of("1", "2"), List.of(), "42"),
                Duration.ofMinutes(2));
    }
}
