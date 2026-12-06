
package org.nlic.connect.service;

import org.nlic.connect.model.User;
import org.nlic.connect.model.VolunteerSignup;
import org.nlic.connect.model.VolunteerOpportunity;

import org.nlic.connect.repository.UserRepository;
import org.nlic.connect.repository.VolunteerSignupRepository;
import org.nlic.connect.repository.VolunteerOpportunityRepository;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

/**
 * Handles authenticated volunteer registration,
 * member signup history, and signup lifecycle rules.
 *
 * @author James Pinto
 */
@Service
public class VolunteerSignupService {

    private final VolunteerSignupRepository signupRepository;
    private final UserRepository userRepository;
    private final VolunteerOpportunityRepository opportunityRepository;

    public VolunteerSignupService(
            VolunteerSignupRepository signupRepository,
            UserRepository userRepository,
            VolunteerOpportunityRepository opportunityRepository) {

        this.signupRepository = signupRepository;
        this.userRepository = userRepository;
        this.opportunityRepository = opportunityRepository;
    }

    /**
     * Resolves the member identity from Spring Security.
     */
    private Long getAuthenticatedUserId(
            String authenticatedEmail) {

        User member = userRepository
                .findByEmail(authenticatedEmail)
                .orElseThrow(() -> new IllegalStateException(
                        "Authenticated member account not found."
                ));

        if (!member.isActive()) {
            throw new IllegalStateException(
                    "This member account is inactive."
            );
        }

        return member.getUserId();
    }

    /**
     * Retrieves the authenticated member's signup history.
     */
    public List<VolunteerSignup> getCurrentMemberSignups(
            String authenticatedEmail) {

        return getUserSignups(
                getAuthenticatedUserId(authenticatedEmail)
        );
    }

    /**
     * Registers the currently authenticated member.
     */
    @Transactional(isolation = Isolation.READ_COMMITTED)
    public VolunteerSignup signUpCurrentMember(
            String authenticatedEmail,
            Long opportunityId,
            String notes) {

        return signUp(
                getAuthenticatedUserId(authenticatedEmail),
                opportunityId,
                notes
        );
    }

    /**
     * Retrieves signup history for authorized operations.
     */
    public List<VolunteerSignup> getUserSignups(Long userId) {

        return signupRepository
                .findByUserIdOrderBySignupDateDesc(userId);
    }

    /**
     * Creates or reactivates a volunteer signup.
     *
     * Opportunity locking serializes signup and
     * availability changes for the same opportunity.
     */
    @Transactional(isolation = Isolation.READ_COMMITTED)
    public VolunteerSignup signUp(
            Long userId,
            Long opportunityId,
            String notes) {

        VolunteerOpportunity opportunity =
                opportunityRepository
                        .findByIdForUpdate(opportunityId)
                        .orElseThrow(() -> new IllegalStateException(
                                "Volunteer opportunity not found."
                        ));

        if (!Boolean.TRUE.equals(opportunity.getActive())) {
            throw new IllegalStateException(
                    "This volunteer opportunity is no longer active."
            );
        }

        if (!opportunity.getStartDate().isAfter(
                LocalDateTime.now())) {

            throw new IllegalStateException(
                    "Registration is closed for this past opportunity."
            );
        }

        Optional<VolunteerSignup> existingSignup =
                signupRepository.findByUserIdAndOpportunityId(
                        userId,
                        opportunityId
                );

        if (existingSignup.isPresent()) {

            VolunteerSignup signup = existingSignup.get();

            switch (signup.getStatus()) {

                case "SIGNED_UP":
                    throw new IllegalStateException(
                            "You are already signed up for this volunteer opportunity."
                    );

                case "COMPLETED":
                    throw new IllegalStateException(
                            "Participation has already been completed."
                    );

                case "CANCELLED":
                    // Reuse the original record to preserve
                    // the unique member/opportunity relationship.
                    signup.setStatus("SIGNED_UP");
                    signup.setNotes(notes);

                    return signupRepository.save(signup);

                default:
                    throw new IllegalStateException(
                            "This signup cannot be reactivated."
                    );
            }
        }

        VolunteerSignup signup = new VolunteerSignup();

        signup.setUserId(userId);
        signup.setOpportunityId(opportunityId);
        signup.setStatus("SIGNED_UP");
        signup.setNotes(notes);

        return signupRepository.save(signup);
    }
}
