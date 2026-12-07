-- auction_db: auctions, their photos and the bid history.
-- Owners: K (auctions, auction_photos), M (bids). Baseline of the simplified architecture (ADR-005, 07.12.2026):
-- from now on, only new V<n>__*.sql files.
-- seller_username, highest_bidder_username, winner_username and bidder_username are logical references to
-- user_db.users.username (another schema, so no foreign key).

CREATE TABLE auctions (
    id                      BIGINT        NOT NULL AUTO_INCREMENT,
    seller_username         VARCHAR(50)   NOT NULL,
    title                   VARCHAR(120)  NOT NULL,
    description             VARCHAR(2000) NOT NULL,
    starting_price          BIGINT        NOT NULL,
    min_increment           BIGINT        NOT NULL,
    current_price           BIGINT        NOT NULL, -- = starting_price until the first bid
    highest_bidder_username VARCHAR(50)   NULL,
    bid_count               INT           NOT NULL DEFAULT 0,
    start_time              DATETIME(6)   NOT NULL,
    end_time                DATETIME(6)   NOT NULL, -- moves forward with anti-sniping
    original_end_time       DATETIME(6)   NOT NULL,
    extension_count         INT           NOT NULL DEFAULT 0,
    status                  VARCHAR(20)   NOT NULL,
    winner_username         VARCHAR(50)   NULL,
    final_price             BIGINT        NULL,
    settlement_status       VARCHAR(20)   NOT NULL DEFAULT 'NONE',
    created_at              DATETIME(6)   NOT NULL,
    CONSTRAINT pk_auctions PRIMARY KEY (id),
    CONSTRAINT ck_auctions_status CHECK (status IN ('SCHEDULED', 'ACTIVE', 'ENDED')),
    CONSTRAINT ck_auctions_settlement CHECK (settlement_status IN ('NONE', 'PENDING', 'DONE')),
    CONSTRAINT ck_auctions_prices CHECK (starting_price >= 1 AND min_increment >= 1 AND current_price >= starting_price),
    CONSTRAINT ck_auctions_times CHECK (end_time > start_time AND end_time >= original_end_time),
    -- The leader exists if and only if there is at least one bid.
    CONSTRAINT ck_auctions_leader CHECK ((bid_count = 0 AND highest_bidder_username IS NULL)
        OR (bid_count > 0 AND highest_bidder_username IS NOT NULL)),
    INDEX ix_auctions_status_start (status, start_time),
    INDEX ix_auctions_status_end (status, end_time),
    INDEX ix_auctions_seller (seller_username)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci;

CREATE TABLE auction_photos (
    id         BIGINT      NOT NULL AUTO_INCREMENT,
    auction_id BIGINT      NOT NULL,
    filename   VARCHAR(64) NOT NULL, -- random UUID + extension, never the client's file name
    position   INT         NOT NULL, -- 0 = main photo, max 5 photos (0..4)
    CONSTRAINT pk_auction_photos PRIMARY KEY (id),
    CONSTRAINT uq_auction_photos_filename UNIQUE (filename),
    CONSTRAINT uq_auction_photos_auction_position UNIQUE (auction_id, position),
    CONSTRAINT fk_auction_photos_auction FOREIGN KEY (auction_id) REFERENCES auctions (id) ON DELETE CASCADE,
    CONSTRAINT ck_auction_photos_position CHECK (position BETWEEN 0 AND 4)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci;

-- Bid history. The place-bid flow locks the auctions row (SELECT ... FOR UPDATE) before inserting here.
CREATE TABLE bids (
    id              BIGINT      NOT NULL AUTO_INCREMENT,
    auction_id      BIGINT      NOT NULL,
    bidder_username VARCHAR(50) NOT NULL,
    amount          BIGINT      NOT NULL,
    created_at      DATETIME(6) NOT NULL,
    CONSTRAINT pk_bids PRIMARY KEY (id),
    CONSTRAINT fk_bids_auction FOREIGN KEY (auction_id) REFERENCES auctions (id),
    -- Accepted amounts strictly increase per auction: a duplicate amount means a lost-update bug.
    CONSTRAINT uq_bids_auction_amount UNIQUE (auction_id, amount),
    CONSTRAINT ck_bids_amount CHECK (amount > 0),
    INDEX ix_bids_auction_created (auction_id, created_at),
    INDEX ix_bids_bidder_created (bidder_username, created_at)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci;
