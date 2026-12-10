package com.cyberheist.player.dto;

import java.util.List;

/**
 * Everything the profile flair picker needs in one round trip: the title
 * catalogue with ownership and the equipped mark, the avatar choices, and
 * what is currently worn.
 */
public record FlairResponse(
        List<TitleView> titles,
        List<String> avatarOptions,
        String currentTitleCode,
        String currentAvatarEmoji
) {

    public record TitleView(
            String code,
            String name,
            String description,
            boolean owned,
            boolean equipped
    ) {
    }
}
