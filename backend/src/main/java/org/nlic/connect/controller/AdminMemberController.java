
package org.nlic.connect.controller;

import jakarta.validation.Valid;

import org.nlic.connect.dto.AdminMemberResponse;
import org.nlic.connect.dto.AdminMemberUpdateRequest;
import org.nlic.connect.service.AdminMemberService;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;

import java.util.List;

/**
 * REST controller for administrative member
 * management in NLIC Connect.
 *
 * Access is restricted to administrators
 * through the Spring Security configuration.
 *
 * @author James Pinto
 */
@RestController
@RequestMapping("/api/admin/members")
public class AdminMemberController {

    private final AdminMemberService memberService;

    public AdminMemberController(
            AdminMemberService memberService) {

        this.memberService = memberService;
    }

    /**
     * Returns registered accounts and their
     * assigned authorization roles.
     *
     * @return administrative member directory
     */
    @GetMapping
    public List<AdminMemberResponse> getMembers() {

        return memberService.getMembers();
    }

    /**
     * Updates the authorization role and activation
     * status of an existing member account.
     */
    @PutMapping("/{userId}")
    public AdminMemberResponse updateMember(
            @PathVariable Long userId,
            @Valid @RequestBody AdminMemberUpdateRequest request,
            Authentication authentication) {

        return memberService.updateMember(
                userId,
                request,
                authentication.getName()
        );
    }
}
