# HasExpress -CMPE 343 Java and MySQL e-commerce project
## 1.Project Overview
HasExpress is an e-commerce console based application developed in Java,designed for the CMPE343 course at Kadir Has University.

The software simulates an online shopping website where there are three main users respectively customer,seller and administrator.The users have different operations that they are allowed to perform according to its permissions.Customers are able to search for products operate on the shopping cart,order products,and check their purchasing history.The sellers can manage handle their own products and observe sales performance.Administrators can control user applications, review seller  applications,and tracking of system activity.

## 2. Technology used
| Technology | Purpose |
|---|---|
| Java 17(minimum required) | Application development |
| MySQL 8.0 | Database management |
| JDBC | Database connectivity |
| MySQL Connector/J 9.5.0 | MySQL JDBC driver |
| Maven | Dependency and Build Management |
| IntelliJ IDEA | Development Environment |
| Git and GitHub | Version control and collaboration |

## 3. System Features
### 3.1 Customer Module
All main shopping functionalities included in the Customer Module.
* Registration and Login:  User creates an account and log in to the application.
* Product Browsing: User can view all available products and their details.
* Product Searching: User can search to products by their names.
* Product Sorting: User can sort products by using supported sorting choices.
* Price Summary: Shows calculated product totals, VAT, shipping fees, and discounts.
* Checkout: Place orders using Cash on Delivery.
* Purchase History: Can view previous orders and purchased products.
* Product Rating:  Able to rate products that user purchased.
* Coupons and Lucky Wheel: User earns a lucky wheel spin after completing an order and receive a discount coupon by wheel.
* Profile Settings: Can view and update account information.
* Seller Application: Customers can apply to become a seller.
### 3.2 Seller Module
Approved sellers manage their products and monitor sales included in Seller Module.
* Product Management: Add new products and manage current product listings.
* Product Updates: Update product information and prices.
* Stock Management: Manage stock quantities for products.
* Product Deactivation: Deactivate products which are no longer available.
* Sales History: View the sales history along with the order info.
* Seller Statistics: View seller-specific sales and performance statistics.
### 3.3 Administrator Module
Providing system management and monitoring capabilities all included in Administrator Module.
* User Management: View, search, and filter registered users.
* Seller Application Management: Review pending seller applications.
* Application Decisions: Approve or reject seller applications.
* Administrative Action Logging: Record administrative operations.
* Action History: View recorded administrative actions.
* Undo Operations: Take back supported administrative actions.
* System Reports: View system-wide statistics and reports.
* Product Overview: View all registered products through the administrative interface.

## 4.Project Structure
Source code is split into categories due to their duties.
| Package | Description |
|---|---|
| `account` | Authentication, signup, user profiles and account management. |
| `admin` | Management operations, control of users and action log. |
| `cart` | Shopping cart features and database functions. |
| `checkout` | Checkout, order handling, price calculations and coupons |
| `config` | Database connection |
| `history` | Customer purchase history and seller sales history |
| `menu` | Role based menu |
| `product` | Searching for products, product management and ratings |
| `report` | System reports and statistics |
| `ui` | Console interface |

## 5. Database Design
The application uses MySQL with the database name cmpe343.

Schema File: db/schema.sql

Main database tables:
| Table | Description |
|---|---|
| `users` | User accounts |
| `seller_profiles` | Seller information |
| `profile_changes` | Profile change records |
| `admin_actions` | Administrative actions |
| `products` | Product information |
| `cart_items` | Shopping cart items |
| `orders` | Customer orders |
| `order_items` | Order details |
| `ratings` | Product ratings |
| `coupons` | Discount coupons |
## 6.Requirments
JDK 17 or later

MySQL Server 8.0 or later

Apache Maven

PowerShell (for startup script)

## 7. Installation and Setup
Open PowerShell in the project directory.

Run the database setup command:

```powershell
.\start.ps1 -Setup
```

Enter the MySQL root password.

## 8. Running the Application

Make sure MySQL Server is running on `localhost:3306` and the database has been set up as described in Section 7.

### Option A - Using PowerShell

Open PowerShell in the extracted project folder containing `start.ps1` and run:

```powershell
.\start.ps1
```

Use `.\start.ps1 -Setup` for the first-time setup described in Section 7. The setup command also launches the application after the database is initialized and the build completes.

If PowerShell blocks `start.ps1` because it is unsigned and you obtained the ZIP from the trusted project repository, run:

```powershell
Unblock-File -LiteralPath .\start.ps1
```

Then retry the launch command.

### Option B - Using IntelliJ IDEA

1. Open the project in IntelliJ IDEA and load the Maven dependencies.
2. Run `Main.java`.
3. Enter the MySQL application password when prompted.

### Option C - Using Maven

Open a terminal in the project folder containing `pom.xml` and build the project:

```powershell
mvn clean package
```

After the build succeeds, run the generated JAR:

```powershell
java -jar target/cmpe343-ecommerce-1.0.0.jar
```

When the application displays `MySQL myuser password:`, enter `1234` for a fresh demo setup. If `myuser` already exists on your MySQL server, use its current password.

## 9.Demo Accounts
The application has included three demo accounts:
| Role | Username | Password |
|---|---|---|
| Customer | `cust` | `cust` |
| Seller | `sell` | `sell` |
| Administrator | `admin` | `admin` |

## 10.Testing
The application can be test by following these scenarios:

Customer: Shopping, checkout, ratings, coupons and purchase history.

Seller: Product management, stock updates, sales history, and statistics.

Administrator: User management, seller applications, action history, undo operations, and system reports.

## 11. Team Members
Group Number: 30. Group
| Team Member | Student ID |
|---|---|
| Eren Bilgiç | 20241701081 |
| Sarp Muhluoğlu | 20241701050 |
| Arda Bakırcı | 20231701021 |
| Behanur Mahmutçeboğlu | 20231704015 |
## 12. Course Information
Course: CMPE343

University: Kadir Has University

Project: HasExpress   E-Commerce Management System


