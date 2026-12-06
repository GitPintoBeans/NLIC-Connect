
package org.nlic.connect.service;

import org.nlic.connect.dto.VolunteerRosterResponse;

import org.nlic.connect.model.User;
import org.nlic.connect.model.VolunteerOpportunity;
import org.nlic.connect.model.VolunteerSignup;

import org.nlic.connect.repository.UserRepository;
import org.nlic.connect.repository.VolunteerOpportunityRepository;
import org.nlic.connect.repository.VolunteerSignupRepository;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * Supports authorized volunteer roster retrieval
 * and participation recording.
 *
 * Preserves historical signup records and restricts
 * participation updates to valid status transitions.
 *
 * @author James Pinto
 */
@Service
public class VolunteerParticipationService {

    private final VolunteerOpportunityRepository opportunityRepository;
    private final VolunteerSignupRepository signupRepository;
    private final UserRepository userRepository;

    public VolunteerParticipationService(
            VolunteerOpportunityRepository opportunityRepository,
            VolunteerSignupRepository signupRepository,
            UserRepository userRepository) {

        this.opportunityRepository = opportunityRepository;
        this.signupRepository = signupRepository;
        this.userRepository = userRepository;
    }

    /**
     * Retrieves the volunteer roster for an opportunity.
     */
    @Transactional(readOnly = true)
    public List<VolunteerRosterResponse> getRoster(
            Long opportunityId) {

        if (!opportunityRepository.existsById(opportunityId)) {
            throw new ResponseStatusException(
                    HttpStatus.NOT_FOUND,
                    "Volunteer opportunity not found."
            );
        }

        List<VolunteerSignup> signups =
                signupRepository
                        .findByOpportunityIdOrderBySignupDateAsc(
                                opportunityId
                        );

        List<Long> userIds = signups.stream()
                .map(VolunteerSignup::getUserId)
                .distinct()
                .toList();

        Map<Long, User> members =
                userRepository.findAllById(userIds)
                        .stream()
                        .collect(Collectors.toMap(
                                User::getUserId,
                                Function.identity()
                        ));

        return signups.stream()
                .map(signup -> {

                    User member = members.get(signup.getUserId());

                    if (member == null) {
                        throw new ResponseStatusException(
                                HttpStatus.CONFLICT,
                                "Associated member account not found."
                        );
                    }

                    return VolunteerRosterResponse.from(
                            signup,
                            member
                    );
                })
                .toList();
    }

    /**
     * Records completed service or cancels a signup.
     */
    @Transactional(isolation = Isolation.READ_COMMITTED)
    public VolunteerRosterResponse updateParticipation(
            Long opportunityId,
            Long signupId,
            String status) {

        if (!"COMPLETED".equals(status)
                && !"CANCELLED".equals(status)) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Invalid participation status."
            );
        }

        VolunteerOpportunity opportunity =
                opportunityRepository
                        .findByIdForUpdate(opportunityId)
                        .orElseThrow(() -> new ResponseStatusException(
                                HttpStatus.NOT_FOUND,
                                "Volunteer opportunity not found."
                        ));

        VolunteerSignup signup =
                signupRepository
                        .findBySignupIdAndOpportunityId(
                                signupId,
                                opportunityId
                        )
                        .orElseThrow(() -> new ResponseStatusException(
                                HttpStatus.NOT_FOUND,
                                "Volunteer signup not found for this opportunity."
                        ));

        User member = userRepository
                .findById(signup.getUserId())
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Associated member account not found."
                ));

        // Repeated requests for the same status are harmless.
        if (status.equals(signup.getStatus())) {
            return VolunteerRosterResponse.from(
                    signup,
                    member
            );
        }

        // Completed and cancelled signups cannot be
        // changed directly to another participation status.
        if (!"SIGNED_UP".equals(signup.getStatus())) {

            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Only active signups can be updated."
            );
        }

        if ("COMPLETED".equals(status)) {

            LocalDateTime completionThreshold =
                    opportunity.getEndDate() != null
                            ? opportunity.getEndDate()
                            : opportunity.getStartDate();

            if (LocalDateTime.now().isBefore(
                    completionThreshold)) {

                throw new ResponseStatusException(
                        HttpStatus.CONFLICT,
                        "Participation cannot be completed before the opportunity has ended."
                );
            }
        }

        signup.setStatus(status);

        VolunteerSignup updated =
                signupRepository.save(signup);

        return VolunteerRosterResponse.from(
                updated,
                member
        );
    }
}
