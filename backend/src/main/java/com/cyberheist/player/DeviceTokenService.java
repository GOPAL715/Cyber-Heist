package com.cyberheist.player;

import java.util.Set;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Push-token registration (Phase 128). Re-registering the same
 * token for the same account is an idempotent refresh; each account
 * keeps at most five devices, oldest evicted first - a forgotten
 * phone should not receive another season of streak reminders.
 */
@Service
public class DeviceTokenService {

    private static final int MAX_DEVICES_PER_USER = 5;
    private static final Set<String> KNOWN_PLATFORMS = Set.of("ANDROID", "IOS");

    private final DeviceTokenRepository repository;

    public DeviceTokenService(DeviceTokenRepository repository) {
        this.repository = repository;
    }

    @Transactional
    public void register(UUID userId, String rawToken, String rawPlatform) {
        String token = rawToken == null ? "" : rawToken.trim();
        if (token.isEmpty() || token.length() > 512) {
            throw ProfileException.invalidDeviceToken();
        }
        String platform = normalizePlatform(rawPlatform);

        repository.findByUserIdAndToken(userId, token).ifPresentOrElse(
                existing -> {
                    existing.refreshPlatform(platform);
                    repository.save(existing);
                },
                () -> {
                    repository.save(new DeviceToken(UUID.randomUUID(), userId, token, platform));
                    trimToLimit(userId);
                });
    }

    private void trimToLimit(UUID userId) {
        long count = repository.countByUserId(userId);
        if (count <= MAX_DEVICES_PER_USER) {
            return;
        }
        var oldestFirst = repository.findByUserIdOrderByCreatedAtAsc(userId);
        int excess = (int) (count - MAX_DEVICES_PER_USER);
        repository.deleteAll(oldestFirst.subList(0, excess));
    }

    private static String normalizePlatform(String raw) {
        if (raw == null) {
            return "ANDROID";
        }
        String normalized = raw.trim().toUpperCase(java.util.Locale.ROOT);
        return KNOWN_PLATFORMS.contains(normalized) ? normalized : "ANDROID";
    }
}
