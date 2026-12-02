package com.chaintrace.company;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Checks both password schemes a company can declare in its YAML file, including
 * the edge cases (empty and null input) that a broken company record could produce.
 */
class PasswordEncodingTest {

    /** SHA-256 of "demo123", as stored in the BMW India mock database. */
    private static final String SHA256_OF_DEMO123 = "d3ad9315b7be5dd53b31a273b3b3aba5defe700808305aa16a3062b76658a791";
    /** SHA-256 of the empty string. */
    private static final String SHA256_OF_EMPTY = "e3b0c44298fc1c149afbf4c8996fb92427ae41e4649b934ca495991b7852b855";
    /** BCrypt hash of "demo123", as stored in the test-only second company's database. */
    private static final String BCRYPT_OF_DEMO123 = "$2a$10$m7YezGdRT5Dfk2JltFspH.NO.zSfmmSkrVpESYPAq/3QzGADYnio6";

    @Test
    void sha256AcceptsRightPassword() {
        assertTrue(PasswordEncoding.SHA256.matches("demo123", SHA256_OF_DEMO123));
    }

    @Test
    void sha256IgnoresCaseAndSpacesInStoredHex() {
        assertTrue(PasswordEncoding.SHA256.matches("demo123", "  " + SHA256_OF_DEMO123.toUpperCase() + " "));
    }

    @Test
    void sha256RejectsWrongPassword() {
        assertFalse(PasswordEncoding.SHA256.matches("demo124", SHA256_OF_DEMO123));
        assertFalse(PasswordEncoding.SHA256.matches("Demo123", SHA256_OF_DEMO123));
    }

    @Test
    void sha256RejectsEmptyPasswordAndBadStoredValues() {
        assertFalse(PasswordEncoding.SHA256.matches("", SHA256_OF_DEMO123));
        assertFalse(PasswordEncoding.SHA256.matches("demo123", ""));
        assertFalse(PasswordEncoding.SHA256.matches("demo123", "not-hex"));
        // The empty password only matches the hash of the empty string, as SHA-256 should.
        assertTrue(PasswordEncoding.SHA256.matches("", SHA256_OF_EMPTY));
    }

    @Test
    void bcryptAcceptsRightPassword() {
        assertTrue(PasswordEncoding.BCRYPT.matches("demo123", BCRYPT_OF_DEMO123));
    }

    @Test
    void bcryptRejectsWrongPassword() {
        assertFalse(PasswordEncoding.BCRYPT.matches("demo124", BCRYPT_OF_DEMO123));
    }

    @Test
    void bcryptRejectsEmptyPasswordAndBadStoredValues() {
        assertFalse(PasswordEncoding.BCRYPT.matches("", BCRYPT_OF_DEMO123));
        assertFalse(PasswordEncoding.BCRYPT.matches("demo123", ""));
        assertFalse(PasswordEncoding.BCRYPT.matches("demo123", null));
        assertFalse(PasswordEncoding.BCRYPT.matches("demo123", SHA256_OF_DEMO123)); // not a BCrypt value
    }

    /**
     * A null password never reaches these methods in the app: LoginRequest marks it
     * {@code @NotBlank}, so the API answers 400 first. Calling them with null directly
     * fails loudly rather than reporting a match.
     */
    @Test
    void nullPasswordIsNeverAMatch() {
        assertThrows(RuntimeException.class, () -> PasswordEncoding.SHA256.matches(null, SHA256_OF_DEMO123));
        assertThrows(RuntimeException.class, () -> PasswordEncoding.BCRYPT.matches(null, BCRYPT_OF_DEMO123));
    }
}
