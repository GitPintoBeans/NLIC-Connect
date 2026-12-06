
package org.nlic.connect.controller;

import jakarta.validation.Valid;

import org.nlic.connect.dto.VolunteerOpportunityRequest;
import org.nlic.connect.dto.VolunteerParticipationRequest;
import org.nlic.connect.dto.VolunteerRosterResponse;

import org.nlic.connect.model.VolunteerOpportunity;

import org.nlic.connect.service.VolunteerManagementService;
import org.nlic.connect.service.VolunteerParticipationService;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * Authorized volunteer opportunity, roster,
 * and participation management endpoints.
 *
 * @author James Pinto
 */
@RestController
@RequestMapping("/api/volunteer/management")
public class VolunteerManagementController {

    private final VolunteerManagementService managementService;
    private final VolunteerParticipationService participationService;

    public VolunteerManagementController(
            VolunteerManagementService managementService,
            VolunteerParticipationService participationService) {

        this.managementService = managementService;
        this.participationService = participationService;
    }

    /**
     * Lists all volunteer opportunities.
     */
    @GetMapping("/opportunities")
    public List<VolunteerOpportunity> getAllOpportunities() {

        return managementService.getAllOpportunities();
    }

    /**
     * Creates a volunteer opportunity.
     */
    @PostMapping("/opportunities")
    public ResponseEntity<VolunteerOpportunity> createOpportunity(
            @Valid @RequestBody VolunteerOpportunityRequest request,
            Authentication authentication) {

        VolunteerOpportunity opportunity =
                managementService.createOpportunity(
                        authentication.getName(),
                        request
                );

        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(opportunity);
    }

    /**
     * Updates opportunity details and availability.
     */
    @PutMapping("/opportunities/{opportunityId}")
    public VolunteerOpportunity updateOpportunity(
            @PathVariable Long opportunityId,
            @Valid @RequestBody VolunteerOpportunityRequest request) {

        return managementService.updateOpportunity(
                opportunityId,
                request
        );
    }

    /**
     * Retrieves an opportunity's volunteer roster.
     */
    @GetMapping("/opportunities/{opportunityId}/roster")
    public List<VolunteerRosterResponse> getRoster(
            @PathVariable Long opportunityId) {

        return participationService.getRoster(opportunityId);
    }

    /**
     * Records volunteer participation or cancellation.
     */
    @PutMapping(
            "/opportunities/{opportunityId}/signups/{signupId}/status"
    )
    public VolunteerRosterResponse updateParticipation(
            @PathVariable Long opportunityId,
            @PathVariable Long signupId,
            @Valid @RequestBody VolunteerParticipationRequest request) {

        return participationService.updateParticipation(
                opportunityId,
                signupId,
                request.status()
        );
    }
}
