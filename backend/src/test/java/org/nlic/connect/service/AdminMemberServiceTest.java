
package org.nlic.connect.service;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

import org.mockito.ArgumentCaptor;

import org.nlic.connect.dto.AdminMemberUpdateRequest;
import org.nlic.connect.model.Role;
import org.nlic.connect.model.User;
import org.nlic.connect.model.UserRole;
import org.nlic.connect.repository.RoleRepository;
import org.nlic.connect.repository.UserRepository;
import org.nlic.connect.repository.UserRoleRepository;

import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

/**
 * Automated tests for administrative member management.
 *
 * Verifies account retrieval, role assignment,
 * account activation, authorization restrictions,
 * and administrator lockout safeguards.
 *
 * @author James Pinto
 */
class AdminMemberServiceTest {

    private static final String ADMIN_EMAIL =
            "admin@nlicconnect.local";

    private static final Long ADMIN_ID = 1L;
    private static final Long MEMBER_ID = 7L;

    private UserRepository userRepository;
    private RoleRepository roleRepository;
    private UserRoleRepository userRoleRepository;

    private AdminMemberService service;

    @BeforeEach
    void setUp() {

        userRepository = mock(UserRepository.class);
        roleRepository = mock(RoleRepository.class);
        userRoleRepository = mock(UserRoleRepository.class);

        service = new AdminMemberService(
                userRepository,
                roleRepository,
                userRoleRepository
        );
    }

    /**
     * Creates a simulated database role.
     */
    private Role createRole(Long id, String name) {

        Role role = mock(Role.class);

        when(role.getRoleId()).thenReturn(id);
        when(role.getRoleName()).thenReturn(name);
        when(role.isActive()).thenReturn(true);

        return role;
    }

    /**
     * Creates a simulated user account.
     */
    private User createUser(
            Long id,
            String email,
            boolean active) {

        User user = mock(User.class);

        when(user.getUserId()).thenReturn(id);
        when(user.getEmail()).thenReturn(email);
        when(user.isActive()).thenReturn(active);

        return user;
    }

    /**
     * Establishes an authorized administrator.
     */
    private void authorizeAdministrator() {

        Role adminRole = createRole(1L, "ADMIN");

        User administrator = createUser(
                ADMIN_ID,
                ADMIN_EMAIL,
                true
        );

        when(roleRepository.findByRoleNameForUpdate("ADMIN"))
                .thenReturn(Optional.of(adminRole));

        when(userRepository.findByEmail(ADMIN_EMAIL))
                .thenReturn(Optional.of(administrator));

        when(userRepository.existsByEmailAndActiveTrue(
                ADMIN_EMAIL))
                .thenReturn(true);

        when(userRoleRepository.existsByUserIdAndRoleId(
                ADMIN_ID, 1L))
                .thenReturn(true);
    }

    /**
     * Verifies directory retrieval and role mapping.
     */
    @Test
    void shouldReturnMemberDirectory() {

        User member = createUser(
                MEMBER_ID,
                "member@example.com",
                true
        );

        when(member.getFirstName()).thenReturn("Test");
        when(member.getLastName()).thenReturn("Member");

        Role memberRole = createRole(3L, "MEMBER");

        UserRole assignment = mock(UserRole.class);

        when(assignment.getUserId()).thenReturn(MEMBER_ID);
        when(assignment.getRoleId()).thenReturn(3L);

        when(roleRepository.findAll())
                .thenReturn(List.of(memberRole));

        when(userRoleRepository.findAll())
                .thenReturn(List.of(assignment));

        when(userRepository.findAll(any(Sort.class)))
                .thenReturn(List.of(member));

        var results = service.getMembers();

        assertEquals(1, results.size());
        assertEquals(MEMBER_ID, results.get(0).userId());
        assertEquals("Test", results.get(0).firstName());
        assertEquals("Member", results.get(0).lastName());
        assertEquals(
                "member@example.com",
                results.get(0).email()
        );
        assertTrue(results.get(0).active());

        assertEquals(
                List.of("MEMBER"),
                results.get(0).roles()
        );
    }

    /**
     * Verifies authorized role replacement.
     */
    @Test
    void shouldPromoteMemberToLeader() {

        authorizeAdministrator();

        User member = createUser(
                MEMBER_ID,
                "member@example.com",
                true
        );

        Role leaderRole = createRole(2L, "LEADER");

        UserRole existingAssignment = mock(UserRole.class);

        when(existingAssignment.getRoleId())
                .thenReturn(3L);

        when(userRepository.findById(MEMBER_ID))
                .thenReturn(Optional.of(member));

        when(roleRepository.findByRoleNameAndActiveTrue(
                "LEADER"))
                .thenReturn(Optional.of(leaderRole));

        when(userRoleRepository.findByUserId(MEMBER_ID))
                .thenReturn(List.of(existingAssignment));

        var result = service.updateMember(
                MEMBER_ID,
                new AdminMemberUpdateRequest("LEADER", true),
                ADMIN_EMAIL
        );

        verify(userRoleRepository)
                .deleteAll(List.of(existingAssignment));

        verify(userRoleRepository).flush();

        ArgumentCaptor<UserRole> captor =
                ArgumentCaptor.forClass(UserRole.class);

        verify(userRoleRepository).save(captor.capture());

        assertEquals(
                MEMBER_ID,
                captor.getValue().getUserId()
        );

        assertEquals(
                2L,
                captor.getValue().getRoleId()
        );

        assertEquals(List.of("LEADER"), result.roles());

        verify(member).setActive(true);
        verify(userRepository).save(member);
    }

    /**
     * Verifies account activation and deactivation
     * without replacing an unchanged role.
     */
    @ParameterizedTest
    @ValueSource(booleans = {true, false})
    void shouldUpdateAccountStatus(boolean active) {

        authorizeAdministrator();

        User member = createUser(
                MEMBER_ID,
                "member@example.com",
                active
        );

        Role memberRole = createRole(3L, "MEMBER");

        UserRole assignment = mock(UserRole.class);

        when(assignment.getRoleId()).thenReturn(3L);

        when(userRepository.findById(MEMBER_ID))
                .thenReturn(Optional.of(member));

        when(roleRepository.findByRoleNameAndActiveTrue(
                "MEMBER"))
                .thenReturn(Optional.of(memberRole));

        when(userRoleRepository.findByUserId(MEMBER_ID))
                .thenReturn(List.of(assignment));

        var result = service.updateMember(
                MEMBER_ID,
                new AdminMemberUpdateRequest(
                        "MEMBER",
                        active
                ),
                ADMIN_EMAIL
        );

        verify(member).setActive(active);
        verify(userRepository).save(member);

        verify(userRoleRepository, never())
                .deleteAll(anyList());

        verify(userRoleRepository, never())
                .save(any(UserRole.class));

        assertEquals(active, result.active());
        assertEquals(List.of("MEMBER"), result.roles());
    }

    /**
     * Prevents administrators from demoting or
     * deactivating their own accounts.
     */
    @ParameterizedTest
    @CsvSource({
            "MEMBER, true",
            "ADMIN, false"
    })
    void shouldRejectAdministratorSelfModification(
            String role,
            boolean active) {

        authorizeAdministrator();

        var exception = assertThrows(
                ResponseStatusException.class,
                () -> service.updateMember(
                        ADMIN_ID,
                        new AdminMemberUpdateRequest(
                                role,
                                active
                        ),
                        ADMIN_EMAIL
                )
        );

        assertEquals(
                HttpStatus.CONFLICT,
                exception.getStatusCode()
        );

        verify(userRepository, never())
                .save(any(User.class));

        verify(userRoleRepository, never())
                .deleteAll(anyList());

        verify(userRoleRepository, never())
                .save(any(UserRole.class));
    }

    /**
     * Prevents unauthorized account modifications.
     */
    @Test
    void shouldRejectNonAdministrator() {

        Role adminRole = createRole(1L, "ADMIN");

        User unauthorizedUser = createUser(
                8L,
                "member@example.com",
                true
        );

        when(roleRepository.findByRoleNameForUpdate("ADMIN"))
                .thenReturn(Optional.of(adminRole));

        when(userRepository.findByEmail(
                "member@example.com"))
                .thenReturn(Optional.of(unauthorizedUser));

        when(userRepository.existsByEmailAndActiveTrue(
                "member@example.com"))
                .thenReturn(true);

        when(userRoleRepository.existsByUserIdAndRoleId(
                8L, 1L))
                .thenReturn(false);

        var exception = assertThrows(
                ResponseStatusException.class,
                () -> service.updateMember(
                        MEMBER_ID,
                        new AdminMemberUpdateRequest(
                                "ADMIN",
                                true
                        ),
                        "member@example.com"
                )
        );

        assertEquals(
                HttpStatus.FORBIDDEN,
                exception.getStatusCode()
        );

        verify(userRepository, never())
                .save(any(User.class));

        verify(userRoleRepository, never())
                .save(any(UserRole.class));
    }

    @Test
    void shouldRejectInactiveAdministrator() {

        authorizeAdministrator();

        when(userRepository.existsByEmailAndActiveTrue(
                ADMIN_EMAIL))
                .thenReturn(false);

        var exception = assertThrows(
                ResponseStatusException.class,
                () -> service.updateMember(
                        MEMBER_ID,
                        new AdminMemberUpdateRequest(
                                "LEADER",
                                true
                        ),
                        ADMIN_EMAIL
                )
        );

        assertEquals(
                HttpStatus.FORBIDDEN,
                exception.getStatusCode()
        );

        verify(userRepository, never())
                .save(any(User.class));
    }

    @Test
    void shouldRejectNonexistentMember() {

        authorizeAdministrator();

        when(userRepository.findById(999L))
                .thenReturn(Optional.empty());

        var exception = assertThrows(
                ResponseStatusException.class,
                () -> service.updateMember(
                        999L,
                        new AdminMemberUpdateRequest(
                                "MEMBER",
                                true
                        ),
                        ADMIN_EMAIL
                )
        );

        assertEquals(
                HttpStatus.NOT_FOUND,
                exception.getStatusCode()
        );

        verify(userRepository, never())
                .save(any(User.class));
    }

    @Test
    void shouldRejectUnavailableRole() {

        authorizeAdministrator();

        User member = createUser(
                MEMBER_ID,
                "member@example.com",
                true
        );

        when(userRepository.findById(MEMBER_ID))
                .thenReturn(Optional.of(member));

        when(roleRepository.findByRoleNameAndActiveTrue(
                "LEADER"))
                .thenReturn(Optional.empty());

        var exception = assertThrows(
                ResponseStatusException.class,
                () -> service.updateMember(
                        MEMBER_ID,
                        new AdminMemberUpdateRequest(
                                "LEADER",
                                true
                        ),
                        ADMIN_EMAIL
                )
        );

        assertEquals(
                HttpStatus.BAD_REQUEST,
                exception.getStatusCode()
        );

        verify(userRepository, never())
                .save(any(User.class));

        verify(userRoleRepository, never())
                .deleteAll(anyList());

        verify(userRoleRepository, never())
                .save(any(UserRole.class));
    }
}
