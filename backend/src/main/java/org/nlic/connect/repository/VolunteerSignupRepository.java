
package org.nlic.connect.repository;

import org.nlic.connect.model.VolunteerSignup;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

/**
 * Repository for volunteer signup persistence,
 * member history, and leadership roster management.
 *
 * @author James Pinto
 */
public interface VolunteerSignupRepository
        extends JpaRepository<VolunteerSignup, Long> {

    List<VolunteerSignup>
        findByUserIdOrderBySignupDateDesc(Long userId);

    boolean existsByUserIdAndOpportunityIdAndStatus(
            Long userId,
            Long opportunityId,
            String status
    );

    long countByStatus(String status);

    /**
     * Finds an existing signup regardless of its status.
     */
    Optional<VolunteerSignup> findByUserIdAndOpportunityId(
            Long userId,
            Long opportunityId
    );

    /**
     * Retrieves the complete roster for an opportunity.
     */
    List<VolunteerSignup>
        findByOpportunityIdOrderBySignupDateAsc(
                Long opportunityId
        );

    /**
     * Restricts signup retrieval to the specified opportunity.
     */
    Optional<VolunteerSignup>
        findBySignupIdAndOpportunityId(
                Long signupId,
                Long opportunityId
        );
}
