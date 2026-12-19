-- Tables added by the Payment Failure Analyzer. Existing gateway tables (users, transactions) are not touched.

CREATE TABLE IF NOT EXISTS failure_group (
    id               BIGINT AUTO_INCREMENT PRIMARY KEY,
    signature        CHAR(64)      NOT NULL,
    gateway          VARCHAR(64)   NOT NULL,
    error_code       VARCHAR(64)   NOT NULL,
    payment_method   VARCHAR(32),
    occurrence_count BIGINT        NOT NULL DEFAULT 0,
    total_amount     DECIMAL(16,2) NOT NULL DEFAULT 0,
    first_seen_at    DATETIME(3)   NOT NULL,
    last_seen_at     DATETIME(3)   NOT NULL,
    UNIQUE KEY uk_failure_group_signature (signature),
    KEY idx_failure_group_count (occurrence_count)
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS failed_transaction (
    id               BIGINT AUTO_INCREMENT PRIMARY KEY,
    transaction_id   BIGINT        NULL,
    transaction_ref  VARCHAR(64)   NOT NULL,
    merchant_id      VARCHAR(64),
    user_id          VARCHAR(64),
    amount           DECIMAL(12,2) NOT NULL,
    currency         CHAR(3)       NOT NULL DEFAULT 'INR',
    payment_method   VARCHAR(32),
    gateway          VARCHAR(64)   NOT NULL,
    error_code       VARCHAR(64)   NOT NULL,
    error_message    VARCHAR(1000),
    gateway_response TEXT,
    retry_count      INT           NOT NULL DEFAULT 0,
    failed_at        DATETIME(3)   NOT NULL,
    created_at       DATETIME(3)   NOT NULL,
    group_id         BIGINT        NULL,
    KEY idx_ft_group (group_id),
    KEY idx_ft_merchant (merchant_id),
    KEY idx_ft_failed_at (failed_at),
    CONSTRAINT fk_ft_group FOREIGN KEY (group_id) REFERENCES failure_group (id)
) ENGINE=InnoDB;

CREATE TABLE IF NOT EXISTS failure_analysis (
    id              BIGINT AUTO_INCREMENT PRIMARY KEY,
    group_id        BIGINT       NOT NULL,
    category        VARCHAR(32)  NOT NULL,
    root_cause_key  VARCHAR(80)  NOT NULL,
    root_cause      TEXT         NOT NULL,
    confidence      DOUBLE       NOT NULL,
    suggested_fix   TEXT         NOT NULL,
    retryable       BOOLEAN      NOT NULL,
    source          VARCHAR(16)  NOT NULL,
    model           VARCHAR(64),
    created_at      DATETIME(3)  NOT NULL,
    updated_at      DATETIME(3)  NOT NULL,
    UNIQUE KEY uk_fa_group (group_id),
    KEY idx_fa_root_cause (root_cause_key),
    CONSTRAINT fk_fa_group FOREIGN KEY (group_id) REFERENCES failure_group (id)
) ENGINE=InnoDB;
