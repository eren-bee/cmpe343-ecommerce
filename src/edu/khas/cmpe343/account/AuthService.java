
package edu.khas.cmpe343.account;

import java.sql.SQLException;
import java.util.Optional;

/**
 * Manages user registration, login and session refresh.
 */
public class AuthService {

    private static volatile String dummyHash;

    private final DbSupport db;

    private final UserRepository users;

    /**
     * Creates the authentication service.
     *
     * @param dbPassword MySQL connection password
     */
    public AuthService(String dbPassword) {

        this.db = new DbSupport(dbPassword);

        this.users = new UserRepository();
    }

    /**
     * Authenticates a user using a username and password.
     *
     * @param username username entered by the user
     * @param password password entered by the user
     * @return a session if authentication succeeds
     * @throws DataAccessException if a database error occurs
     */
    public Optional<SessionUser> login(
        String username,
        char[] password
    ) {

        if (username == null
            || username.isBlank()
            || password == null
            || password.length == 0) {

            return Optional.empty();
        }

        Optional<UserRepository.StoredUser> storedUser;

        try {

            storedUser = db.read(
                connection -> users.findByUsername(
                    connection,
                    username.trim()
                )
            );

        } catch (SQLException exception) {

            throw new DataAccessException(
                "Could not check login because "
                + "the database is unavailable.",
                exception
            );
        }

        if (storedUser.isEmpty()
            || storedUser.get().passwordHash() == null) {

            PasswordUtil.verify(
                password,
                getDummyHash()
            );

            return Optional.empty();
        }

        boolean passwordMatches = PasswordUtil.verify(
            password,
            storedUser.get().passwordHash()
        );

        if (!passwordMatches) {

            return Optional.empty();
        }

        return Optional.of(
            storedUser.get()
                .profile()
                .toSessionUser()
        );
    }

    /**
     * Registers a new customer account.
     *
     * @param username requested username
     * @param name user's first name
     * @param surname user's surname
     * @param email user's email address
     * @param password requested password
     * @param applyForSeller whether to submit an application during registration
     * @param storeName store name for a seller application
     * @return registration result
     * @throws DataAccessException if a database error occurs
     */
    public OperationResult register(
        String username,
        String name,
        String surname,
        String email,
        char[] password,
        boolean applyForSeller,
        String storeName
    ) {

        String cleanUsername = trim(username);

        String cleanName = trim(name);

        String cleanSurname = trim(surname);

        String cleanEmail = trim(email);
        String cleanStoreName = trim(storeName);
        Optional<String> validationError =
            InputValidator.username(cleanUsername)

            .or(() -> InputValidator.personName(
                cleanName, "Name"
            ))

            .or(() -> InputValidator.personName(
                cleanSurname, "Surname"
            ))

            .or(() -> InputValidator.email(
                cleanEmail
            ))

            .or(() -> applyForSeller ? InputValidator.storeName(cleanStoreName) : Optional.empty())

            .or(() -> InputValidator.newPassword(
                password
            ));

        if (validationError.isPresent()) {

            return OperationResult.fail(
                validationError.get()
            );
        }

        String passwordHash =
            PasswordUtil.hash(password);

        try {

            return db.inTransaction(connection -> {

                if (users.usernameTaken(
                    connection,
                    cleanUsername,
                    0
                )) {

                    return OperationResult.fail(
                        "This username is already taken."
                    );
                }

                if (users.emailTaken(
                    connection,
                    cleanEmail,
                    0
                )) {

                    return OperationResult.fail(
                        "This e-mail is already registered."
                    );
                }

                int userId = users.insert(
                    connection,
                    cleanUsername,
                    passwordHash,
                    cleanName,
                    cleanSurname,
                    cleanEmail,
                    Role.CUSTOMER,
                    applyForSeller ? SellerStatus.PENDING : SellerStatus.NONE
                );

                if (applyForSeller) {
                    users.insertSellerProfile(connection, userId, cleanStoreName);
                }
                return OperationResult.ok("Registration successful. "
                        + (applyForSeller ? "Your seller application is pending review. " : "")
                        + "You can now log in as '" + cleanUsername + "'.");
            });

        } catch (SQLException exception) {

            if (DbSupport.isConstraintViolation(exception)) {

                return OperationResult.fail(
                    "This username or e-mail "
                    + "is already registered."
                );
            }

            throw new DataAccessException(
                "Registration failed because "
                + "of a database error.",
                exception
            );
        }
    }

    /**
     * Refreshes the current user's session from MySQL.
     *
     * @param current current user session
     * @return updated session or an empty Optional
     * @throws DataAccessException if a database error occurs
     */
    public Optional<SessionUser> refreshSession(
        SessionUser current
    ) {

        try {

            return db.read(
                connection -> users.findById(
                    connection,
                    current.id(),
                    false
                )
            ).map(UserProfile::toSessionUser);

        } catch (SQLException exception) {

            throw new DataAccessException(
                "Could not refresh the session.",
                exception
            );
        }
    }

    /**
     * Returns a dummy password hash used to reduce
     * username enumeration through timing differences.
     *
     * @return dummy password hash
     */
    private static String getDummyHash() {

        String currentHash = dummyHash;

        if (currentHash == null) {

            synchronized (AuthService.class) {

                if (dummyHash == null) {

                    dummyHash = PasswordUtil.hash(
                        "dummy-password-for-timing"
                            .toCharArray()
                    );
                }

                currentHash = dummyHash;
            }
        }

        return currentHash;
    }

    /**
     * Removes leading and trailing whitespace.
     *
     * @param value original string
     * @return trimmed string or null
     */
    private static String trim(String value) {

        return value == null
            ? null
            : value.trim();
    }
}
