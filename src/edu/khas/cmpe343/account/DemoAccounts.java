
package edu.khas.cmpe343.account;

import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * Initializes the demo accounts required by the project.
 */
public final class DemoAccounts {

    /**
     * Represents the information of a demo account.
     */
    private record Demo(
        String username,
        String password,
        String name,
        String surname,
        String email,
        Role role,
        SellerStatus sellerStatus
    ) {
    }

    private static final List<Demo> DEMOS = List.of(

        new Demo(
            "cust",
            "cust",
            "Ayşe",
            "Yılmaz",
            "cust@example.com",
            Role.CUSTOMER,
            SellerStatus.NONE
        ),

        new Demo(
            "sell",
            "sell",
            "Mehmet",
            "Öztürk",
            "sell@example.com",
            Role.SELLER,
            SellerStatus.APPROVED
        ),

        new Demo(
            "admin",
            "admin",
            "Çağla",
            "Güneş",
            "admin@example.com",
            Role.ADMIN,
            SellerStatus.NONE
        )
    );

    /**
     * Prevents instantiation of this utility class.
     */
    private DemoAccounts() {
    }

    /**
     * Creates missing demo accounts without overwriting
     * existing user information.
     *
     * @param dbPassword MySQL connection password
     * @return initialization status for each demo account
     * @throws DataAccessException if a database error occurs
     */
    public static List<String> ensureDemoAccounts(
        String dbPassword
    ) {

        DbSupport db = new DbSupport(dbPassword);

        UserRepository users = new UserRepository();

        List<String> report = new ArrayList<>();

        for (Demo demo : DEMOS) {

            try {

                report.add(db.inTransaction(connection -> {

                    Optional<UserRepository.StoredUser> existing =
                        users.findByUsername(
                            connection,
                            demo.username()
                        );

                    if (existing.isEmpty()) {

                        String passwordHash = PasswordUtil.hash(
                            demo.password().toCharArray()
                        );

                        users.insert(
                            connection,
                            demo.username(),
                            passwordHash,
                            demo.name(),
                            demo.surname(),
                            demo.email(),
                            demo.role(),
                            demo.sellerStatus()
                        );

                        return "Demo account '"
                            + demo.username()
                            + "' created.";
                    }

                    UserRepository.StoredUser stored =
                        existing.get();

                    if (stored.passwordHash() == null
                        || stored.passwordHash().isBlank()) {

                        users.updatePasswordHash(
                            connection,
                            stored.profile().id(),
                            PasswordUtil.hash(
                                demo.password().toCharArray()
                            )
                        );

                        return "Demo account '"
                            + demo.username()
                            + "' existed without a password; "
                            + "password set.";
                    }

                    if (stored.profile().role() != demo.role()) {

                        return "Demo account '"
                            + demo.username()
                            + "' exists with role "
                            + stored.profile().role()
                            + " (expected "
                            + demo.role()
                            + "); left unchanged.";
                    }

                    return "Demo account '"
                        + demo.username()
                        + "' already exists.";
                }));

            } catch (SQLException exception) {

                if (DbSupport.isConstraintViolation(exception)) {

                    report.add(
                        "Demo account '"
                        + demo.username()
                        + "' was not created: "
                        + "its e-mail is used by another account."
                    );

                } else {

                    throw new DataAccessException(
                        "Demo accounts could not be initialized.",
                        exception
                    );
                }
            }
        }

        return report;
    }
}
