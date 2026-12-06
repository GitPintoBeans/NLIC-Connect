
package org.nlic.connect.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;

import java.time.LocalDateTime;

/**
 * Validated request for creating and updating volunteer
 * opportunities through authorized leadership operations.
 *
 * @author James Pinto
 */
public record VolunteerOpportunityRequest(

        @NotBlank(message = "Title is required")
        @Size(max = 100, message = "Title cannot exceed 100 characters")
        String title,

        @Size(max = 5000, message = "Description cannot exceed 5000 characters")
        String description,

        @PositiveOrZero(message = "Minimum age cannot be negative")
        Integer minAge,

        @NotNull(message = "Start date is required")
        LocalDateTime startDate,

        LocalDateTime endDate,

        @Size(max = 255, message = "Location cannot exceed 255 characters")
        String location,

        @NotNull(message = "Active status is required")
        Boolean active

) {
}
