
package edu.khas.cmpe343.menu;

import edu.khas.cmpe343.account.AuthService;
import edu.khas.cmpe343.account.DataAccessException;
import edu.khas.cmpe343.account.InputValidator;
import edu.khas.cmpe343.account.OperationResult;
import edu.khas.cmpe343.account.SessionUser;
import edu.khas.cmpe343.ui.ConsoleTheme;

import java.util.Arrays;
import java.util.Optional;
import java.util.function.Function;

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

            ConsoleTheme.clearScreen();
            prompt.header("HAS EXPRESS | LOGIN / REGISTER", null);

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
                        prompt.waitForBack();
                    }

                    case 2 -> register();

                    case 0 -> {
                        ConsoleTheme.clearScreen();
                        return Optional.empty();
                    }
                }

            } catch (DataAccessException exception) {

                prompt.error(exception.getMessage());
                prompt.waitForBack();
            }
        }
    }

    /**
     * Reads credentials and authenticates the user.
     *
     * @return authenticated session
     */
    private Optional<SessionUser> login() {

        ConsoleTheme.clearScreen();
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

        ConsoleTheme.clearScreen();
        prompt.header("CHOOSE AN ACCOUNT TYPE", null);
        prompt.option(1, "Customer");
        prompt.option(2, "Seller application");
        prompt.option(0, "Back");
        int accountType = prompt.readChoice("Your choice: ", 0, 2);
        if (accountType == 0) {
            return;
        }
        boolean applyForSeller = accountType == 2;
        ConsoleTheme.clearScreen();
        prompt.header(applyForSeller ? "SELLER APPLICATION" : "CUSTOMER REGISTRATION", null);
        if (applyForSeller) {
            prompt.info("Your account can shop while an administrator reviews the application.");
        }

        String username = readValidated("Username (3-30 characters): ", InputValidator::username);

        String name = readValidated("Name: ", value -> InputValidator.personName(value, "Name"));

        String surname = readValidated("Surname: ", value -> InputValidator.personName(value, "Surname"));

        String email = prompt.readLine("E-mail: ");
        String storeName = applyForSeller
                ? readValidated("Store name (2-100 characters): ", InputValidator::storeName) : null;

        char[] password = prompt.readPassword("Password: ");

        char[] confirmation = new char[0];

        try {

            confirmation = prompt.readPassword(
                "Confirm password: "
            );

            if (!Arrays.equals(password, confirmation)) {

                prompt.error("Passwords do not match.");
                prompt.waitForBack();

                return;
            }

            if (!prompt.confirm("Create this account?")) {

                prompt.info("Registration cancelled.");
                prompt.waitForBack();

                return;
            }

            OperationResult result = authService.register(
                username,
                name,
                surname,
                email,
                password,
                applyForSeller,
                storeName
            );

            if (result.success()) {

                prompt.success(result.message());

            } else {

                prompt.error(result.message());
            }
            prompt.waitForBack();

        } finally {

            Arrays.fill(password, '\0');

            Arrays.fill(confirmation, '\0');
        }
    }

    private String readValidated(String label, Function<String, Optional<String>> validate) {
        while (true) {
            String value = prompt.readLine(label);
            Optional<String> error = validate.apply(value);
            if (error.isEmpty()) {
                return value;
            }
            prompt.error(error.get());
        }
    }
}
