package com.cyberheist.duel.dto;

/**
 * Outcome of a submission from the submitter's point of view.
 *
 * <p>{@code WAITING_FOR_OPPONENT} means the answer was correct and the duel
 * is theirs to lose by not showing up; {@code INCORRECT} means the answer
 * was wrong and the duel ended immediately.
 */
public record DuelSubmitResponse(
        DuelResponse duel,
        String outcome
) {
}
