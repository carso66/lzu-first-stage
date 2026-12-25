-- Existing integration database: run this additive script only.
CREATE TABLE IF NOT EXISTS stock_deduction (
    deduct_request_id VARCHAR(128) NOT NULL PRIMARY KEY,
    sku_id BIGINT NOT NULL,
    quantity INT NOT NULL,
    account_id BIGINT NOT NULL,
    buyer_id BIGINT NOT NULL,
    status VARCHAR(16) NOT NULL,
    created_at BIGINT NOT NULL,
    updated_at BIGINT NOT NULL
);
