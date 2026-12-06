-- CMPE343 e-commerce schema and demo data. Use a fresh database for the full schema.
-- Re-running the script does not migrate existing table definitions.
SET NAMES utf8mb4;

-- db/users.sql
-- Create the project database
CREATE DATABASE IF NOT EXISTS cmpe343
    DEFAULT CHARACTER SET utf8mb4
    DEFAULT COLLATE utf8mb4_unicode_ci;

-- Select the project database
USE cmpe343;
-- Create the users table
CREATE TABLE IF NOT EXISTS users (

                                     id INT NOT NULL AUTO_INCREMENT,

                                     username VARCHAR(30) NOT NULL,

                                     password_hash VARCHAR(255) NOT NULL,

                                     name VARCHAR(50) NOT NULL,

                                     surname VARCHAR(50) NOT NULL,

                                     full_name VARCHAR(101) NOT NULL,

                                     email VARCHAR(100) NULL,

                                     role ENUM(
                                         'CUSTOMER',
                                         'SELLER',
                                         'ADMIN'
                                         ) NOT NULL DEFAULT 'CUSTOMER',

                                     seller_status ENUM(
                                         'NONE',
                                         'PENDING',
                                         'APPROVED',
                                         'REJECTED'
                                         ) NOT NULL DEFAULT 'NONE',

                                     created_at TIMESTAMP NOT NULL
                                                    DEFAULT CURRENT_TIMESTAMP,

                                     CONSTRAINT pk_users PRIMARY KEY (id),

                                     CONSTRAINT uq_users_username UNIQUE (username),

                                     CONSTRAINT uq_users_email UNIQUE (email)

) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4

  COLLATE = utf8mb4_unicode_ci;
-- Stores seller-specific registration details separately from buyer accounts.
CREATE TABLE IF NOT EXISTS seller_profiles (
    user_id INT NOT NULL PRIMARY KEY,
    store_name VARCHAR(100) NOT NULL,
    CONSTRAINT fk_seller_profiles_user
        FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- Create the profile change history table
CREATE TABLE IF NOT EXISTS profile_changes (

                                               id INT NOT NULL AUTO_INCREMENT,

                                               user_id INT NOT NULL,

                                               field_name ENUM(
                                                   'USERNAME',
                                                   'NAME',
                                                   'SURNAME',
                                                   'EMAIL',
                                                   'PASSWORD'
                                                   ) NOT NULL,

                                               old_value VARCHAR(255) NULL,

                                               new_value VARCHAR(255) NOT NULL,

                                               changed_at TIMESTAMP NOT NULL
                                                                        DEFAULT CURRENT_TIMESTAMP,

                                               undone_at TIMESTAMP NULL DEFAULT NULL,

                                               CONSTRAINT pk_profile_changes
                                                   PRIMARY KEY (id),

                                               CONSTRAINT fk_profile_changes_user
                                                   FOREIGN KEY (user_id)
                                                       REFERENCES users(id)
                                                       ON DELETE CASCADE,

                                               INDEX idx_profile_changes_user_open
                                                   (user_id, undone_at, id)

) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_unicode_ci;
-- Create the demo customer account
INSERT INTO users (
    username, password_hash, name, surname,
    full_name, email, role, seller_status
)
SELECT
    'cust',
    'pbkdf2_sha256$600000$urkgd/lDtgMrbpxBQ6ZQrw==$Dyi/BfkTHvnQizetkTVyomrviMYPouYYX105l+tPAHM=',
    'Ayşe',
    'Yılmaz',
    'Ayşe Yılmaz',
    'cust@example.com',
    'CUSTOMER',
    'NONE'
FROM DUAL
WHERE NOT EXISTS (
    SELECT 1 FROM users WHERE username = 'cust'
);


-- Create the demo seller account
INSERT INTO users (
    username, password_hash, name, surname,
    full_name, email, role, seller_status
)
SELECT
    'sell',
    'pbkdf2_sha256$600000$+RezBAHDNIul/btZ7TEwYw==$SZCY88SMEoxdz4nNaX2MYPWCVQV4gJRGQLbi2NfNdzA=',
    'Mehmet',
    'Öztürk',
    'Mehmet Öztürk',
    'sell@example.com',
    'SELLER',
    'APPROVED'
FROM DUAL
WHERE NOT EXISTS (
    SELECT 1 FROM users WHERE username = 'sell'
);

-- Create the demo seller's store profile if it is missing.
INSERT INTO seller_profiles (user_id, store_name)
SELECT u.id, 'Mehmet Store'
FROM users AS u
WHERE u.username = 'sell'
  AND NOT EXISTS (
      SELECT 1
      FROM seller_profiles AS sp
      WHERE sp.user_id = u.id
  );


-- Create the demo admin account
INSERT INTO users (
    username, password_hash, name, surname,
    full_name, email, role, seller_status
)
SELECT
    'admin',
    'pbkdf2_sha256$600000$tQQv5m51zv/SMShoOOX1RQ==$OcUfNZZZhspJeCQNmqeHAOoKrewglG6LKeJ2Q2qyWB0=',
    'Çağla',
    'Güneş',
    'Çağla Güneş',
    'admin@example.com',
    'ADMIN',
    'NONE'
FROM DUAL
WHERE NOT EXISTS (
    SELECT 1 FROM users WHERE username = 'admin'
);
-- Display the existing users
SELECT
    id,
    username,
    full_name,
    role,
    seller_status,
    created_at
FROM users
ORDER BY id;

-- db/admin_actions.sql
CREATE TABLE IF NOT EXISTS admin_actions (
                                             id INT AUTO_INCREMENT PRIMARY KEY,
                                             admin_id INT NOT NULL,
                                             target_user_id INT NOT NULL,
                                             action_type ENUM('APPROVE_SELLER', 'REJECT_SELLER') NOT NULL,
                                             previous_role ENUM('CUSTOMER', 'SELLER', 'ADMIN') NOT NULL,
                                             previous_status ENUM('NONE', 'PENDING', 'APPROVED', 'REJECTED') NOT NULL,
                                             is_undone BOOLEAN NOT NULL DEFAULT FALSE,
                                             created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
                                             FOREIGN KEY (admin_id) REFERENCES users(id),
                                             FOREIGN KEY (target_user_id) REFERENCES users(id),
                                             INDEX idx_admin_actions_admin_undo (admin_id, is_undone, id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

-- db/products.sql
-- Stores the products listed by sellers.
CREATE TABLE IF NOT EXISTS products (
                                        id INT AUTO_INCREMENT PRIMARY KEY,
                                        seller_id INT NOT NULL,
                                        name VARCHAR(150) NOT NULL,

                                        category ENUM(
                                            'HOME_AND_FURNITURE',
                                            'STATIONERY_AND_OFFICE',
                                            'ELECTRONICS'
                                            ) NOT NULL,

    -- The checkout adds VAT to this price.
                                        unit_price DECIMAL(12,2) NOT NULL,
                                        vat_percent DECIMAL(5,2) NOT NULL DEFAULT 20.00,
                                        stock_quantity INT NOT NULL DEFAULT 0,
                                        product_condition ENUM('NEW', 'SECOND_HAND') NOT NULL DEFAULT 'NEW',

    -- Inactive products stay in the database but are hidden from the catalog.
                                        is_active BOOLEAN NOT NULL DEFAULT TRUE,

                                        created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
                                        updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
                                            ON UPDATE CURRENT_TIMESTAMP,

    -- A product must belong to an existing user.
                                        CONSTRAINT fk_products_seller
                                            FOREIGN KEY (seller_id) REFERENCES users(id),

    -- These rules prevent invalid prices, VAT rates, and stock values.
                                        CONSTRAINT chk_products_price
                                            CHECK (unit_price >= 0),
                                        CONSTRAINT chk_products_vat
                                            CHECK (vat_percent >= 0 AND vat_percent <= 100),
                                        CONSTRAINT chk_products_stock
                                            CHECK (stock_quantity >= 0),

    -- Referenced by the order item product and seller foreign key.
                                        CONSTRAINT uq_products_id_seller UNIQUE (id, seller_id),

    -- These indexes help with common catalog lookups.
                                        INDEX idx_products_seller (seller_id),
                                        INDEX idx_products_category_active (category, is_active),
                                        INDEX idx_products_name (name)
) ENGINE=InnoDB
  DEFAULT CHARSET=utf8mb4
  COLLATE=utf8mb4_unicode_ci;

-- Stores the desired quantity of each product in a user's cart.
CREATE TABLE IF NOT EXISTS cart_items (
    user_id INT NOT NULL,
    product_id INT NOT NULL,
    quantity INT NOT NULL,
    PRIMARY KEY (user_id, product_id),
    CONSTRAINT fk_cart_items_user FOREIGN KEY (user_id) REFERENCES users(id),
    CONSTRAINT fk_cart_items_product FOREIGN KEY (product_id) REFERENCES products(id),
    CONSTRAINT chk_cart_items_quantity CHECK (quantity > 0)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

-- db/orders.sql
CREATE TABLE IF NOT EXISTS orders (
                                      id INT AUTO_INCREMENT PRIMARY KEY,
                                      customer_id INT NOT NULL,
                                      items_total DECIMAL(14, 2) NOT NULL,
                                      shipping_fee DECIMAL(14, 2) NOT NULL,
                                      discount DECIMAL(14, 2) NOT NULL,
                                      total DECIMAL(14, 2) NOT NULL,
                                      payment_method ENUM('COD') NOT NULL DEFAULT 'COD',
                                      status ENUM('DELIVERED') NOT NULL DEFAULT 'DELIVERED',
                                      created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,

                                      CONSTRAINT fk_orders_customer
                                          FOREIGN KEY (customer_id) REFERENCES users(id),

                                      CONSTRAINT chk_orders_amounts CHECK (
                                          items_total >= 0
                                              AND shipping_fee >= 0
                                              AND discount BETWEEN 0 AND items_total
                                              AND total = items_total + shipping_fee - discount
                                          ),
                                      INDEX idx_orders_customer_created (customer_id, created_at)
) ENGINE = InnoDB DEFAULT CHARSET=utf8mb4;


CREATE TABLE IF NOT EXISTS order_items (
                                           id INT AUTO_INCREMENT PRIMARY KEY,
                                           order_id INT NOT NULL,
                                           product_id INT NOT NULL,
                                           seller_id INT NOT NULL,
                                           product_name VARCHAR(255) NOT NULL,
                                           quantity INT NOT NULL,
                                           unit_price DECIMAL(14, 2) NOT NULL,
                                           vat_percent DECIMAL(5, 2) NOT NULL,
                                           line_total DECIMAL(14, 2) NOT NULL,

                                           CONSTRAINT fk_order_items_order
                                               FOREIGN KEY (order_id) REFERENCES orders(id),

                                           CONSTRAINT fk_order_items_product_seller
                                               FOREIGN KEY (product_id, seller_id)
                                                   REFERENCES products(id, seller_id),

                                           CONSTRAINT chk_order_items_amounts CHECK (
                                               quantity > 0
                                                   AND unit_price >= 0
                                                   AND vat_percent BETWEEN 0 AND 100
                                                   AND line_total >= 0
                                               ),
                                           INDEX idx_order_items_seller_order (seller_id, order_id)
) ENGINE = InnoDB DEFAULT CHARSET=utf8mb4;

-- db/ratings.sql
-- Stores one rating from a customer for a product.
CREATE TABLE IF NOT EXISTS ratings (
                                       user_id INT NOT NULL,
                                       product_id INT NOT NULL,
                                       score TINYINT NOT NULL,
                                       created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,

    -- A customer can rate each product only once.
                                       PRIMARY KEY (user_id, product_id),

                                       CONSTRAINT fk_ratings_user
                                           FOREIGN KEY (user_id) REFERENCES users(id),
                                       CONSTRAINT fk_ratings_product
                                           FOREIGN KEY (product_id) REFERENCES products(id),

    -- The project uses a 1-to-5 rating scale.
                                       CONSTRAINT chk_ratings_score
                                           CHECK (score BETWEEN 1 AND 5),

                                       INDEX idx_ratings_product (product_id)
) ENGINE=InnoDB
  DEFAULT CHARSET=utf8mb4
  COLLATE=utf8mb4_unicode_ci;

-- db/coupons.sql
CREATE TABLE IF NOT EXISTS coupons (
                                       id INT AUTO_INCREMENT PRIMARY KEY,
                                       customer_id INT NOT NULL,
                                       earned_order_id INT NOT NULL UNIQUE,
                                       used_order_id INT UNIQUE,
                                       discount_type ENUM('FIXED', 'PERCENTAGE') NOT NULL,
                                       discount_value DECIMAL(12,2) NOT NULL,
                                       CONSTRAINT fk_coupons_customer
                                           FOREIGN KEY (customer_id) REFERENCES users(id),
                                       CONSTRAINT fk_coupons_earned_order
                                           FOREIGN KEY (earned_order_id) REFERENCES orders(id),
                                       CONSTRAINT fk_coupons_used_order
                                           FOREIGN KEY (used_order_id) REFERENCES orders(id),
                                       CONSTRAINT chk_coupons_value CHECK (
                                           discount_value > 0
                                               AND (discount_type = 'FIXED' OR discount_value <= 100)
                                           ),
                                       INDEX idx_coupons_available (customer_id, used_order_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

-- db/product_seed_data.sql
-- Insert missing demo products without resetting edited prices or stock.
INSERT INTO products (
    seller_id,
    name,
    category,
    unit_price,
    vat_percent,
    stock_quantity,
    product_condition,
    is_active
)
SELECT
    seller.id,
    seed.name,
    seed.category,
    seed.unit_price,
    20.00,
    seed.stock_quantity,
    CASE WHEN seed.name IN ('Beş Raflı Kitaplık', 'Masa Hesap Makinesi', '24 İnç Monitör')
         THEN 'SECOND_HAND' ELSE 'NEW' END,
    TRUE
FROM users AS seller
         CROSS JOIN (
    SELECT 'Ahşap Çalışma Masası' AS name, 'HOME_AND_FURNITURE' AS category, 3200.00 AS unit_price, 8 AS stock_quantity
    UNION ALL SELECT 'Ergonomik Ofis Sandalyesi', 'HOME_AND_FURNITURE', 2800.00, 10
    UNION ALL SELECT 'Beş Raflı Kitaplık', 'HOME_AND_FURNITURE', 1900.00, 7
    UNION ALL SELECT 'Komodin', 'HOME_AND_FURNITURE', 900.00, 12
    UNION ALL SELECT 'Üçlü Koltuk', 'HOME_AND_FURNITURE', 12900.00, 3
    UNION ALL SELECT 'Yemek Masası', 'HOME_AND_FURNITURE', 6500.00, 4
    UNION ALL SELECT 'Orta Sehpa', 'HOME_AND_FURNITURE', 1700.00, 9
    UNION ALL SELECT 'Üç Kapılı Gardırop', 'HOME_AND_FURNITURE', 8900.00, 2
    UNION ALL SELECT 'TV Ünitesi', 'HOME_AND_FURNITURE', 4200.00, 5
    UNION ALL SELECT 'Lambader', 'HOME_AND_FURNITURE', 1200.00, 11
    UNION ALL SELECT 'Duvar Rafı', 'HOME_AND_FURNITURE', 650.00, 15
    UNION ALL SELECT 'Yatak Başlığı', 'HOME_AND_FURNITURE', 2500.00, 6
    UNION ALL SELECT 'Çekmeceli Şifonyer', 'HOME_AND_FURNITURE', 3700.00, 4
    UNION ALL SELECT 'Salon Halısı', 'HOME_AND_FURNITURE', 2400.00, 8
    UNION ALL SELECT 'Masa Lambası', 'HOME_AND_FURNITURE', 750.00, 13

    UNION ALL SELECT 'Çizgili Defter', 'STATIONERY_AND_OFFICE', 90.00, 30
    UNION ALL SELECT 'Tükenmez Kalem Seti', 'STATIONERY_AND_OFFICE', 160.00, 24
    UNION ALL SELECT 'Kurşun Kalem Seti', 'STATIONERY_AND_OFFICE', 110.00, 20
    UNION ALL SELECT 'Renkli Kalem Seti', 'STATIONERY_AND_OFFICE', 220.00, 16
    UNION ALL SELECT 'Zımba Makinesi', 'STATIONERY_AND_OFFICE', 180.00, 12
    UNION ALL SELECT 'Yapışkan Not Kağıdı', 'STATIONERY_AND_OFFICE', 75.00, 28
    UNION ALL SELECT 'A4 Fotokopi Kağıdı', 'STATIONERY_AND_OFFICE', 240.00, 18
    UNION ALL SELECT 'Tahta Kalemi Seti', 'STATIONERY_AND_OFFICE', 150.00, 15
    UNION ALL SELECT 'Spiralli Not Defteri', 'STATIONERY_AND_OFFICE', 130.00, 22
    UNION ALL SELECT 'Masaüstü Düzenleyici', 'STATIONERY_AND_OFFICE', 320.00, 9
    UNION ALL SELECT 'Makas', 'STATIONERY_AND_OFFICE', 95.00, 14
    UNION ALL SELECT 'Otuz Santimetre Cetvel', 'STATIONERY_AND_OFFICE', 50.00, 25
    UNION ALL SELECT 'Fosforlu Kalem Seti', 'STATIONERY_AND_OFFICE', 140.00, 19
    UNION ALL SELECT 'Dosya Klasörü', 'STATIONERY_AND_OFFICE', 85.00, 17
    UNION ALL SELECT 'Masa Hesap Makinesi', 'STATIONERY_AND_OFFICE', 390.00, 6

    UNION ALL SELECT 'Kablosuz Mouse', 'ELECTRONICS', 450.00, 12
    UNION ALL SELECT 'Mekanik Klavye', 'ELECTRONICS', 1850.00, 5
    UNION ALL SELECT 'Kablosuz Kulaklık', 'ELECTRONICS', 1250.00, 8
    UNION ALL SELECT 'USB-C Şarj Kablosu', 'ELECTRONICS', 220.00, 20
    UNION ALL SELECT '24 İnç Monitör', 'ELECTRONICS', 5500.00, 4
    UNION ALL SELECT 'Taşınabilir SSD', 'ELECTRONICS', 3200.00, 6
    UNION ALL SELECT 'HD Web Kamerası', 'ELECTRONICS', 1600.00, 7
    UNION ALL SELECT 'Bluetooth Hoparlör', 'ELECTRONICS', 1100.00, 9
    UNION ALL SELECT 'USB-C Hub', 'ELECTRONICS', 780.00, 10
    UNION ALL SELECT 'Powerbank 20000 mAh', 'ELECTRONICS', 950.00, 11
    UNION ALL SELECT 'Hızlı Şarj Adaptörü', 'ELECTRONICS', 650.00, 14
    UNION ALL SELECT 'Wi-Fi Router', 'ELECTRONICS', 2100.00, 3
    UNION ALL SELECT 'Akıllı Saat', 'ELECTRONICS', 2700.00, 5
    UNION ALL SELECT 'Dizüstü Bilgisayar', 'ELECTRONICS', 29500.00, 2
    UNION ALL SELECT 'Masaüstü Mikrofon', 'ELECTRONICS', 1700.00, 6
) AS seed
WHERE seller.username = 'sell'
  AND seller.role = 'SELLER'
  AND NOT EXISTS (
    SELECT 1
    FROM products AS existing_product
    WHERE existing_product.seller_id = seller.id
      AND existing_product.name = seed.name
      AND existing_product.category = seed.category
);
-- Extend profile history on earlier installations before starting the new code.
ALTER TABLE profile_changes
    MODIFY field_name ENUM('USERNAME', 'NAME', 'SURNAME', 'EMAIL', 'PASSWORD') NOT NULL,
    MODIFY old_value VARCHAR(255) NULL,
    MODIFY new_value VARCHAR(255) NOT NULL;

-- Run this script as a local MySQL administrator.
CREATE USER IF NOT EXISTS 'myuser'@'localhost' IDENTIFIED BY '1234';

GRANT SELECT, INSERT, UPDATE ON cmpe343.* TO 'myuser'@'localhost';
GRANT DELETE ON cmpe343.cart_items TO 'myuser'@'localhost';

