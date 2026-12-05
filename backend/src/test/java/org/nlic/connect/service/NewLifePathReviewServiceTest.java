
package org.nlic.connect.service;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import org.nlic.connect.model.NewLifePathProgress;
import org.nlic.connect.model.NewLifePathStep;
import org.nlic.connect.model.User;

import org.nlic.connect.repository.NewLifePathProgressRepository;
import org.nlic.connect.repository.NewLifePathStepRepository;
import org.nlic.connect.repository.UserRepository;

import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDate;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

/**
 * Verifies the New Life Path submission and
 * leadership approval workflow.
 *
 * @author James Pinto
 */
class NewLifePathReviewServiceTest {

    private static final Long MEMBER_ID = 8L;
    private static final Long LEADER_ID = 9L;
    private static final Long STEP_ID = 1L;

    private static final String MEMBER_EMAIL =
            "member@example.com";

    private static final String LEADER_EMAIL =
            "leader@example.com";

    private NewLifePathStepRepository stepRepository;
    private NewLifePathProgressRepository progressRepository;
    private UserRepository userRepository;

    private NewLifePathService service;

    @BeforeEach
    void setUp() {

        stepRepository =
                mock(NewLifePathStepRepository.class);

        progressRepository =
                mock(NewLifePathProgressRepository.class);

        userRepository =
                mock(UserRepository.class);

        service = new NewLifePathService(
                stepRepository,
                progressRepository,
                userRepository
        );
    }

    private void authenticate(String email, Long userId) {

        User user = mock(User.class);

        when(user.getUserId()).thenReturn(userId);

        when(userRepository.findByEmail(email))
                .thenReturn(Optional.of(user));
    }

    private void configureActiveStep() {

        NewLifePathStep step = new NewLifePathStep();

        step.setStepId(STEP_ID);
        step.setActive(true);

        when(stepRepository.findByIdForUpdate(STEP_ID))
                .thenReturn(Optional.of(step));
    }

    private void configureReview() {

        authenticate(LEADER_EMAIL, LEADER_ID);

        User member = mock(User.class);

        when(member.isActive()).thenReturn(true);

        when(userRepository.findById(MEMBER_ID))
                .thenReturn(Optional.of(member));

        configureActiveStep();
    }

    private NewLifePathProgress createProgress(
            String status) {

        NewLifePathProgress progress =
                new NewLifePathProgress();

        progress.setProgressId(7L);
        progress.setUserId(MEMBER_ID);
        progress.setStepId(STEP_ID);
        progress.setStatus(status);

        return progress;
    }

    private void configureSave() {

        when(progressRepository.save(
                any(NewLifePathProgress.class)))
                .thenAnswer(invocation ->
                        invocation.getArgument(0));
    }

    /**
     * New submissions must await leadership approval.
     */
    @Test
    void shouldSubmitMilestoneForReview() {

        authenticate(MEMBER_EMAIL, MEMBER_ID);
        configureActiveStep();
        configureSave();

        when(progressRepository.findByUserIdAndStepId(
                MEMBER_ID, STEP_ID))
                .thenReturn(Optional.empty());

        var result = service.completeCurrentMemberStep(
                MEMBER_EMAIL, STEP_ID);

        assertEquals(MEMBER_ID, result.getUserId());
        assertEquals(STEP_ID, result.getStepId());
        assertEquals("PENDING_REVIEW", result.getStatus());
        assertNull(result.getCompletedDate());

        verify(progressRepository)
                .save(any(NewLifePathProgress.class));
    }

    /**
     * Repeated submissions must not create duplicates.
     */
    @Test
    void shouldPreservePendingSubmission() {

        authenticate(MEMBER_EMAIL, MEMBER_ID);
        configureActiveStep();

        var existing = createProgress("PENDING_REVIEW");

        when(progressRepository.findByUserIdAndStepId(
                MEMBER_ID, STEP_ID))
                .thenReturn(Optional.of(existing));

        var result = service.completeCurrentMemberStep(
                MEMBER_EMAIL, STEP_ID);

        assertSame(existing, result);
        assertEquals("PENDING_REVIEW", result.getStatus());

        verify(progressRepository, never())
                .save(any(NewLifePathProgress.class));
    }

    /**
     * Previously completed milestones remain completed.
     */
    @Test
    void shouldPreserveCompletedMilestone() {

        authenticate(MEMBER_EMAIL, MEMBER_ID);
        configureActiveStep();

        var existing = createProgress("COMPLETED");

        LocalDate originalDate =
                LocalDate.of(2026, 11, 10);

        existing.setCompletedDate(originalDate);

        when(progressRepository.findByUserIdAndStepId(
                MEMBER_ID, STEP_ID))
                .thenReturn(Optional.of(existing));

        var result = service.completeCurrentMemberStep(
                MEMBER_EMAIL, STEP_ID);

        assertSame(existing, result);
        assertEquals("COMPLETED", result.getStatus());
        assertEquals(originalDate, result.getCompletedDate());

        verify(progressRepository, never())
                .save(any(NewLifePathProgress.class));
    }

    /**
     * Returned milestones can be resubmitted.
     */
    @Test
    void shouldResubmitReturnedMilestone() {

        authenticate(MEMBER_EMAIL, MEMBER_ID);
        configureActiveStep();
        configureSave();

        var existing = createProgress("NOT_STARTED");

        when(progressRepository.findByUserIdAndStepId(
                MEMBER_ID, STEP_ID))
                .thenReturn(Optional.of(existing));

        var result = service.completeCurrentMemberStep(
                MEMBER_EMAIL, STEP_ID);

        assertSame(existing, result);
        assertEquals("PENDING_REVIEW", result.getStatus());
        assertNull(result.getCompletedDate());

        verify(progressRepository).save(existing);
    }

    /**
     * Verifies approval and return transitions.
     */
    @ParameterizedTest
    @CsvSource({
            "APPROVE, COMPLETED",
            "RETURN, NOT_STARTED"
    })
    void shouldReviewPendingMilestone(
            String decision,
            String expectedStatus) {

        configureReview();
        configureSave();

        var existing = createProgress("PENDING_REVIEW");

        when(progressRepository.findByUserIdAndStepId(
                MEMBER_ID, STEP_ID))
                .thenReturn(Optional.of(existing));

        var result = service.reviewMemberStep(
                LEADER_EMAIL,
                MEMBER_ID,
                STEP_ID,
                decision
        );

        assertSame(existing, result);
        assertEquals(expectedStatus, result.getStatus());

        if ("APPROVE".equals(decision)) {

            assertEquals(
                    LocalDate.now(),
                    result.getCompletedDate()
            );

        } else {

            assertNull(result.getCompletedDate());
        }

        verify(progressRepository).save(existing);
    }

    /**
     * Leadership cannot approve their own milestones.
     */
    @Test
    void shouldRejectSelfApproval() {

        authenticate(LEADER_EMAIL, LEADER_ID);

        var exception = assertThrows(
                ResponseStatusException.class,
                () -> service.reviewMemberStep(
                        LEADER_EMAIL,
                        LEADER_ID,
                        STEP_ID,
                        "APPROVE"
                )
        );

        assertEquals(
                HttpStatus.FORBIDDEN,
                exception.getStatusCode()
        );

        verify(progressRepository, never())
                .save(any(NewLifePathProgress.class));
    }

    /**
     * Leadership cannot approve a missing submission.
     */
    @Test
    void shouldRejectApprovalWithoutSubmission() {

        configureReview();

        when(progressRepository.findByUserIdAndStepId(
                MEMBER_ID, STEP_ID))
                .thenReturn(Optional.empty());

        var exception = assertThrows(
                ResponseStatusException.class,
                () -> service.reviewMemberStep(
                        LEADER_EMAIL,
                        MEMBER_ID,
                        STEP_ID,
                        "APPROVE"
                )
        );

        assertEquals(
                HttpStatus.CONFLICT,
                exception.getStatusCode()
        );

        verify(progressRepository, never())
                .save(any(NewLifePathProgress.class));
    }

    /**
     * Completed milestones cannot be returned.
     */
    @Test
    void shouldRejectReturningCompletedMilestone() {

        configureReview();

        var existing = createProgress("COMPLETED");

        when(progressRepository.findByUserIdAndStepId(
                MEMBER_ID, STEP_ID))
                .thenReturn(Optional.of(existing));

        var exception = assertThrows(
                ResponseStatusException.class,
                () -> service.reviewMemberStep(
                        LEADER_EMAIL,
                        MEMBER_ID,
                        STEP_ID,
                        "RETURN"
                )
        );

        assertEquals(
                HttpStatus.CONFLICT,
                exception.getStatusCode()
        );

        assertEquals("COMPLETED", existing.getStatus());

        verify(progressRepository, never())
                .save(any(NewLifePathProgress.class));
    }

    /**
     * Inactive steps cannot receive submissions.
     */
    @Test
    void shouldRejectInactiveStep() {

        authenticate(MEMBER_EMAIL, MEMBER_ID);

        NewLifePathStep step = new NewLifePathStep();

        step.setStepId(STEP_ID);
        step.setActive(false);

        when(stepRepository.findByIdForUpdate(STEP_ID))
                .thenReturn(Optional.of(step));

        var exception = assertThrows(
                ResponseStatusException.class,
                () -> service.completeCurrentMemberStep(
                        MEMBER_EMAIL,
                        STEP_ID
                )
        );

        assertEquals(
                HttpStatus.CONFLICT,
                exception.getStatusCode()
        );

        verify(progressRepository, never())
                .save(any(NewLifePathProgress.class));
    }

    /**
     * Nonexistent steps cannot receive submissions.
     */
    @Test
    void shouldRejectNonexistentStep() {

        authenticate(MEMBER_EMAIL, MEMBER_ID);

        when(stepRepository.findByIdForUpdate(STEP_ID))
                .thenReturn(Optional.empty());

        var exception = assertThrows(
                ResponseStatusException.class,
                () -> service.completeCurrentMemberStep(
                        MEMBER_EMAIL,
                        STEP_ID
                )
        );

        assertEquals(
                HttpStatus.NOT_FOUND,
                exception.getStatusCode()
        );

        verify(progressRepository, never())
                .save(any(NewLifePathProgress.class));
    }
}
