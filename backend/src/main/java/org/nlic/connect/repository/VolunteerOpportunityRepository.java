
package org.nlic.connect.repository;

import jakarta.persistence.LockModeType;

import org.nlic.connect.model.VolunteerOpportunity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

/**
 * Repository for volunteer opportunity persistence
 * and authorized management operations.
 *
 * @author James Pinto
 */
public interface VolunteerOpportunityRepository
        extends JpaRepository<VolunteerOpportunity, Long> {

    List<VolunteerOpportunity>
        findByActiveTrueOrderByStartDateAsc();

    List<VolunteerOpportunity>
        findByActiveTrueAndStartDateAfterOrderByStartDateAsc(
                LocalDateTime currentDateTime
        );

    long countByActiveTrueAndStartDateAfter(
            LocalDateTime now
    );

    /**
     * Retrieves all opportunities, including historical
     * and inactive opportunities, for leadership management.
     */
    List<VolunteerOpportunity>
        findAllByOrderByStartDateDesc();

    /**
     * Locks an opportunity during state-changing operations.
     * Must be called within an active transaction.
     */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
            SELECT v
            FROM VolunteerOpportunity v
            WHERE v.opportunityId = :opportunityId
            """)
    Optional<VolunteerOpportunity> findByIdForUpdate(
            @Param("opportunityId") Long opportunityId
    );
}
