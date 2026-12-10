package com.cyberheist.mission;

import com.cyberheist.bonus.PlayerBonusService;
import com.cyberheist.energy.EnergyService;
import com.cyberheist.exception.MissionAlreadyCompletedException;
import com.cyberheist.exception.PuzzleAlreadySubmittedException;
import com.cyberheist.game.PlayerMilestoneService;
import com.cyberheist.player.PlayerProfile;
import com.cyberheist.player.PlayerProfileRepository;
import com.cyberheist.puzzle.PuzzleAttempt;
import com.cyberheist.puzzle.PuzzleAttemptRepository;
import com.cyberheist.puzzle.PuzzleAttemptStatus;
import com.cyberheist.puzzle.PuzzleService;
import com.cyberheist.reward.RewardService;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InOrder;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.when;

/**
 * Pins the one lock order every mutating mission path must take: player profile,
 * then mission progress, then puzzle attempt.
 *
 * <p>Starting a mission rewrites the player's previous puzzles while holding the
 * progress row, and submitting a puzzle rewrites the progress row. If a
 * submission locked the puzzle before the progress row, a start and a submission
 * racing over the same mission would each hold what the other needs - the exact
 * shape of a deadlock. These tests fail if either path's order is ever flipped
 * back.
 */
@ExtendWith(MockitoExtension.class)
class MissionServiceLockOrderTest {

    private static final UUID USER = UUID.fromString("11111111-1111-4111-8111-111111111111");
    private static final UUID MISSION = UUID.fromString("22222222-2222-4222-8222-222222222222");
    private static final UUID PUZZLE = UUID.fromString("33333333-3333-4333-8333-333333333333");

    @Mock private MissionRepository missionRepository;
    @Mock private MissionProgressRepository progressRepository;
    @Mock private PlayerProfileRepository profileRepository;
    @Mock private PuzzleAttemptRepository puzzleRepository;
    @Mock private RewardService rewardService;
    @Mock private PuzzleService puzzleService;
    @Mock private EnergyService energyService;
    @Mock private PlayerBonusService playerBonusService;
    @Mock private PlayerMilestoneService milestoneService;

    private MissionService service() {
        return new MissionService(missionRepository, progressRepository, profileRepository,
                puzzleRepository, rewardService, puzzleService, energyService,
                playerBonusService, milestoneService);
    }

    @Test
    @DisplayName("submit locks the profile, then the progress row, then the puzzle")
    void submitTakesLocksInTheSharedOrder() {
        Mission mission = org.mockito.Mockito.mock(Mission.class);
        PuzzleAttempt puzzle = org.mockito.Mockito.mock(PuzzleAttempt.class);
        MissionProgress progress = org.mockito.Mockito.mock(MissionProgress.class);
        PlayerProfile profile = org.mockito.Mockito.mock(PlayerProfile.class);

        when(missionRepository.findById(MISSION)).thenReturn(Optional.of(mission));
        when(puzzleRepository.findByPuzzleId(PUZZLE)).thenReturn(Optional.of(puzzle));
        when(puzzle.getUserId()).thenReturn(USER);
        when(puzzle.getMissionId()).thenReturn(MISSION);
        when(energyService.lockAndRefresh(USER)).thenReturn(profile);
        when(progressRepository.findByUserIdAndMissionIdForUpdate(USER, MISSION))
                .thenReturn(Optional.of(progress));
        when(progress.getStatus()).thenReturn(MissionStatus.IN_PROGRESS);
        when(puzzleRepository.findByPuzzleIdForUpdate(PUZZLE)).thenReturn(Optional.of(puzzle));
        when(puzzle.getStatus()).thenReturn(PuzzleAttemptStatus.EXPIRED);

        // A spent puzzle is a conflict, which stops the call right after the
        // third lock - far enough to observe the whole order.
        assertThatThrownBy(() -> service().submitPuzzle(USER, MISSION, PUZZLE, "any"))
                .isInstanceOf(PuzzleAlreadySubmittedException.class);

        InOrder order = inOrder(puzzleRepository, energyService, progressRepository);
        order.verify(puzzleRepository).findByPuzzleId(PUZZLE);
        order.verify(energyService).lockAndRefresh(USER);
        order.verify(progressRepository).findByUserIdAndMissionIdForUpdate(USER, MISSION);
        order.verify(puzzleRepository).findByPuzzleIdForUpdate(PUZZLE);
    }

    @Test
    @DisplayName("start locks the profile before the progress row")
    void startTakesLocksInTheSharedOrder() {
        Mission mission = org.mockito.Mockito.mock(Mission.class);
        MissionProgress progress = org.mockito.Mockito.mock(MissionProgress.class);
        PlayerProfile profile = org.mockito.Mockito.mock(PlayerProfile.class);

        when(missionRepository.findById(MISSION)).thenReturn(Optional.of(mission));
        when(mission.isActive()).thenReturn(true);
        when(mission.isUnlockedFor(anyInt())).thenReturn(true);
        when(energyService.lockAndRefresh(USER)).thenReturn(profile);
        when(progressRepository.findByUserIdAndMissionIdForUpdate(USER, MISSION))
                .thenReturn(Optional.of(progress));
        when(progress.getStatus()).thenReturn(MissionStatus.COMPLETED);

        // An already-completed mission stops the call right after the two locks,
        // which is exactly as far as this test needs to look.
        assertThatThrownBy(() -> service().startMission(USER, MISSION))
                .isInstanceOf(MissionAlreadyCompletedException.class);

        InOrder order = inOrder(energyService, progressRepository);
        order.verify(energyService).lockAndRefresh(USER);
        order.verify(progressRepository).findByUserIdAndMissionIdForUpdate(USER, MISSION);
    }
}
