
package edu.khas.cmpe343.menu;

import edu.khas.cmpe343.account.AuthService;
import edu.khas.cmpe343.account.DataAccessException;
import edu.khas.cmpe343.account.OperationResult;
import edu.khas.cmpe343.account.SessionUser;

import java.util.Arrays;
import java.util.Optional;

/**
 * Displays login and registration operations.
 */
public class AuthMenu {

    private final AuthService authService;

    private final AccountPrompt prompt;

    /**
     * Creates the authentication menu.
     *
     * @param authService authentication service
     * @param prompt shared terminal helper
     */
    public AuthMenu(
        AuthService authService,
        AccountPrompt prompt
    ) {

        this.authService = authService;

        this.prompt = prompt;
    }

    /**
     * Displays the authentication menu until login or exit.
     *
     * @return authenticated session or an empty Optional
     */
    public Optional<SessionUser> show() {

        while (true) {

            prompt.header("WELCOME - LOGIN / REGISTER", null);

            prompt.option(1, "Login");
            prompt.option(2, "Register");
            prompt.option(0, "Exit");

            int choice = prompt.readChoice(
                "Your choice: ", 0, 2
            );

            try {

                switch (choice) {

                    case 1 -> {

                        Optional<SessionUser> session = login();

                        if (session.isPresent()) {
                            return session;
                        }
                    }

                    case 2 -> register();

                    case 0 -> {
                        return Optional.empty();
                    }
                }

            } catch (DataAccessException exception) {

                prompt.error(exception.getMessage());
            }
        }
    }

    /**
     * Reads credentials and authenticates the user.
     *
     * @return authenticated session
     */
    private Optional<SessionUser> login() {

        prompt.header("LOGIN", null);

        String username = prompt.readLine("Username: ");

        char[] password = prompt.readPassword("Password: ");

        try {

            Optional<SessionUser> session =
                authService.login(username, password);

            if (session.isPresent()) {

                prompt.success(
                    "Welcome, " + session.get().fullName() + "!"
                );

            } else {

                prompt.error("Invalid username or password.");
            }

            return session;

        } finally {

            Arrays.fill(password, '\0');
        }
    }

    /**
     * Reads registration information and creates an account.
     */
    private void register() {

        prompt.header("REGISTER", null);

        String username = prompt.readLine("Username: ");

        String name = prompt.readLine("Name: ");

        String surname = prompt.readLine("Surname: ");

        String email = prompt.readLine("E-mail: ");

        char[] password = prompt.readPassword("Password: ");

        char[] confirmation = new char[0];

        try {

            confirmation = prompt.readPassword(
                "Confirm password: "
            );

            if (!Arrays.equals(password, confirmation)) {

                prompt.error("Passwords do not match.");

                return;
            }

            if (!prompt.confirm("Create this account?")) {

                prompt.info("Registration cancelled.");

                return;
            }

            OperationResult result = authService.register(
                username,
                name,
                surname,
                email,
                password
            );

            if (result.success()) {

                prompt.success(result.message());

            } else {

                prompt.error(result.message());
            }

        } finally {

            Arrays.fill(password, '\0');

            Arrays.fill(confirmation, '\0');
        }
    }
}
