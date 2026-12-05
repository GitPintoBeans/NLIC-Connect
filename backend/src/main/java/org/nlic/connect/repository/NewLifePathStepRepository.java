
package org.nlic.connect.repository;

import jakarta.persistence.LockModeType;

import org.nlic.connect.model.NewLifePathStep;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

/**
 * Repository for querying and managing New Life Path steps.
 *
 * @author James Pinto
 */
public interface NewLifePathStepRepository
        extends JpaRepository<NewLifePathStep, Long> {

    List<NewLifePathStep>
            findByActiveTrueOrderByStepOrderAsc();

    /**
     * Locks a step during progress updates to prevent
     * concurrent submissions and conflicting reviews.
     */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
        SELECT s FROM NewLifePathStep s
        WHERE s.stepId = :stepId
        """)
    Optional<NewLifePathStep> findByIdForUpdate(
            @Param("stepId") Long stepId
    );
}
