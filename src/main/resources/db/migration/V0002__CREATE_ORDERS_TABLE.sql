CREATE TABLE IF NOT EXISTS orders (
    id VARCHAR(255) PRIMARY KEY,
    merchant_id UUID NOT NULL REFERENCES merchant(id),
    amount_in_cents BIGINT NOT NULL,
    commission_fee NUMERIC(5, 2) NOT NULL,
    created_at TIMESTAMPTZ NOT NULL
);