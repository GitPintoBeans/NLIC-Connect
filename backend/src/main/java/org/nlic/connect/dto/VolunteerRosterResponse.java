
package org.nlic.connect.dto;

import org.nlic.connect.model.User;
import org.nlic.connect.model.VolunteerSignup;

import java.time.LocalDateTime;

/**
 * Provides the information necessary for authorized
 * leadership to manage a volunteer roster.
 *
 * Excludes passwords, email addresses, private notes,
 * and unnecessary account information.
 *
 * @author James Pinto
 */
public record VolunteerRosterResponse(

        Long signupId,
        Long opportunityId,
        Long userId,
        String firstName,
        String lastName,
        LocalDateTime signupDate,
        String status

) {

    public static VolunteerRosterResponse from(
            VolunteerSignup signup,
            User member) {

        return new VolunteerRosterResponse(
                signup.getSignupId(),
                signup.getOpportunityId(),
                signup.getUserId(),
                member.getFirstName(),
                member.getLastName(),
                signup.getSignupDate(),
                signup.getStatus()
        );
    }
}
