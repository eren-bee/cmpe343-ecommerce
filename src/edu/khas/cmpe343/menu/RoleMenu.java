package edu.khas.cmpe343.menu;

import edu.khas.cmpe343.account.AccountService;
import edu.khas.cmpe343.account.AuthService;
import edu.khas.cmpe343.account.DataAccessException;
import edu.khas.cmpe343.account.Role;
import edu.khas.cmpe343.account.SellerStatus;
import edu.khas.cmpe343.account.SessionUser;
import edu.khas.cmpe343.account.UserProfile;

import edu.khas.cmpe343.admin.AdminMenu;
import edu.khas.cmpe343.cart.CartMenu;
import edu.khas.cmpe343.cart.CartRepository;
import edu.khas.cmpe343.checkout.CheckoutMenu;
import edu.khas.cmpe343.checkout.CheckoutService;
import edu.khas.cmpe343.history.HistoryMenu;
import edu.khas.cmpe343.product.ProductMenu;
import edu.khas.cmpe343.product.SellerProductMenu;
import edu.khas.cmpe343.report.ReportMenu;
import edu.khas.cmpe343.ui.ConsoleTheme;
import edu.khas.cmpe343.report.SellerStatisticsMenu;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * Displays available operations according to the user's role.
 */
public class RoleMenu {

    /**
     * Represents a menu option and its associated action.
     */
    private record MenuItem(
            String label,
            Runnable action
    ) {
    }

    private final AuthService authService;

    private final AccountService accountService;

    private final AccountPrompt prompt;

    private final String dbPassword;

    private final CheckoutService checkoutService;

    private final CheckoutMenu checkoutMenu;

    private final HistoryMenu historyMenu;

    private SessionUser session;

    /**
     * Creates the role-based menu.
     *
     * @param session authenticated user session
     * @param authService authentication service
     * @param accountService account management service
     * @param prompt shared terminal helper
     * @param dbPassword database password
     */
    public RoleMenu(
            SessionUser session,
            AuthService authService,
            AccountService accountService,
            AccountPrompt prompt,
            String dbPassword
    ) {

        this.session = session;

        this.authService = authService;

        this.accountService = accountService;

        this.prompt = prompt;

        this.dbPassword = dbPassword;

        this.checkoutService = new CheckoutService(
                dbPassword,
                BigDecimal.valueOf(20),
                BigDecimal.valueOf(150)
        );
        this.checkoutMenu = new CheckoutMenu(checkoutService, prompt.scanner());

        this.historyMenu = new HistoryMenu(dbPassword);
    }

    /**
     * Displays the role menu until the user logs out.
     */
    public void show() {
        while (true) {
            ConsoleTheme.clearScreen();

            if (!refresh()) {

                return;
            }

            List<MenuItem> items = buildItems();

            prompt.header(
                    session.role() + " MENU",
                    session
            );

            for (int i = 0; i < items.size(); i++) {

                prompt.option(
                        i + 1,
                        items.get(i).label()
                );
            }

            prompt.option(0, "Logout");

            int choice = prompt.readChoice(
                    "Your choice: ",
                    0,
                    items.size()
            );

            if (choice == 0) {

                prompt.success(
                        "You have logged out. Goodbye, "
                                + session.fullName() + "!"
                );

                session = null;

                return;
            }

            try {

                ConsoleTheme.clearScreen();
                items.get(choice - 1).action().run();

            } catch (DataAccessException exception) {
                prompt.error(exception.getMessage());
                prompt.waitForBack();
            }
        }
    }

    /**
     * Refreshes user information and role from the database.
     *
     * @return true if the session is still valid
     */
    private boolean refresh() {

        try {

            Optional<SessionUser> fresh =
                    authService.refreshSession(session);

            if (fresh.isEmpty()) {

                prompt.error(
                        "Account not found. You have been logged out."
                );

                session = null;

                return false;
            }

            if (fresh.get().role() != session.role()) {

                prompt.info(
                        "Your role has changed to "
                                + fresh.get().role()
                );
            }

            session = fresh.get();

            return true;

        } catch (DataAccessException exception) {

            prompt.error(exception.getMessage());

            session = null;

            return false;
        }
    }

    /**
     * Builds the menu options available to the current role.
     *
     * @return list of permitted menu items
     */
    private List<MenuItem> buildItems() {

        List<MenuItem> items = new ArrayList<>();

        // Customer operations are available to every role.

        items.add(new MenuItem(
                "Browse / Search / Sort Products",
                () -> new ProductMenu(
                        session.id(),
                        dbPassword,
                        prompt.scanner()
                ).show(checkoutMenu)
        ));

        items.add(new MenuItem(
                "My Shopping Cart",
                this::showCart
        ));

        items.add(new MenuItem(
                "Checkout (Cash on Delivery)",
                this::openCheckout
        ));

        items.add(new MenuItem(
                "My Coupons & Wheel",
                () -> checkoutMenu.showCoupons(session.id())
        ));

        items.add(new MenuItem(
                "Rate a Purchased Product",
                () -> {
                    prompt.header("RATE A PURCHASED PRODUCT", session);
                    new ProductMenu(session.id(), dbPassword, prompt.scanner()).rateProduct();
                }
        ));

        items.add(new MenuItem(
                "My Purchase History",
                () -> showPage(() -> historyMenu.showPurchaseHistory(session.id()))
        ));

        switch (session.role()) {

            case CUSTOMER -> {

                items.add(new MenuItem(
                        "Seller Application",
                        () -> showPage(this::sellerApplication)
                ));
            }

            case SELLER -> {

                items.add(new MenuItem(
                        "My Products (Add / Update / Delete)",
                        () -> new SellerProductMenu(
                                session.id(),
                                dbPassword,
                                prompt.scanner()
                        ).show()
                ));

                items.add(new MenuItem(
                        "My Sales History",
                        () -> showPage(this::openSalesHistory)
                ));

                items.add(new MenuItem(
                        "My Seller Statistics",
                        () -> showPage(this::openSellerStatistics)
                ));
            }

            case ADMIN -> {

                items.add(new MenuItem(
                        "Admin Panel",
                        this::openAdminPanel
                ));

                items.add(new MenuItem(
                        "System Reports",
                        () -> showPage(this::openReports)
                ));

                items.add(new MenuItem(
                        "View All Products",
                        () -> showPage("PRODUCT LIST", this::openAdminProducts)
                ));
            }
        }

        items.add(new MenuItem(
                "Profile Settings",
                this::openProfile
        ));

        return items;
    }

    private void showPage(String title, Runnable content) {
        prompt.header(title, session);
        showPage(content);
    }

    private void showPage(Runnable content) {
        content.run();
        prompt.waitForBack();
    }

    /**
     * Opens the signed-in user's persistent shopping cart.
     */
    private void showCart() {
        new CartMenu(session, new CartRepository(dbPassword), checkoutService, prompt).show();
    }

    /**
     * Opens cash-on-delivery checkout for the signed-in user.
     */
    private void openCheckout() {
        checkoutMenu.showCheckout(session.id());
    }

    /**
     * Opens the profile settings menu.
     */
    private void openProfile() {

        new ProfileMenu(
                accountService,
                prompt
        ).show(session);
    }

    /**
     * Displays and submits a seller application.
     */
    private void sellerApplication() {

        prompt.header("SELLER APPLICATION", session);

        Optional<UserProfile> current =
                accountService.getProfile(session.id());

        if (current.isEmpty()) {

            prompt.error("Account not found.");

            return;
        }

        UserProfile profile = current.get();

        prompt.info(
                "Application status: "
                        + profile.sellerStatus()
        );

        if (profile.role() != Role.CUSTOMER) {

            prompt.error(
                    "Only customers can apply to become a seller."
            );

            return;
        }

        if (profile.sellerStatus() == SellerStatus.PENDING) {

            prompt.info(
                    "Your application is waiting for admin review."
            );

            return;
        }

        if (profile.sellerStatus() == SellerStatus.APPROVED) {

            prompt.info(
                    "Your application is already approved."
            );

            return;
        }

        if (profile.sellerStatus() == SellerStatus.REJECTED) {

            prompt.info(
                    "Your previous application was rejected. "
                            + "You may apply again."
            );
        }

        if (!prompt.confirm(
                "Do you want to apply to become a seller?"
        )) {

            prompt.info("Application cancelled.");

            return;
        }

        boolean submitted =
                accountService.applyForSeller(session.id());

        if (submitted) {

            prompt.success(
                    "Application submitted successfully."
            );

            prompt.info("Status: PENDING");

        } else {

            prompt.error(
                    "Seller application could not be submitted."
            );
        }
    }

    /**
     * Opens the existing admin panel for an authorized admin.
     */
    private void openAdminPanel() {

        Optional<SessionUser> admin = requireFreshAdmin();

        if (admin.isPresent()) {

            new AdminMenu(
                    admin.get().id(),
                    admin.get().fullName(),
                    dbPassword,
                    prompt.scanner()
            ).show();
        }
    }

    /** Opens the read-only product list for an authorized admin. */
    private void openAdminProducts() {
        if (requireFreshAdmin().isPresent()) {
            new ProductMenu(session.id(), dbPassword, prompt.scanner()).showAllProducts();
        }
    }

    /**
     * Opens the existing system reports menu.
     */
    private void openReports() {

        if (requireFreshAdmin().isPresent()) {

            new ReportMenu(dbPassword).show();
        }
    }

    /**
     * Verifies current admin authorization using the database.
     *
     * @return verified admin session or an empty Optional
     */
    private Optional<SessionUser> requireFreshAdmin() {

        Optional<SessionUser> fresh =
                authService.refreshSession(session);

        if (fresh.isEmpty()
                || fresh.get().role() != Role.ADMIN) {

            prompt.error(
                    "Access denied. ADMIN role is required."
            );

            return Optional.empty();
        }

        session = fresh.get();

        return fresh;
    }

    /**
     * Opens the signed-in seller's own sales history.
     */
    private void openSalesHistory() {

        if (requireFreshSeller().isPresent()) {

            historyMenu.showSalesHistory(session.id());
        }
    }

    /**
     * Opens the signed-in seller's own statistics.
     */
    private void openSellerStatistics() {

        if (requireFreshSeller().isPresent()) {

            new SellerStatisticsMenu(dbPassword).show(session.id());
        }
    }

    /**
     * Verifies current seller authorization using the database.
     *
     * @return verified seller session or an empty Optional
     */
    private Optional<SessionUser> requireFreshSeller() {

        Optional<SessionUser> fresh =
                authService.refreshSession(session);

        if (fresh.isEmpty()
                || fresh.get().role() != Role.SELLER) {

            prompt.error(
                    "Access denied. SELLER role is required."
            );

            return Optional.empty();
        }

        session = fresh.get();

        return fresh;
    }
}
