
package org.nlic.connect.dto;

import jakarta.validation.Validation;
import jakarta.validation.Validator;
import jakarta.validation.ValidatorFactory;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.junit.jupiter.params.provider.NullSource;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Automated validation tests for NLIC Connect
 * member registration requests.
 *
 * Verifies required fields, password requirements,
 * and server-side email format validation.
 *
 * @author James Pinto
 */
class RegistrationRequestValidationTest {

    private static ValidatorFactory factory;
    private static Validator validator;

    @BeforeAll
    static void setUp() {
        factory = Validation.buildDefaultValidatorFactory();
        validator = factory.getValidator();
    }

    @AfterAll
    static void tearDown() {
        factory.close();
    }

    @Test
    void validRegistrationShouldPass() {

        RegistrationRequest request =
            new RegistrationRequest(
                "Registration",
                "Tester",
                "test@example.com",
                "StrongPassword123!"
            );

        assertTrue(
            validator.validate(request).isEmpty()
        );
    }

    @Test
    void shortPasswordShouldBeRejected() {

        RegistrationRequest request =
            new RegistrationRequest(
                "Registration",
                "Tester",
                "test@example.com",
                "Short123"
            );

        assertTrue(
            validator.validate(request).stream()
                .anyMatch(violation ->
                    violation.getPropertyPath()
                        .toString().equals("password")
                )
        );
    }

    /**
     * Rejects malformed, incomplete, and missing
     * email addresses during registration.
     *
     * Regression coverage for TC-37.
     */
    @ParameterizedTest
    @NullSource
    @ValueSource(strings = {
        "invalid-email",
        "member@example",
        "member@",
        "@example.com",
        "member.example.com",
        "member@example.",
        "member name@example.com",
        "member@@example.com",
        "",
        "   "
    })
    void invalidEmailShouldBeRejected(String email) {

        RegistrationRequest request =
            new RegistrationRequest(
                "Registration",
                "Tester",
                email,
                "StrongPassword123!"
            );

        assertTrue(
            validator.validate(request).stream()
                .anyMatch(violation ->
                    violation.getPropertyPath()
                        .toString().equals("email")
                ),
            "Expected email validation to reject: " + email
        );
    }

    /**
     * Ensures stricter validation does not reject
     * supported legitimate email formats.
     */
    @ParameterizedTest
    @ValueSource(strings = {
        "member@example.com",
        "member@example.org",
        "member@example.net",
        "member@example.edu",
        "first.last+church@example.com",
        "member@mail.example.co.uk"
    })
    void validEmailFormatsShouldBeAccepted(String email) {

        RegistrationRequest request =
            new RegistrationRequest(
                "Registration",
                "Tester",
                email,
                "StrongPassword123!"
            );

        assertTrue(
            validator.validate(request).isEmpty(),
            "Expected email validation to accept: " + email
        );
    }

    @Test
    void blankFirstNameShouldBeRejected() {

        RegistrationRequest request =
            new RegistrationRequest(
                "",
                "Tester",
                "test@example.com",
                "StrongPassword123!"
            );

        assertTrue(
            validator.validate(request).stream()
                .anyMatch(violation ->
                    violation.getPropertyPath()
                        .toString().equals("firstName")
                )
        );
    }
}
