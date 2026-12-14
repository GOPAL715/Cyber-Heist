package com.cyberheist.player.dto;

import java.util.List;

/**
 * The caller's adaptive mastery overview (Phase 123).
 *
 * @param overallMastery     mean mastery across attempted families, 0..100
 * @param attemptedFamilies  families with at least one submitted mission puzzle
 * @param families           every family: attempted ones first by ascending
 *                           mastery (weakest first, so practice targets lead),
 *                           then unattempted families alphabetically
 */
public record MasteryOverviewResponse(
        int overallMastery,
        int attemptedFamilies,
        List<FamilyMasteryResponse> families
) {
}
