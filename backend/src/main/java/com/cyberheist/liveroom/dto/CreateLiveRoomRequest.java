package com.cyberheist.liveroom.dto;

/**
 * Host creation knobs for a live room (Phase 124). All fields are
 * optional: defaults are MEDIUM difficulty, SEQUENCE puzzles, and
 * five questions.
 */
public record CreateLiveRoomRequest(
        String difficulty,
        String puzzleType,
        Integer questionCount
) {
}
