
package org.nlic.connect.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;

/**
 * Represents an authorized leadership decision
 * regarding a member's discipleship milestone.
 *
 * @author James Pinto
 */
public record NewLifePathReviewRequest(

        @NotBlank(message = "A review decision is required.")
        @Pattern(
                regexp = "APPROVE|RETURN|RECORD",
                message = "Invalid review decision."
        )
        String decision

) {}
