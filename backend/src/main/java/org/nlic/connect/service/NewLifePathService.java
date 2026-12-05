package org.nlic.connect.service;

import org.nlic.connect.model.NewLifePathProgress;
import org.nlic.connect.model.NewLifePathStep;
import org.nlic.connect.model.User;

import org.nlic.connect.dto.NewLifePathParticipantResponse;

import org.nlic.connect.repository.NewLifePathProgressRepository;
import org.nlic.connect.repository.NewLifePathStepRepository;
import org.nlic.connect.repository.UserRepository;

import org.springframework.stereotype.Service;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;

/**
 * Provides business logic for managing New Life Path
 * steps and authenticated member progress.
 *
 * @author James Pinto
 */
@Service
public class NewLifePathService {

        private final NewLifePathStepRepository stepRepository;
        private final NewLifePathProgressRepository progressRepository;
        private final UserRepository userRepository;

        /**
         * Constructor-based dependency injection.
         */
        public NewLifePathService(
                        NewLifePathStepRepository stepRepository,
                        NewLifePathProgressRepository progressRepository,
                        UserRepository userRepository) {

                this.stepRepository = stepRepository;
                this.progressRepository = progressRepository;
                this.userRepository = userRepository;
        }

        /**
         * Retrieves all active New Life Path steps
         * in their configured order.
         */
        public List<NewLifePathStep> getActiveSteps() {

                return stepRepository.findByActiveTrueOrderByStepOrderAsc();
        }

        /**
         * Resolves the authenticated member's database ID
         * using the email verified by Spring Security.
         */
        private Long getAuthenticatedUserId(
                        String authenticatedEmail) {

                User member = userRepository
                                .findByEmail(authenticatedEmail)
                                .orElseThrow(() -> new IllegalStateException(
                                                "Authenticated member account not found."));

                return member.getUserId();
        }

        /**
         * Retrieves progress belonging to the
         * currently authenticated member.
         */
        public List<NewLifePathProgress> getCurrentMemberProgress(
                        String authenticatedEmail) {

                Long userId = getAuthenticatedUserId(authenticatedEmail);

                return getUserProgress(userId);
        }

        /**
         * Submits an authenticated member's milestone
         * for leadership review.
         */
        @Transactional(isolation = Isolation.READ_COMMITTED)
        public NewLifePathProgress completeCurrentMemberStep(
                        String authenticatedEmail,
                        Long stepId) {

                Long userId = getAuthenticatedUserId(authenticatedEmail);

                requireActiveStepForUpdate(stepId);

                NewLifePathProgress progress = progressRepository
                                .findByUserIdAndStepId(userId, stepId)
                                .orElseGet(() -> {

                                        NewLifePathProgress entry = new NewLifePathProgress();

                                        entry.setUserId(userId);
                                        entry.setStepId(stepId);

                                        return entry;
                                });

                // Preserve previously approved milestones and
                // avoid creating duplicate pending submissions.
                if ("COMPLETED".equals(progress.getStatus())
                                || "PENDING_REVIEW".equals(progress.getStatus())) {

                        return progress;
                }

                progress.setStatus("PENDING_REVIEW");
                progress.setCompletedDate(null);

                return progressRepository.save(progress);
        }

        /**
         * Retrieves progress history for a specified user.
         *
         * Retained for authorized administrative operations.
         */
        public List<NewLifePathProgress> getUserProgress(Long userId) {

                return progressRepository.findByUserId(userId);
        }

        /**
         * Marks a specified user's step as completed.
         *
         * Verifies that the step exists and reuses
         * an existing progress record when available.
         */
        public NewLifePathProgress completeStep(
                        Long userId,
                        Long stepId) {

                // Verify that the requested step exists.
                stepRepository.findById(stepId)
                                .orElseThrow(() -> new IllegalArgumentException(
                                                "New Life Path step not found."));

                // Retrieve existing progress or create a new record.
                NewLifePathProgress progress = progressRepository
                                .findByUserIdAndStepId(userId, stepId)
                                .orElseGet(() -> {

                                        NewLifePathProgress newProgress = new NewLifePathProgress();

                                        newProgress.setUserId(userId);
                                        newProgress.setStepId(stepId);

                                        return newProgress;
                                });

                // Do not reset the original completion date
                // if the member has already completed this step.
                if ("COMPLETED".equals(progress.getStatus())) {
                        return progress;
                }

                progress.setStatus("COMPLETED");
                progress.setCompletedDate(LocalDate.now());

                // Persist progress in MySQL.
                return progressRepository.save(progress);
        }

        /**
         * Verifies that a milestone exists and is active.
         * The database row remains locked until the
         * current transaction completes.
         */
        private NewLifePathStep requireActiveStepForUpdate(
                Long stepId) {

        NewLifePathStep step =
                stepRepository.findByIdForUpdate(stepId)
                        .orElseThrow(() ->
                                new ResponseStatusException(
                                        HttpStatus.NOT_FOUND,
                                        "New Life Path step not found."
                                )
                        );

        if (!Boolean.TRUE.equals(step.getActive())) {

                throw new ResponseStatusException(
                        HttpStatus.CONFLICT,
                        "This New Life Path step is inactive."
                );
        }

        return step;
        }

        /**
         * Retrieves active participants and their milestone
         * progress for authorized church leadership.
         */
        @Transactional(readOnly = true)
        public List<NewLifePathParticipantResponse>
                getParticipants(String authenticatedEmail) {

        Long reviewerId =
                getAuthenticatedUserId(authenticatedEmail);

        List<NewLifePathStep> activeSteps =
                getActiveSteps();

        Map<Long, List<NewLifePathProgress>> progressByUser =
                progressRepository.findAll()
                        .stream()
                        .collect(
                                Collectors.groupingBy(
                                        NewLifePathProgress::getUserId
                                )
                        );

        return userRepository.findAll(
                        Sort.by("lastName", "firstName", "userId")
                )
                .stream()
                .filter(User::isActive)
                .map(member -> {

                        List<NewLifePathProgress> memberProgress =
                                progressByUser.getOrDefault(
                                        member.getUserId(),
                                        List.of()
                                );

                        Map<Long, NewLifePathProgress> progressByStep =
                                memberProgress.stream()
                                        .collect(
                                                Collectors.toMap(
                                                        NewLifePathProgress::getStepId,
                                                        entry -> entry
                                                )
                                        );

                        List<NewLifePathParticipantResponse.Milestone>
                                milestones = activeSteps.stream()
                                .map(step -> {

                                NewLifePathProgress entry =
                                        progressByStep.get(
                                                step.getStepId()
                                        );

                                return new
                                        NewLifePathParticipantResponse.Milestone(
                                                step.getStepId(),

                                                entry == null
                                                        ? "NOT_STARTED"
                                                        : entry.getStatus(),

                                                entry == null
                                                        ? null
                                                        : entry.getCompletedDate()
                                        );
                                })
                                .toList();

                        return new NewLifePathParticipantResponse(
                                member.getUserId(),
                                member.getFirstName(),
                                member.getLastName(),
                                !Objects.equals(reviewerId, member.getUserId()),
                                milestones
                        );
                })
                .toList();
        }

        /**
         * Allows authorized leadership to approve, return,
         * or directly record another member's milestone.
         *
         * Authorization roles are enforced by Spring Security.
         */
        @Transactional(isolation = Isolation.READ_COMMITTED)
        public NewLifePathProgress reviewMemberStep(
                String authenticatedEmail,
                Long userId,
                Long stepId,
                String decision) {

        Long reviewerId =
                getAuthenticatedUserId(authenticatedEmail);

        // Leadership cannot approve their own progress.
        if (Objects.equals(reviewerId, userId)) {

                throw new ResponseStatusException(
                        HttpStatus.FORBIDDEN,
                        "You cannot review your own milestone."
                );
        }

        if (!List.of("APPROVE", "RETURN", "RECORD")
                .contains(decision)) {

                throw new ResponseStatusException(
                        HttpStatus.BAD_REQUEST,
                        "Invalid review decision."
                );
        }

        User member = userRepository.findById(userId)
                .orElseThrow(() ->
                        new ResponseStatusException(
                                HttpStatus.NOT_FOUND,
                                "Member account not found."
                        )
                );

        if (!member.isActive()) {

                throw new ResponseStatusException(
                        HttpStatus.CONFLICT,
                        "This member account is inactive."
                );
        }

        requireActiveStepForUpdate(stepId);

        // Leadership may directly record a verified milestone.
        if ("RECORD".equals(decision)) {

                return completeStep(userId, stepId);
        }

        NewLifePathProgress progress =
                progressRepository
                        .findByUserIdAndStepId(userId, stepId)
                        .orElseThrow(() ->
                                new ResponseStatusException(
                                        HttpStatus.CONFLICT,
                                        "No pending submission exists."
                                )
                        );

        if (!"PENDING_REVIEW".equals(progress.getStatus())) {

                throw new ResponseStatusException(
                        HttpStatus.CONFLICT,
                        "Only pending milestones can be reviewed."
                );
        }

        if ("APPROVE".equals(decision)) {

                progress.setStatus("COMPLETED");
                progress.setCompletedDate(LocalDate.now());

        } else {

                progress.setStatus("NOT_STARTED");
                progress.setCompletedDate(null);
        }

        return progressRepository.save(progress);
        }

}
