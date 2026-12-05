
package edu.khas.cmpe343.menu;

import edu.khas.cmpe343.account.AccountService;
import edu.khas.cmpe343.account.DataAccessException;
import edu.khas.cmpe343.account.OperationResult;
import edu.khas.cmpe343.account.ProfileChange;
import edu.khas.cmpe343.account.ProfileField;
import edu.khas.cmpe343.account.SessionUser;
import edu.khas.cmpe343.account.UserProfile;
import edu.khas.cmpe343.ui.ConsoleTheme;

import java.util.Arrays;
import java.util.Optional;

/**
 * Displays profile settings and undo operations.
 */
public class ProfileMenu {

    private final AccountService accountService;

    private final AccountPrompt prompt;

    /**
     * Creates the profile menu.
     *
     * @param accountService account management service
     * @param prompt shared terminal helper
     */
    public ProfileMenu(
        AccountService accountService,
        AccountPrompt prompt
    ) {

        this.accountService = accountService;

        this.prompt = prompt;
    }

    /**
     * Displays profile settings for the logged-in user.
     *
     * @param session current user session
     */
    public void show(SessionUser session) {

        while (true) {
            ConsoleTheme.clearScreen();

            try {

                Optional<UserProfile> current =
                    accountService.getProfile(session.id());

                if (current.isEmpty()) {

                    prompt.error("Account not found.");

                    return;
                }

                UserProfile profile = current.get();

                prompt.header(
                    "PROFILE SETTINGS",
                    profile.toSessionUser()
                );

                prompt.option(1, "View Profile");
                prompt.option(2, "Change Username");
                prompt.option(3, "Change Name");
                prompt.option(4, "Change Surname");
                prompt.option(5, "Change E-mail");
                prompt.option(6, "Change Password");
                prompt.option(7, "Undo Last Profile Change");
                prompt.option(0, "Back");

                int choice = prompt.readChoice(
                    "Your choice: ", 0, 7
                );

                if (choice == 0) {
                    return;
                }
                ConsoleTheme.clearScreen();
                switch (choice) {

                    case 1 -> viewProfile(profile);

                    case 2 -> updateField(
                        profile, ProfileField.USERNAME
                    );

                    case 3 -> updateField(
                        profile, ProfileField.NAME
                    );

                    case 4 -> updateField(
                        profile, ProfileField.SURNAME
                    );

                    case 5 -> updateField(
                        profile, ProfileField.EMAIL
                    );

                    case 6 -> changePassword(profile.id());

                    case 7 -> undoChange(profile.id());

                }
                prompt.waitForBack();

            } catch (DataAccessException exception) {

                prompt.error(exception.getMessage());
                prompt.waitForBack();
                return;
            }
        }
    }

    /**
     * Displays the user's profile information.
     *
     * @param profile current user profile
     */
    private void viewProfile(UserProfile profile) {

        prompt.header(
            "MY PROFILE",
            profile.toSessionUser()
        );

        prompt.info("User ID: " + profile.id());

        prompt.info("Username: " + profile.username());

        prompt.info("Name: " + profile.name());

        prompt.info("Surname: " + profile.surname());

        prompt.info("Full Name: " + profile.fullName());

        prompt.info(
            "E-mail: " + displayValue(profile.email())
        );

        prompt.info("Role: " + profile.role());

        prompt.info(
            "Seller Status: " + profile.sellerStatus()
        );

        prompt.info(
            "Created At: " + profile.createdAt()
        );
    }

    /**
     * Validates and confirms a profile field update.
     *
     * @param profile current user profile
     * @param field field to update
     */
    private void updateField(
        UserProfile profile,
        ProfileField field
    ) {

        prompt.info(
            "Current " + field.label() + ": "
            + displayValue(profile.valueOf(field))
        );

        String newValue = prompt.readLine(
            "New " + field.label() + ": "
        );

        OperationResult validation =
            accountService.validateProfileChange(
                profile.id(),
                field,
                newValue
            );

        if (!validation.success()) {

            prompt.error(validation.message());

            return;
        }

        prompt.info(
            "Old value: "
            + displayValue(profile.valueOf(field))
        );

        prompt.info("New value: " + newValue);

        if (!prompt.confirm("Confirm this change?")) {

            prompt.info("Change cancelled.");

            return;
        }

        OperationResult result =
            accountService.updateProfileField(
                profile.id(),
                field,
                newValue
            );

        displayResult(result);
    }

    /**
     * Reads and confirms a password change.
     *
     * @param userId ID of the logged-in user
     */
    private void changePassword(int userId) {

        char[] currentPassword =
            prompt.readPassword("Current password: ");

        char[] newPassword = new char[0];

        char[] confirmation = new char[0];

        try {

            newPassword = prompt.readPassword(
                "New password: "
            );

            confirmation = prompt.readPassword(
                "Confirm new password: "
            );

            if (!Arrays.equals(newPassword, confirmation)) {

                prompt.error("Passwords do not match.");

                return;
            }

            if (!prompt.confirm("Confirm password change?")) {

                prompt.info("Password change cancelled.");

                return;
            }

            OperationResult result =
                accountService.changePassword(
                    userId,
                    currentPassword,
                    newPassword
                );

            displayResult(result);

        } finally {

            Arrays.fill(currentPassword, '\0');

            Arrays.fill(newPassword, '\0');

            Arrays.fill(confirmation, '\0');
        }
    }

    /**
     * Displays the latest profile change and requests undo confirmation.
     *
     * @param userId ID of the logged-in user
     */
    private void undoChange(int userId) {

        Optional<ProfileChange> latest =
            accountService.findUndoableChange(userId);

        if (latest.isEmpty()) {

            prompt.info("There are no changes to undo.");

            return;
        }

        ProfileChange change = latest.get();

        prompt.info(
            "Field: " + change.field().label()
        );

        if (change.field() != ProfileField.PASSWORD) {
            prompt.info("Current value: " + displayValue(change.newValue()));
            prompt.info("Previous value: " + displayValue(change.oldValue()));
        }

        prompt.info(
            "Changed at: " + change.changedAt()
        );

        if (!prompt.confirm("Undo this change?")) {

            prompt.info("Undo cancelled.");

            return;
        }

        char[] currentPassword = change.field() == ProfileField.PASSWORD
            ? prompt.readPassword("Current password: ")
            : new char[0];
        try {
            displayResult(accountService.undoChange(userId, change.id(), currentPassword));
        } finally {
            Arrays.fill(currentPassword, '\0');
        }
    }

    /**
     * Displays the result of an account operation.
     *
     * @param result operation result
     */
    private void displayResult(OperationResult result) {

        if (result.success()) {

            prompt.success(result.message());

        } else {

            prompt.error(result.message());
        }
    }

    /**
     * Converts a nullable value into readable text.
     *
     * @param value original value
     * @return readable value
     */
    private String displayValue(String value) {

        return value == null ? "(Not set)" : value;
    }
}
