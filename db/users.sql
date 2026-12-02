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
  -- Create the profile change history table
CREATE TABLE IF NOT EXISTS profile_changes (

    id INT NOT NULL AUTO_INCREMENT,

    user_id INT NOT NULL,

    field_name ENUM(
        'USERNAME',
        'NAME',
        'SURNAME',
        'EMAIL'
    ) NOT NULL,

    old_value VARCHAR(100) NULL,

    new_value VARCHAR(100) NOT NULL,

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