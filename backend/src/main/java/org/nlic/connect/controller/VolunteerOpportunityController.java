package org.nlic.connect.controller;

import org.nlic.connect.model.VolunteerOpportunity;
import org.nlic.connect.service.VolunteerOpportunityService;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * REST controller for retrieving available
 * volunteer opportunities for authenticated members.
 *
 * Access control is managed centrally by Spring Security.
 */
@RestController
@RequestMapping("/api/volunteer/opportunities")
public class VolunteerOpportunityController {

    private final VolunteerOpportunityService service;

    /**
     * Creates a controller using the configured volunteer opportunity service.
     *
     * @param service the service used to fetch active volunteer opportunities
     */
    public VolunteerOpportunityController(
            VolunteerOpportunityService service) {
        this.service = service;
    }

    /**
     * Retrieves all currently active volunteer opportunities.
     *
     * @return the list of active opportunities available for volunteers
     */
    @GetMapping
    public List<VolunteerOpportunity> getActiveOpportunities() {
        return service.getActiveOpportunities();
    }
}