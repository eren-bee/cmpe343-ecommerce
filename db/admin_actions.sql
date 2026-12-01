USE cmpe343_ecommerce;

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
    FOREIGN KEY (target_user_id) REFERENCES users(id)
    );