USE cmpe343;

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