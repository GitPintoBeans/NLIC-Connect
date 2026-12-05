
package org.nlic.connect.controller;

import jakarta.validation.Valid;

import org.nlic.connect.dto.NewLifePathParticipantResponse;
import org.nlic.connect.dto.NewLifePathReviewRequest;
import org.nlic.connect.model.NewLifePathProgress;
import org.nlic.connect.model.NewLifePathStep;
import org.nlic.connect.service.NewLifePathService;
import org.nlic.connect.dto.NewLifePathReviewResponse;

import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * REST controller for personal discipleship progress
 * and authorized New Life Path leadership management.
 *
 * @author James Pinto
 */
@RestController
@RequestMapping("/api/new-life-path")
public class NewLifePathController {

    private final NewLifePathService newLifePathService;

    public NewLifePathController(
            NewLifePathService newLifePathService) {

        this.newLifePathService = newLifePathService;
    }

    /**
     * Retrieves all active discipleship steps.
     */
    @GetMapping("/steps")
    public List<NewLifePathStep> getSteps() {

        return newLifePathService.getActiveSteps();
    }

    /**
     * Retrieves the authenticated member's progress.
     */
    @GetMapping("/progress/me")
    public List<NewLifePathProgress> getMyProgress(
            Authentication authentication) {

        return newLifePathService.getCurrentMemberProgress(
                authentication.getName()
        );
    }

    /**
     * Submits a personal milestone for review.
     *
     * Retains the existing endpoint for compatibility
     * with the current frontend.
     */
    @PostMapping("/progress/me/{stepId}/complete")
    public ResponseEntity<NewLifePathProgress> completeMyStep(
            @PathVariable Long stepId,
            Authentication authentication) {

        return ResponseEntity.ok(
                newLifePathService.completeCurrentMemberStep(
                        authentication.getName(),
                        stepId
                )
        );
    }

    /**
     * Retrieves another member's progress.
     * Existing administrator-only endpoint.
     */
    @GetMapping("/progress/{userId}")
    public List<NewLifePathProgress> getProgress(
            @PathVariable Long userId) {

        return newLifePathService.getUserProgress(userId);
    }

    /**
     * Retains the existing administrator endpoint
     * while enforcing the new review safeguards.
     */
    @PostMapping("/progress/{userId}/{stepId}/complete")
    public ResponseEntity<NewLifePathProgress> completeStep(
            @PathVariable Long userId,
            @PathVariable Long stepId,
            Authentication authentication) {

        return ResponseEntity.ok(
                newLifePathService.reviewMemberStep(
                        authentication.getName(),
                        userId,
                        stepId,
                        "RECORD"
                )
        );
    }

    /**
     * Retrieves active participants and their progress.
     * Restricted to ADMIN and LEADER.
     */
    @GetMapping("/management/participants")
    public List<NewLifePathParticipantResponse> getParticipants(
            Authentication authentication) {

        return newLifePathService.getParticipants(
                authentication.getName()
        );
    }

    /**
     * Reviews or records a member's milestone.
     * Restricted to ADMIN and LEADER.
     */
    @PutMapping("/management/{userId}/{stepId}/review")
    public ResponseEntity<NewLifePathReviewResponse> reviewStep(
            @PathVariable Long userId,
            @PathVariable Long stepId,
            @Valid @RequestBody NewLifePathReviewRequest request,
            Authentication authentication) {

        NewLifePathProgress progress =
                newLifePathService.reviewMemberStep(
                        authentication.getName(),
                        userId,
                        stepId,
                        request.decision()
                );

        return ResponseEntity.ok(
                NewLifePathReviewResponse.from(progress)
        );
    }
}
