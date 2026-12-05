
package org.nlic.connect.dto;

import org.nlic.connect.model.NewLifePathProgress;

import java.time.LocalDate;

/**
 * Provides the result of an authorized milestone
 * review without exposing private progress notes.
 *
 * @author James Pinto
 */
public record NewLifePathReviewResponse(

        Long progressId,
        Long userId,
        Long stepId,
        String status,
        LocalDate completedDate

) {

    public static NewLifePathReviewResponse from(
            NewLifePathProgress progress) {

        return new NewLifePathReviewResponse(
                progress.getProgressId(),
                progress.getUserId(),
                progress.getStepId(),
                progress.getStatus(),
                progress.getCompletedDate()
        );
    }
}
