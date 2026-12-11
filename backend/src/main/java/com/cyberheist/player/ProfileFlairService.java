package com.cyberheist.player;

import com.cyberheist.achievement.PlayerAchievementRepository;
import com.cyberheist.player.dto.FlairResponse;
import com.cyberheist.tournament.TournamentPrizeAwardRepository;
import com.cyberheist.tournament.TournamentService;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Profile flair (Phase 16, tournament titles Phase 19): earned titles and
 * a chosen avatar.
 *
 * <p>Titles are presentation over authoritative rows: ownership is derived
 * at read time from unlocked achievement codes and from settled
 * tournament prize awards, never stored as a second grant to drift.
 * Equipping is verified against that same derivation under the profile
 * lock, so a client cannot wear a title it has not earned — there is no
 * request shape that mints one, and a tournament title can only be worn
 * after a season actually settled with that player in the prizes.
 * Avatars are validated against a fixed service-side set for the same
 * reason.
 */
@Service
public class ProfileFlairService {

    /** The avatar choices offered to every player. */
    static final List<String> AVATAR_OPTIONS = List.of("🕶️", "💻", "👾", "🤖", "👽", "🥷", "🦊", "🎧");

    private final PlayerProfileRepository profiles;
    private final PlayerAchievementRepository playerAchievements;
    private final TournamentPrizeAwardRepository tournamentAwards;
    private final TournamentService tournaments;

    public ProfileFlairService(PlayerProfileRepository profiles,
                               PlayerAchievementRepository playerAchievements,
                               TournamentPrizeAwardRepository tournamentAwards,
                               TournamentService tournaments) {
        this.profiles = profiles;
        this.playerAchievements = playerAchievements;
        this.tournamentAwards = tournamentAwards;
        this.tournaments = tournaments;
    }

    /** The full picker state: catalogue with ownership, options, and what is worn. */
    @Transactional(readOnly = true)
    public FlairResponse flair(UUID userId) {
        PlayerProfile profile = profiles.findByUserId(userId)
                .orElseThrow(() -> new IllegalStateException("Player profile not found for user " + userId));
        return flairResponse(profile, ownedTitleCodes(userId));
    }

    /** Equips an earned title. */
    @Transactional
    public FlairResponse equipTitle(UUID userId, String code) {
        PlayerTitle title = PlayerTitle.fromCode(code).orElseThrow(ProfileException::unknownTitle);
        PlayerProfile profile = profiles.findByUserIdForUpdate(userId)
                .orElseThrow(() -> new IllegalStateException("Player profile not found for user " + userId));
        if (!ownedTitleCodes(userId).contains(title.code())) {
            throw ProfileException.titleNotEarned();
        }
        profile.setTitleCode(title.code());
        profiles.save(profile);
        return flairResponse(profile, ownedTitleCodes(userId));
    }

    /** Clears the equipped title. */
    @Transactional
    public FlairResponse clearTitle(UUID userId) {
        PlayerProfile profile = profiles.findByUserIdForUpdate(userId)
                .orElseThrow(() -> new IllegalStateException("Player profile not found for user " + userId));
        profile.setTitleCode(null);
        profiles.save(profile);
        return flairResponse(profile, ownedTitleCodes(userId));
    }

    /** Sets the avatar from the allowed set. */
    @Transactional
    public FlairResponse setAvatar(UUID userId, String emoji) {
        if (emoji == null || !AVATAR_OPTIONS.contains(emoji)) {
            throw ProfileException.invalidAvatar();
        }
        PlayerProfile profile = profiles.findByUserIdForUpdate(userId)
                .orElseThrow(() -> new IllegalStateException("Player profile not found for user " + userId));
        profile.setAvatarEmoji(emoji);
        profiles.save(profile);
        return flairResponse(profile, ownedTitleCodes(userId));
    }

    /** Clears the avatar. */
    @Transactional
    public FlairResponse clearAvatar(UUID userId) {
        PlayerProfile profile = profiles.findByUserIdForUpdate(userId)
                .orElseThrow(() -> new IllegalStateException("Player profile not found for user " + userId));
        profile.setAvatarEmoji(null);
        profiles.save(profile);
        return flairResponse(profile, ownedTitleCodes(userId));
    }

    /**
     * Every title code this player owns, derived from the rows that grant
     * them: unlocked achievements (Phase 16) plus settled tournament
     * finishes (Phase 19). A rank-1 prize also counts as a podium finish,
     * and three rank-1 prizes earn the three-time title.
     */
    private Set<String> ownedTitleCodes(UUID userId) {
        Set<String> owned = playerAchievements.findUnlockedCodes(userId).stream()
                .collect(Collectors.toCollection(HashSet::new));

        long championships = tournamentAwards.countByUserIdAndPrizeRank(userId, 1);
        if (championships >= 1) {
            owned.add(PlayerTitle.CIRCUIT_CHAMPION.code());
        }
        if (championships >= 3) {
            owned.add(PlayerTitle.THREE_TIME_CHAMPION.code());
        }
        if (tournamentAwards.existsByUserIdAndPrizeRankIn(userId, List.of(1, 2, 3))) {
            owned.add(PlayerTitle.PODIUM_FINISH.code());
        }
        if (tournaments.hasMvpSeason(userId)) {
            owned.add(PlayerTitle.SEASON_MVP.code());
        }
        return owned;
    }

    private FlairResponse flairResponse(PlayerProfile profile, Set<String> ownedTitleCodes) {
        List<FlairResponse.TitleView> titles = Arrays.stream(PlayerTitle.values())
                .map(title -> new FlairResponse.TitleView(
                        title.code(),
                        title.displayName(),
                        title.description(),
                        ownedTitleCodes.contains(title.code()),
                        title.code().equals(profile.getTitleCode())))
                .toList();
        return new FlairResponse(titles, AVATAR_OPTIONS, profile.getTitleCode(), profile.getAvatarEmoji());
    }
}
