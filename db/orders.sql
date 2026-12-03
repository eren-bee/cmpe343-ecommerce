USE cmpe343;

CREATE TABLE orders (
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
                            )
) ENGINE = InnoDB;

CREATE TABLE order_items (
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

                             CONSTRAINT fk_order_items_product
                                 FOREIGN KEY (product_id) REFERENCES products(id),

                             CONSTRAINT fk_order_items_seller
                                 FOREIGN KEY (seller_id) REFERENCES users(id),

                             CONSTRAINT chk_order_items_amounts CHECK (
                                 quantity > 0
                                     AND unit_price >= 0
                                     AND vat_percent >= 0
                                     AND line_total >= 0
                                 )
) ENGINE = InnoDB;