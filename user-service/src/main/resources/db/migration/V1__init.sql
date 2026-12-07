-- user_db: accounts (Spring Security users + authorities), profiles, wallets, reservations, transactions, settlements.
-- Owner: D (design reviewed by K, see docs/database/README.md). Baseline of the simplified architecture
-- (ADR-005, 07.12.2026): from now on, only new V<n>__*.sql files.
-- users + authorities are exactly the Spring Security JDBC tables of course 4, slide 17 (same columns and types),
-- read by JdbcUserDetailsManager; the application's own account data lives in user_profiles (1:1). username is the primary key and the user's identity everywhere: JWT sub, X-User-Name,
-- the other tables here and the *_username columns of auction_db.
-- Conventions: InnoDB, utf8mb4, BIGINT AUTO_INCREMENT ids, DATETIME(6) instants stored in UTC, coins as BIGINT.

CREATE TABLE users (
    username     VARCHAR(50)  NOT NULL, -- validated as ^[a-zA-Z0-9_.-]{3,30}$ and never changed
    password     VARCHAR(500) NOT NULL, -- BCrypt hash, never the plain password
    enabled      TINYINT(1)   NOT NULL DEFAULT 1,
    CONSTRAINT pk_users PRIMARY KEY (username)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci;

-- One row per role of a user (1 user - n authorities). Every user has at least ROLE_USER.
-- VARCHAR(45) as on the slide; usernames are at most 30 characters, so they always fit.
CREATE TABLE authorities (
    username  VARCHAR(45) NOT NULL,
    authority VARCHAR(45) NOT NULL,
    CONSTRAINT uq_authorities_username_authority UNIQUE (username, authority),
    CONSTRAINT fk_authorities_users FOREIGN KEY (username) REFERENCES users (username),
    CONSTRAINT ck_authorities_authority CHECK (authority IN ('ROLE_USER', 'ROLE_ADMIN'))
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci;

-- The account data that Spring Security does not need (1 user - 1 profile).
CREATE TABLE user_profiles (
    username     VARCHAR(50)  NOT NULL,
    email        VARCHAR(254) NOT NULL,
    display_name VARCHAR(60)  NOT NULL,
    created_at   DATETIME(6)  NOT NULL,
    CONSTRAINT pk_user_profiles PRIMARY KEY (username),
    CONSTRAINT uq_user_profiles_email UNIQUE (email),
    CONSTRAINT fk_user_profiles_users FOREIGN KEY (username) REFERENCES users (username)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci;

CREATE TABLE wallets (
    id         BIGINT      NOT NULL AUTO_INCREMENT,
    username   VARCHAR(50) NOT NULL,
    balance    BIGINT      NOT NULL DEFAULT 0,
    reserved   BIGINT      NOT NULL DEFAULT 0,
    version    BIGINT      NOT NULL DEFAULT 0,
    updated_at DATETIME(6) NOT NULL,
    CONSTRAINT pk_wallets PRIMARY KEY (id),
    CONSTRAINT uq_wallets_username UNIQUE (username),
    CONSTRAINT fk_wallets_users FOREIGN KEY (username) REFERENCES users (username),
    -- Wallet invariant: 0 <= reserved <= balance (available = balance - reserved).
    CONSTRAINT ck_wallets_reserved CHECK (reserved >= 0 AND reserved <= balance)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci;

CREATE TABLE wallet_reservations (
    id         BIGINT      NOT NULL AUTO_INCREMENT,
    wallet_id  BIGINT      NOT NULL,
    auction_id BIGINT      NOT NULL, -- logical reference to auction_db.auctions.id (no cross-schema FK)
    amount     BIGINT      NOT NULL,
    created_at DATETIME(6) NOT NULL,
    updated_at DATETIME(6) NOT NULL,
    CONSTRAINT pk_wallet_reservations PRIMARY KEY (id),
    CONSTRAINT uq_wallet_reservations_wallet_auction UNIQUE (wallet_id, auction_id),
    CONSTRAINT fk_wallet_reservations_wallet FOREIGN KEY (wallet_id) REFERENCES wallets (id),
    CONSTRAINT ck_wallet_reservations_amount CHECK (amount > 0),
    INDEX ix_wallet_reservations_auction (auction_id)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci;

CREATE TABLE wallet_transactions (
    id         BIGINT      NOT NULL AUTO_INCREMENT,
    wallet_id  BIGINT      NOT NULL,
    type       VARCHAR(20) NOT NULL,
    amount     BIGINT      NOT NULL, -- always positive; the type gives the direction (PAYMENT decreases the balance)
    auction_id BIGINT      NULL,     -- set for PAYMENT / PAYOUT
    created_at DATETIME(6) NOT NULL,
    CONSTRAINT pk_wallet_transactions PRIMARY KEY (id),
    CONSTRAINT fk_wallet_transactions_wallet FOREIGN KEY (wallet_id) REFERENCES wallets (id),
    CONSTRAINT ck_wallet_transactions_type CHECK (type IN ('SIGNUP_BONUS', 'TOP_UP', 'PAYMENT', 'PAYOUT')),
    CONSTRAINT ck_wallet_transactions_amount CHECK (amount > 0),
    INDEX ix_wallet_transactions_wallet_created (wallet_id, created_at)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci;

-- One row per settled auction: makes POST /internal/wallet/settlements idempotent.
CREATE TABLE wallet_settlements (
    auction_id      BIGINT      NOT NULL,
    winner_username VARCHAR(50) NULL, -- NULL when the auction ended without bids
    seller_username VARCHAR(50) NOT NULL,
    amount          BIGINT      NULL,
    created_at      DATETIME(6) NOT NULL,
    CONSTRAINT pk_wallet_settlements PRIMARY KEY (auction_id),
    CONSTRAINT fk_wallet_settlements_winner FOREIGN KEY (winner_username) REFERENCES users (username),
    CONSTRAINT fk_wallet_settlements_seller FOREIGN KEY (seller_username) REFERENCES users (username)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci;
