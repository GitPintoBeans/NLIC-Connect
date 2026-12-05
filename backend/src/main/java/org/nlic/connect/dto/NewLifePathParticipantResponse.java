
package org.nlic.connect.dto;

import java.time.LocalDate;
import java.util.List;

/**
 * Provides authorized leadership with member
 * discipleship progress without exposing credentials
 * or unrelated personal account information.
 *
 * @author James Pinto
 */
public record NewLifePathParticipantResponse(

        Long userId,
        String firstName,
        String lastName,
        boolean reviewable,
        List<Milestone> milestones

) {

    public record Milestone(

            Long stepId,
            String status,
            LocalDate completedDate

    ) {}
}
