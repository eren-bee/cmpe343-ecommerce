package edu.khas.cmpe343;

import edu.khas.cmpe343.account.AccountService;
import edu.khas.cmpe343.account.AuthService;
import edu.khas.cmpe343.account.SessionUser;
import edu.khas.cmpe343.config.DatabaseConnection;
import edu.khas.cmpe343.menu.AccountPrompt;
import edu.khas.cmpe343.menu.AuthMenu;
import edu.khas.cmpe343.menu.RoleMenu;
import edu.khas.cmpe343.ui.ConsoleTheme;

import java.sql.SQLException;
import java.util.Arrays;
import java.util.NoSuchElementException;
import java.util.Optional;
import java.util.Scanner;

/**
 * Starts the application and manages the login cycle.
 */
public class Main {

    /**
     * Starts the store application.
     *
     * @param args command-line arguments
     */
    public static void main(String[] args) {
        ConsoleTheme.showStartup();

        Scanner scanner = new Scanner(System.in);
        AccountPrompt prompt = new AccountPrompt(scanner);

        try {
            char[] passwordInput =
                    prompt.readPassword("MySQL myuser password: ");

            String dbPassword;

            try {
                if (passwordInput.length == 0) {
                    prompt.error("The database password cannot be empty.");
                    return;
                }

                dbPassword = new String(passwordInput);
            } finally {
                Arrays.fill(passwordInput, '\0');
            }

            try {
                DatabaseConnection.verify(dbPassword);
            } catch (SQLException error) {
                prompt.error("28000".equals(error.getSQLState())
                        ? "MySQL rejected the myuser password. Check it and restart."
                        : "Database unavailable or incomplete. Check MySQL and run start.ps1 -Setup.");
                return;
            }
            AuthService authService = new AuthService(dbPassword);
            AccountService accountService =
                    new AccountService(dbPassword);
            AuthMenu authMenu =
                    new AuthMenu(authService, prompt);

            while (true) {
                Optional<SessionUser> session = authMenu.show();

                if (session.isEmpty()) {
                    break;
                }

                RoleMenu roleMenu = new RoleMenu(
                        session.get(),
                        authService,
                        accountService,
                        prompt,
                        dbPassword
                );

                roleMenu.show();
            }
        } catch (NoSuchElementException endOfInput) {
            prompt.info("Input ended. Closing the store.");
        } catch (RuntimeException error) {
            prompt.error(
                    "The application could not continue: "
                            + error.getMessage()
            );
        } finally {
            ConsoleTheme.showShutdown();
        }
    }
}
