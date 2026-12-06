
package org.nlic.connect.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;

/**
 * Validated leadership request for recording
 * volunteer participation or cancellation.
 *
 * @author James Pinto
 */
public record VolunteerParticipationRequest(

        @NotBlank(message = "Participation status is required")
        @Pattern(
                regexp = "COMPLETED|CANCELLED",
                message = "Status must be COMPLETED or CANCELLED"
        )
        String status

) {
}
