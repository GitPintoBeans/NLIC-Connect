package org.nlic.connect.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;

/**
 * Validates administrative changes to member
 * authorization roles and account status.
 *
 * @author James Pinto
 */
public record AdminMemberUpdateRequest(

        @NotBlank(message = "Role is required")
        @Pattern(
                regexp = "ADMIN|LEADER|MEMBER",
                message = "Invalid authorization role"
        )
        String role,

        @NotNull(message = "Account status is required")
        Boolean active

) {
}