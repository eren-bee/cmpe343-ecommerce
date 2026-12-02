USE cmpe343;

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

    -- These indexes help with common catalog lookups.
    INDEX idx_products_seller (seller_id),
    INDEX idx_products_category_active (category, is_active),
    INDEX idx_products_name (name)
) ENGINE=InnoDB
  DEFAULT CHARSET=utf8mb4
  COLLATE=utf8mb4_unicode_ci;