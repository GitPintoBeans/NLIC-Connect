
package org.nlic.connect.service;

import org.nlic.connect.dto.VolunteerOpportunityRequest;
import org.nlic.connect.model.User;
import org.nlic.connect.model.VolunteerOpportunity;
import org.nlic.connect.repository.UserRepository;
import org.nlic.connect.repository.VolunteerOpportunityRepository;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Objects;

/**
 * Provides authorized management operations for
 * volunteer opportunities in NLIC Connect.
 *
 * Preserves historical opportunities and associated
 * volunteer participation records.
 *
 * @author James Pinto
 */
@Service
public class VolunteerManagementService {

    private final VolunteerOpportunityRepository opportunityRepository;
    private final UserRepository userRepository;

    public VolunteerManagementService(
            VolunteerOpportunityRepository opportunityRepository,
            UserRepository userRepository) {

        this.opportunityRepository = opportunityRepository;
        this.userRepository = userRepository;
    }

    /**
     * Retrieves all opportunities for leadership management.
     */
    @Transactional(readOnly = true)
    public List<VolunteerOpportunity> getAllOpportunities() {

        return opportunityRepository
                .findAllByOrderByStartDateDesc();
    }

    /**
     * Creates an opportunity using the authenticated
     * leadership account as the creator.
     */
    @Transactional
    public VolunteerOpportunity createOpportunity(
            String authenticatedEmail,
            VolunteerOpportunityRequest request) {

        User creator = userRepository
                .findByEmail(authenticatedEmail)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.FORBIDDEN,
                        "Authenticated account not found."
                ));

        validateDates(request);

        if (!request.startDate().isAfter(LocalDateTime.now())) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "A new opportunity must have a future start date."
            );
        }

        VolunteerOpportunity opportunity =
                new VolunteerOpportunity();

        opportunity.setCreatedBy(creator.getUserId());

        applyRequest(opportunity, request);

        return opportunityRepository.save(opportunity);
    }

    /**
     * Updates an opportunity while preserving its identity,
     * original creator, and associated volunteer signups.
     */
    @Transactional
    public VolunteerOpportunity updateOpportunity(
            Long opportunityId,
            VolunteerOpportunityRequest request) {

        VolunteerOpportunity opportunity =
                opportunityRepository
                        .findByIdForUpdate(opportunityId)
                        .orElseThrow(() -> new ResponseStatusException(
                                HttpStatus.NOT_FOUND,
                                "Volunteer opportunity not found."
                        ));

        validateDates(request);

        LocalDateTime now = LocalDateTime.now();

        boolean startChanged = !Objects.equals(
                opportunity.getStartDate(),
                request.startDate()
        );

        boolean endChanged = !Objects.equals(
                opportunity.getEndDate(),
                request.endDate()
        );

        // Protect scheduling history after an opportunity starts.
        if (!opportunity.getStartDate().isAfter(now)
                && (startChanged || endChanged)) {

            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Dates cannot be changed after an opportunity has started."
            );
        }

        if (startChanged && !request.startDate().isAfter(now)) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "The updated start date must be in the future."
            );
        }

        applyRequest(opportunity, request);

        return opportunityRepository.save(opportunity);
    }

    /**
     * Validates the relationship between start and end dates.
     */
    private void validateDates(
            VolunteerOpportunityRequest request) {

        if (request.endDate() != null
                && request.endDate().isBefore(request.startDate())) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "End date cannot be before the start date."
            );
        }
    }

    /**
     * Copies permitted request fields onto the entity.
     */
    private void applyRequest(
            VolunteerOpportunity opportunity,
            VolunteerOpportunityRequest request) {

        opportunity.setTitle(request.title().trim());
        opportunity.setDescription(
                normalizeOptional(request.description())
        );
        opportunity.setMinAge(request.minAge());
        opportunity.setStartDate(request.startDate());
        opportunity.setEndDate(request.endDate());
        opportunity.setLocation(
                normalizeOptional(request.location())
        );
        opportunity.setActive(request.active());
    }

    /**
     * Normalizes optional text values.
     */
    private String normalizeOptional(String value) {

        if (value == null || value.isBlank()) {
            return null;
        }

        return value.trim();
    }
}
