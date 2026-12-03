package org.nlic.connect.dto;

import java.util.List;

/**
 * Represents account information available to
 * authorized NLIC Connect administrators.
 *
 * Excludes passwords, password hashes, addresses,
 * and other unnecessary personal information.
 *
 * @author James Pinto
 */
public record AdminMemberResponse(

        Long userId,
        String firstName,
        String lastName,
        String email,
        boolean active,
        List<String> roles

) {
}