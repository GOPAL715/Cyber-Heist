package com.cyberheist.player;

import com.cyberheist.achievement.PlayerAchievementRepository;
import com.cyberheist.player.dto.FlairResponse;
import java.util.Arrays;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Profile flair (Phase 16): earned titles and a chosen avatar.
 *
 * <p>Titles are presentation over achievements: ownership is derived from
 * unlocked achievement codes at read time, never stored as a second grant
 * to drift. Equipping is verified against that same derivation under the
 * profile lock, so a client cannot wear a title it has not earned — there
 * is no request shape that mints one. Avatars are validated against a
 * fixed service-side set for the same reason.
 */
@Service
public class ProfileFlairService {

    /** The avatar choices offered to every player. */
    static final List<String> AVATAR_OPTIONS = List.of("🕶️", "💻", "👾", "🤖", "👽", "🥷", "🦊", "🎧");

    private final PlayerProfileRepository profiles;
    private final PlayerAchievementRepository playerAchievements;

    public ProfileFlairService(PlayerProfileRepository profiles,
                               PlayerAchievementRepository playerAchievements) {
        this.profiles = profiles;
        this.playerAchievements = playerAchievements;
    }

    /** The full picker state: catalogue with ownership, options, and what is worn. */
    @Transactional(readOnly = true)
    public FlairResponse flair(UUID userId) {
        PlayerProfile profile = profiles.findByUserId(userId)
                .orElseThrow(() -> new IllegalStateException("Player profile not found for user " + userId));
        return flairResponse(profile, unlockedCodes(userId));
    }

    /** Equips an earned title. */
    @Transactional
    public FlairResponse equipTitle(UUID userId, String code) {
        PlayerTitle title = PlayerTitle.fromCode(code).orElseThrow(ProfileException::unknownTitle);
        PlayerProfile profile = profiles.findByUserIdForUpdate(userId)
                .orElseThrow(() -> new IllegalStateException("Player profile not found for user " + userId));
        if (!unlockedCodes(userId).contains(title.code())) {
            throw ProfileException.titleNotEarned();
        }
        profile.setTitleCode(title.code());
        profiles.save(profile);
        return flairResponse(profile, unlockedCodes(userId));
    }

    /** Clears the equipped title. */
    @Transactional
    public FlairResponse clearTitle(UUID userId) {
        PlayerProfile profile = profiles.findByUserIdForUpdate(userId)
                .orElseThrow(() -> new IllegalStateException("Player profile not found for user " + userId));
        profile.setTitleCode(null);
        profiles.save(profile);
        return flairResponse(profile, unlockedCodes(userId));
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
        return flairResponse(profile, unlockedCodes(userId));
    }

    /** Clears the avatar. */
    @Transactional
    public FlairResponse clearAvatar(UUID userId) {
        PlayerProfile profile = profiles.findByUserIdForUpdate(userId)
                .orElseThrow(() -> new IllegalStateException("Player profile not found for user " + userId));
        profile.setAvatarEmoji(null);
        profiles.save(profile);
        return flairResponse(profile, unlockedCodes(userId));
    }

    private Set<String> unlockedCodes(UUID userId) {
        return playerAchievements.findUnlockedCodes(userId).stream().collect(Collectors.toSet());
    }

    private FlairResponse flairResponse(PlayerProfile profile, Set<String> unlockedCodes) {
        List<FlairResponse.TitleView> titles = Arrays.stream(PlayerTitle.values())
                .map(title -> new FlairResponse.TitleView(
                        title.code(),
                        title.displayName(),
                        title.description(),
                        unlockedCodes.contains(title.code()),
                        title.code().equals(profile.getTitleCode())))
                .toList();
        return new FlairResponse(titles, AVATAR_OPTIONS, profile.getTitleCode(), profile.getAvatarEmoji());
    }
}
