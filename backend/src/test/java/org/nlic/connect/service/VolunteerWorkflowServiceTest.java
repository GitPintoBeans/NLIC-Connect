
package org.nlic.connect.service;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import org.nlic.connect.dto.VolunteerOpportunityRequest;
import org.nlic.connect.dto.VolunteerRosterResponse;

import org.nlic.connect.model.User;
import org.nlic.connect.model.VolunteerOpportunity;
import org.nlic.connect.model.VolunteerSignup;

import org.nlic.connect.repository.UserRepository;
import org.nlic.connect.repository.VolunteerOpportunityRepository;
import org.nlic.connect.repository.VolunteerSignupRepository;

import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

/**
 * Regression coverage for volunteer opportunity management,
 * member registration, and participation tracking.
 *
 * @author James Pinto
 */
@ExtendWith(MockitoExtension.class)
class VolunteerWorkflowServiceTest {

    @Mock
    private VolunteerOpportunityRepository opportunityRepository;

    @Mock
    private VolunteerSignupRepository signupRepository;

    @Mock
    private UserRepository userRepository;

    private VolunteerManagementService managementService;
    private VolunteerSignupService signupService;
    private VolunteerParticipationService participationService;

    private static final Long MEMBER_ID = 8L;
    private static final Long LEADER_ID = 9L;
    private static final Long OPPORTUNITY_ID = 5L;
    private static final Long SIGNUP_ID = 3L;

    private static final String LEADER_EMAIL =
            "leader.test@example.com";

    private LocalDateTime futureStart;
    private LocalDateTime pastStart;

    @BeforeEach
    void setUp() {

        managementService = new VolunteerManagementService(
                opportunityRepository,
                userRepository
        );

        signupService = new VolunteerSignupService(
                signupRepository,
                userRepository,
                opportunityRepository
        );

        participationService = new VolunteerParticipationService(
                opportunityRepository,
                signupRepository,
                userRepository
        );

        futureStart = LocalDateTime.now().plusDays(7);
        pastStart = LocalDateTime.now().minusDays(2);
    }

    // ---------------------------------------------------------
    // Test fixtures
    // ---------------------------------------------------------

    private VolunteerOpportunity createOpportunity(
            LocalDateTime start,
            boolean active) {

        VolunteerOpportunity opportunity =
                new VolunteerOpportunity();

        opportunity.setOpportunityId(OPPORTUNITY_ID);
        opportunity.setTitle("QA Volunteer Opportunity");
        opportunity.setDescription("Volunteer testing fixture");
        opportunity.setLocation("Test Location");
        opportunity.setMinAge(16);
        opportunity.setStartDate(start);
        opportunity.setEndDate(start.plusHours(2));
        opportunity.setActive(active);
        opportunity.setCreatedBy(LEADER_ID);

        return opportunity;
    }

    private VolunteerOpportunityRequest createRequest(
            LocalDateTime start,
            LocalDateTime end,
            boolean active) {

        return new VolunteerOpportunityRequest(
                "Updated Volunteer Opportunity",
                "Updated description",
                16,
                start,
                end,
                "Updated Location",
                active
        );
    }

    private VolunteerSignup createSignup(String status) {

        VolunteerSignup signup = new VolunteerSignup();

        signup.setSignupId(SIGNUP_ID);
        signup.setUserId(MEMBER_ID);
        signup.setOpportunityId(OPPORTUNITY_ID);
        signup.setSignupDate(
                LocalDateTime.now().minusDays(3)
        );
        signup.setStatus(status);
        signup.setNotes("Private QA notes");

        return signup;
    }

    private void configureCreator() {

        User leader = mock(User.class);

        when(leader.getUserId()).thenReturn(LEADER_ID);

        when(userRepository.findByEmail(LEADER_EMAIL))
                .thenReturn(Optional.of(leader));
    }

    private void configureOpportunity(
            VolunteerOpportunity opportunity) {

        when(opportunityRepository.findByIdForUpdate(
                OPPORTUNITY_ID
        )).thenReturn(Optional.of(opportunity));
    }

    private void configureExistingSignup(
            VolunteerSignup signup) {

        when(signupRepository.findByUserIdAndOpportunityId(
                MEMBER_ID,
                OPPORTUNITY_ID
        )).thenReturn(Optional.of(signup));
    }

    private void configureParticipation(
            VolunteerOpportunity opportunity,
            VolunteerSignup signup) {

        configureOpportunity(opportunity);

        when(signupRepository.findBySignupIdAndOpportunityId(
                SIGNUP_ID,
                OPPORTUNITY_ID
        )).thenReturn(Optional.of(signup));

        User member = new User();
        member.setFirstName("Frontend");
        member.setLastName("Validation");

        when(userRepository.findById(MEMBER_ID))
                .thenReturn(Optional.of(member));
    }

    private void configureOpportunitySave() {

        when(opportunityRepository.save(
                any(VolunteerOpportunity.class)
        )).thenAnswer(invocation ->
                invocation.getArgument(0)
        );
    }

    private void configureSignupSave() {

        when(signupRepository.save(
                any(VolunteerSignup.class)
        )).thenAnswer(invocation ->
                invocation.getArgument(0)
        );
    }

    // ---------------------------------------------------------
    // Opportunity management tests
    // ---------------------------------------------------------

    @Test
    void createsOpportunityWithAuthenticatedCreator() {

        configureCreator();
        configureOpportunitySave();

        VolunteerOpportunity result =
                managementService.createOpportunity(
                        LEADER_EMAIL,
                        createRequest(
                                futureStart,
                                futureStart.plusHours(2),
                                true
                        )
                );

        assertEquals(LEADER_ID, result.getCreatedBy());
        assertEquals(
                "Updated Volunteer Opportunity",
                result.getTitle()
        );
        assertTrue(result.getActive());

        verify(opportunityRepository).save(result);
    }

    @Test
    void rejectsInvalidOpportunityDateRange() {

        User leader = mock(User.class);

        when(userRepository.findByEmail(LEADER_EMAIL))
                .thenReturn(Optional.of(leader));

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> managementService.createOpportunity(
                        LEADER_EMAIL,
                        createRequest(
                                futureStart,
                                futureStart.minusHours(1),
                                true
                        )
                )
        );

        assertEquals(
                HttpStatus.BAD_REQUEST,
                exception.getStatusCode()
        );

        verify(opportunityRepository, never()).save(any());
    }

    @Test
    void rejectsNewHistoricalOpportunity() {

        User leader = mock(User.class);

        when(userRepository.findByEmail(LEADER_EMAIL))
                .thenReturn(Optional.of(leader));

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> managementService.createOpportunity(
                        LEADER_EMAIL,
                        createRequest(
                                pastStart,
                                pastStart.plusHours(2),
                                true
                        )
                )
        );

        assertEquals(
                HttpStatus.BAD_REQUEST,
                exception.getStatusCode()
        );

        verify(opportunityRepository, never()).save(any());
    }

    @Test
    void updatesOpportunityWithoutChangingCreator() {

        VolunteerOpportunity opportunity =
                createOpportunity(futureStart, true);

        configureOpportunity(opportunity);
        configureOpportunitySave();

        VolunteerOpportunity result =
                managementService.updateOpportunity(
                        OPPORTUNITY_ID,
                        createRequest(
                                futureStart,
                                futureStart.plusHours(2),
                                false
                        )
                );

        assertEquals(
                OPPORTUNITY_ID,
                result.getOpportunityId()
        );

        assertEquals(LEADER_ID, result.getCreatedBy());
        assertFalse(result.getActive());
        assertEquals("Updated Location", result.getLocation());
    }

    @Test
    void rejectsReschedulingHistoricalOpportunity() {

        configureOpportunity(
                createOpportunity(pastStart, true)
        );

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> managementService.updateOpportunity(
                        OPPORTUNITY_ID,
                        createRequest(
                                futureStart,
                                futureStart.plusHours(2),
                                true
                        )
                )
        );

        assertEquals(
                HttpStatus.CONFLICT,
                exception.getStatusCode()
        );

        verify(opportunityRepository, never()).save(any());
    }

    @Test
    void rejectsUpdateForMissingOpportunity() {

        when(opportunityRepository.findByIdForUpdate(
                OPPORTUNITY_ID
        )).thenReturn(Optional.empty());

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> managementService.updateOpportunity(
                        OPPORTUNITY_ID,
                        createRequest(
                                futureStart,
                                futureStart.plusHours(2),
                                true
                        )
                )
        );

        assertEquals(
                HttpStatus.NOT_FOUND,
                exception.getStatusCode()
        );

        verify(opportunityRepository, never()).save(any());
    }

    // ---------------------------------------------------------
    // Member signup lifecycle tests
    // ---------------------------------------------------------

    @Test
    void createsNewVolunteerSignup() {

        configureOpportunity(
                createOpportunity(futureStart, true)
        );

        when(signupRepository.findByUserIdAndOpportunityId(
                MEMBER_ID,
                OPPORTUNITY_ID
        )).thenReturn(Optional.empty());

        configureSignupSave();

        VolunteerSignup result = signupService.signUp(
                MEMBER_ID,
                OPPORTUNITY_ID,
                "QA signup"
        );

        assertEquals(MEMBER_ID, result.getUserId());

        assertEquals(
                OPPORTUNITY_ID,
                result.getOpportunityId()
        );

        assertEquals("SIGNED_UP", result.getStatus());

        verify(signupRepository).save(result);
    }

    @Test
    void rejectsDuplicateActiveSignup() {

        configureOpportunity(
                createOpportunity(futureStart, true)
        );

        configureExistingSignup(
                createSignup("SIGNED_UP")
        );

        assertThrows(
                IllegalStateException.class,
                () -> signupService.signUp(
                        MEMBER_ID,
                        OPPORTUNITY_ID,
                        null
                )
        );

        verify(signupRepository, never()).save(any());
    }

    @Test
    void reactivatesCancelledSignupWithoutNewRecord() {

        configureOpportunity(
                createOpportunity(futureStart, true)
        );

        VolunteerSignup existing =
                createSignup("CANCELLED");

        LocalDateTime originalSignupDate =
                existing.getSignupDate();

        configureExistingSignup(existing);
        configureSignupSave();

        VolunteerSignup result = signupService.signUp(
                MEMBER_ID,
                OPPORTUNITY_ID,
                "Rejoined opportunity"
        );

        assertSame(existing, result);
        assertEquals(SIGNUP_ID, result.getSignupId());
        assertEquals("SIGNED_UP", result.getStatus());

        assertEquals(
                originalSignupDate,
                result.getSignupDate()
        );

        verify(signupRepository).save(existing);
    }

    @Test
    void rejectsReactivationOfCompletedSignup() {

        configureOpportunity(
                createOpportunity(futureStart, true)
        );

        configureExistingSignup(
                createSignup("COMPLETED")
        );

        assertThrows(
                IllegalStateException.class,
                () -> signupService.signUp(
                        MEMBER_ID,
                        OPPORTUNITY_ID,
                        null
                )
        );

        verify(signupRepository, never()).save(any());
    }

    @Test
    void rejectsSignupForInactiveOpportunity() {

        configureOpportunity(
                createOpportunity(futureStart, false)
        );

        assertThrows(
                IllegalStateException.class,
                () -> signupService.signUp(
                        MEMBER_ID,
                        OPPORTUNITY_ID,
                        null
                )
        );

        verify(signupRepository, never()).save(any());
    }

    @Test
    void rejectsSignupForHistoricalOpportunity() {

        configureOpportunity(
                createOpportunity(pastStart, true)
        );

        assertThrows(
                IllegalStateException.class,
                () -> signupService.signUp(
                        MEMBER_ID,
                        OPPORTUNITY_ID,
                        null
                )
        );

        verify(signupRepository, never()).save(any());
    }

    // ---------------------------------------------------------
    // Roster and participation tests
    // ---------------------------------------------------------

    @Test
    void retrievesVolunteerRosterWithLimitedMemberFields() {

        VolunteerSignup signup =
                createSignup("SIGNED_UP");

        User member = mock(User.class);

        when(member.getUserId()).thenReturn(MEMBER_ID);
        when(member.getFirstName()).thenReturn("Frontend");
        when(member.getLastName()).thenReturn("Validation");

        when(opportunityRepository.existsById(
                OPPORTUNITY_ID
        )).thenReturn(true);

        when(signupRepository
                .findByOpportunityIdOrderBySignupDateAsc(
                        OPPORTUNITY_ID
                )).thenReturn(List.of(signup));

        when(userRepository.findAllById(
                List.of(MEMBER_ID)
        )).thenReturn(List.of(member));

        List<VolunteerRosterResponse> result =
                participationService.getRoster(
                        OPPORTUNITY_ID
                );

        assertEquals(1, result.size());
        assertEquals(SIGNUP_ID, result.get(0).signupId());
        assertEquals(MEMBER_ID, result.get(0).userId());

        assertEquals(
                "Frontend",
                result.get(0).firstName()
        );

        assertEquals(
                "SIGNED_UP",
                result.get(0).status()
        );

        assertEquals(
                7,
                VolunteerRosterResponse.class
                        .getRecordComponents().length
        );
    }

    @Test
    void recordsCompletedHistoricalParticipation() {

        VolunteerSignup signup =
                createSignup("SIGNED_UP");

        configureParticipation(
                createOpportunity(pastStart, true),
                signup
        );

        configureSignupSave();

        VolunteerRosterResponse result =
                participationService.updateParticipation(
                        OPPORTUNITY_ID,
                        SIGNUP_ID,
                        "COMPLETED"
                );

        assertEquals(SIGNUP_ID, result.signupId());
        assertEquals(MEMBER_ID, result.userId());
        assertEquals("COMPLETED", result.status());

        verify(signupRepository).save(signup);
    }

    @Test
    void rejectsPrematureParticipationCompletion() {

        configureParticipation(
                createOpportunity(futureStart, true),
                createSignup("SIGNED_UP")
        );

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> participationService.updateParticipation(
                        OPPORTUNITY_ID,
                        SIGNUP_ID,
                        "COMPLETED"
                )
        );

        assertEquals(
                HttpStatus.CONFLICT,
                exception.getStatusCode()
        );

        verify(signupRepository, never()).save(any());
    }

    @Test
    void cancelsActiveVolunteerSignup() {

        VolunteerSignup signup =
                createSignup("SIGNED_UP");

        configureParticipation(
                createOpportunity(futureStart, true),
                signup
        );

        configureSignupSave();

        VolunteerRosterResponse result =
                participationService.updateParticipation(
                        OPPORTUNITY_ID,
                        SIGNUP_ID,
                        "CANCELLED"
                );

        assertEquals("CANCELLED", result.status());
        assertEquals(SIGNUP_ID, result.signupId());

        verify(signupRepository).save(signup);
    }

    @Test
    void protectsCompletedParticipationFromCancellation() {

        configureParticipation(
                createOpportunity(pastStart, true),
                createSignup("COMPLETED")
        );

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> participationService.updateParticipation(
                        OPPORTUNITY_ID,
                        SIGNUP_ID,
                        "CANCELLED"
                )
        );

        assertEquals(
                HttpStatus.CONFLICT,
                exception.getStatusCode()
        );

        verify(signupRepository, never()).save(any());
    }

    @Test
    void rejectsSignupOutsideSelectedOpportunity() {

        configureOpportunity(
                createOpportunity(futureStart, true)
        );

        when(signupRepository.findBySignupIdAndOpportunityId(
                SIGNUP_ID,
                OPPORTUNITY_ID
        )).thenReturn(Optional.empty());

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> participationService.updateParticipation(
                        OPPORTUNITY_ID,
                        SIGNUP_ID,
                        "CANCELLED"
                )
        );

        assertEquals(
                HttpStatus.NOT_FOUND,
                exception.getStatusCode()
        );

        verify(signupRepository, never()).save(any());
    }
}
