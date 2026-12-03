USE cmpe343;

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