
package edu.khas.cmpe343.account;

import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;
import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.Base64;

/**
 * Provides secure password hashing and verification
 * using PBKDF2-HMAC-SHA256.
 */
public final class PasswordUtil {

    private static final String PREFIX = "pbkdf2_sha256";

    static final int ITERATIONS = 600_000;

    private static final int SALT_BYTES = 16;

    private static final int KEY_BITS = 256;

    private static final SecureRandom RANDOM = new SecureRandom();

    /**
     * Prevents creation of utility class instances.
     */
    private PasswordUtil() {
    }

    /**
     * Hashes a password using a randomly generated salt.
     *
     * @param password the original password
     * @return the encoded password hash
     */
    public static String hash(char[] password) {

        if (password == null || password.length == 0) {
            throw new IllegalArgumentException(
                "Password must not be empty."
            );
        }

        byte[] salt = new byte[SALT_BYTES];

        RANDOM.nextBytes(salt);

        byte[] passwordHash = pbkdf2(
            password, salt, ITERATIONS
        );

        Base64.Encoder encoder = Base64.getEncoder();

        return PREFIX
            + "$" + ITERATIONS
            + "$" + encoder.encodeToString(salt)
            + "$" + encoder.encodeToString(passwordHash);
    }

    /**
     * Verifies a password against its stored hash.
     *
     * @param password the password entered by the user
     * @param storedHash the hash stored in the database
     * @return true if the password matches
     */
    public static boolean verify(
        char[] password,
        String storedHash
    ) {

        if (password == null || storedHash == null) {
            return false;
        }

        String[] parts = storedHash.split("\\$");

        if (parts.length != 4 || !PREFIX.equals(parts[0])) {
            return false;
        }

        try {

            int iterations = Integer.parseInt(parts[1]);

            byte[] salt = Base64.getDecoder().decode(parts[2]);

            byte[] expectedHash =
                Base64.getDecoder().decode(parts[3]);

            if (iterations <= 0
                || iterations > 2_000_000
                || salt.length != SALT_BYTES
                || expectedHash.length != KEY_BITS / 8) {

                return false;
            }

            byte[] actualHash = pbkdf2(
                password, salt, iterations
            );

            return MessageDigest.isEqual(
                expectedHash, actualHash
            );

        } catch (IllegalArgumentException exception) {

            return false;
        }
    }

    /**
     * Generates a derived key using PBKDF2.
     *
     * @param password the original password
     * @param salt the random salt
     * @param iterations the iteration count
     * @return the generated hash
     */
    private static byte[] pbkdf2(
        char[] password,
        byte[] salt,
        int iterations
    ) {

        PBEKeySpec specification = new PBEKeySpec(
            password, salt, iterations, KEY_BITS
        );

        try {

            SecretKeyFactory factory =
                SecretKeyFactory.getInstance(
                    "PBKDF2WithHmacSHA256"
                );

            return factory.generateSecret(
                specification
            ).getEncoded();

        } catch (GeneralSecurityException exception) {

            throw new IllegalStateException(
                "PBKDF2 algorithm is not available.",
                exception
            );

        } finally {

            specification.clearPassword();
        }
    }
}
