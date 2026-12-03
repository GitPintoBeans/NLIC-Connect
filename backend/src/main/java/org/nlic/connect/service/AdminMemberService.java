
package org.nlic.connect.service;

import org.nlic.connect.dto.AdminMemberResponse;
import org.nlic.connect.model.Role;
import org.nlic.connect.model.UserRole;
import org.nlic.connect.repository.RoleRepository;
import org.nlic.connect.repository.UserRepository;
import org.nlic.connect.repository.UserRoleRepository;
import org.nlic.connect.dto.AdminMemberUpdateRequest;
import org.nlic.connect.model.User;

import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;

/**
 * Provides administrative account management
 * functionality for NLIC Connect.
 *
 * @author James Pinto
 */
@Service
public class AdminMemberService {

    private final UserRepository userRepository;
    private final RoleRepository roleRepository;
    private final UserRoleRepository userRoleRepository;

    public AdminMemberService(
            UserRepository userRepository,
            RoleRepository roleRepository,
            UserRoleRepository userRoleRepository) {

        this.userRepository = userRepository;
        this.roleRepository = roleRepository;
        this.userRoleRepository = userRoleRepository;
    }

    /**
     * Retrieves registered accounts and their
     * active authorization roles.
     *
     * Only account management information is
     * included in the response.
     */
    @Transactional(readOnly = true)
    public List<AdminMemberResponse> getMembers() {

        // Retrieve active role definitions.
        Map<Long, String> roleNames = roleRepository
                .findAll()
                .stream()
                .filter(Role::isActive)
                .collect(Collectors.toMap(
                        Role::getRoleId,
                        Role::getRoleName
                ));

        // Group role assignments by user ID.
        Map<Long, List<UserRole>> assignments =
                userRoleRepository.findAll()
                        .stream()
                        .collect(Collectors.groupingBy(
                                UserRole::getUserId
                        ));

        // Retrieve accounts in alphabetical order.
        return userRepository.findAll(
                Sort.by("lastName", "firstName", "userId")
        ).stream().map(user -> {

            List<String> roles = assignments
                    .getOrDefault(
                            user.getUserId(),
                            List.of()
                    )
                    .stream()
                    .map(assignment ->
                            roleNames.get(
                                    assignment.getRoleId()
                            )
                    )
                    .filter(Objects::nonNull)
                    .distinct()
                    .sorted()
                    .toList();

            return new AdminMemberResponse(
                    user.getUserId(),
                    user.getFirstName(),
                    user.getLastName(),
                    user.getEmail(),
                    user.isActive(),
                    roles
            );

        }).toList();
    }

    /**
     * Updates a member's authorization role
     * and account activation status.
     *
     * Prevents administrators from modifying
     * their own administrative account.
     *
     * All database changes occur within
     * a single transaction.
     */
    @Transactional
    public AdminMemberResponse updateMember(
            Long userId,
            AdminMemberUpdateRequest request,
            String authenticatedEmail) {

        // Serialize administrative account changes.
        Role adminRole = roleRepository
                .findByRoleNameForUpdate("ADMIN")
                .filter(Role::isActive)
                .orElseThrow(() ->
                        new ResponseStatusException(
                                HttpStatus.CONFLICT,
                                "Administrator role is unavailable."
                        )
                );

        // Recheck the acting administrator's permissions
        // inside the administrative transaction.
        User administrator = userRepository
                .findByEmail(authenticatedEmail)
                .orElseThrow(() ->
                        new ResponseStatusException(
                                HttpStatus.FORBIDDEN,
                                "Administrator account not found."
                        )
                );

        if (!userRepository.existsByEmailAndActiveTrue(
                    authenticatedEmail)
                || !userRoleRepository.existsByUserIdAndRoleId(
                        administrator.getUserId(),
                        adminRole.getRoleId())) {

            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "Administrator access is required."
            );
        }

        // Prevent self-demotion and self-deactivation.
        if (administrator.getUserId().equals(userId)) {

            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "You cannot modify your own administrative account."
            );
        }

        // Retrieve the target account.
        User member = userRepository.findById(userId)
                .orElseThrow(() ->
                        new ResponseStatusException(
                                HttpStatus.NOT_FOUND,
                                "Member account not found."
                        )
                );

        // Locate the requested active authorization role.
        Role requestedRole = roleRepository
                .findByRoleNameAndActiveTrue(request.role())
                .orElseThrow(() ->
                        new ResponseStatusException(
                                HttpStatus.BAD_REQUEST,
                                "Requested role is unavailable."
                        )
                );

        List<UserRole> existingAssignments =
                userRoleRepository.findByUserId(userId);

        boolean roleUnchanged =
                existingAssignments.size() == 1
                && requestedRole.getRoleId().equals(
                        existingAssignments.get(0).getRoleId()
                );

        // Replace existing role assignments when necessary.
        if (!roleUnchanged) {

            userRoleRepository.deleteAll(existingAssignments);
            userRoleRepository.flush();

            UserRole assignment = new UserRole();

            assignment.setUserId(userId);
            assignment.setRoleId(requestedRole.getRoleId());

            userRoleRepository.save(assignment);
        }

        // Update account status without deleting member data.
        member.setActive(request.active());

        userRepository.save(member);

        // Return only approved administrative fields.
        return new AdminMemberResponse(
                member.getUserId(),
                member.getFirstName(),
                member.getLastName(),
                member.getEmail(),
                member.isActive(),
                List.of(requestedRole.getRoleName())
        );
    }
}
