-- MySQL 8.4. Run once on a fresh local installation.
-- Stop on the first error. This script does not migrate an existing database.
CREATE DATABASE expense_tracker CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci;
USE expense_tracker;

CREATE TABLE users (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    name VARCHAR(100) NOT NULL,
    email VARCHAR(255) NOT NULL UNIQUE,
    password VARCHAR(255) NOT NULL
) ENGINE=InnoDB;

CREATE TABLE categories (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    name VARCHAR(100) NOT NULL UNIQUE
) ENGINE=InnoDB;

CREATE TABLE wallets (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    user_id BIGINT NOT NULL,
    name VARCHAR(100) NOT NULL,
    opening_balance DECIMAL(12,2) NOT NULL DEFAULT 0.00,
    status VARCHAR(10) NOT NULL DEFAULT 'ACTIVE',
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    closed_at TIMESTAMP NULL DEFAULT NULL,
    UNIQUE KEY uq_wallet_owner (id, user_id),
    KEY idx_wallet_user_status (user_id, status),
    CONSTRAINT fk_wallet_user FOREIGN KEY (user_id) REFERENCES users(id),
    CONSTRAINT chk_wallet_balance CHECK (opening_balance >= 0),
    CONSTRAINT chk_wallet_status CHECK (status IN ('ACTIVE', 'CLOSED'))
) ENGINE=InnoDB;

CREATE TABLE wallet_transactions (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    wallet_id BIGINT NOT NULL,
    amount DECIMAL(12,2) NOT NULL,
    description VARCHAR(255),
    transaction_date DATE NOT NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    KEY idx_wallet_transaction_date (wallet_id, transaction_date),
    CONSTRAINT fk_transaction_wallet FOREIGN KEY (wallet_id) REFERENCES wallets(id),
    CONSTRAINT chk_transaction_amount CHECK (amount > 0)
) ENGINE=InnoDB;

CREATE TABLE expenses (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    user_id BIGINT NOT NULL,
    category_id BIGINT NOT NULL,
    amount DECIMAL(10,2) NOT NULL,
    description VARCHAR(255),
    expense_date DATE NOT NULL,
    wallet_id BIGINT DEFAULT NULL,
    KEY idx_expense_wallet_user (wallet_id, user_id),
    FOREIGN KEY (user_id) REFERENCES users(id),
    FOREIGN KEY (category_id) REFERENCES categories(id),
    CONSTRAINT fk_expense_wallet_owner FOREIGN KEY (wallet_id, user_id)
        REFERENCES wallets(id, user_id)
) ENGINE=InnoDB;

-- Starter categories only. Register your own account through the app.
INSERT INTO categories (name) VALUES
    ('Food'), ('Petrol'), ('Shopping'), ('Travel'), ('Office'), ('House');
