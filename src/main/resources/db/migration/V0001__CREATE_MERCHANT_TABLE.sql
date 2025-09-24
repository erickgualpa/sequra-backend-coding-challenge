CREATE TABLE IF NOT EXISTS merchant (
    id UUID PRIMARY KEY,
    reference VARCHAR(255) NOT NULL,
    email VARCHAR(255) NOT NULL,
    live_on TIMESTAMPTZ NOT NULL,
    disbursement_frequency VARCHAR(255) NOT NULL,
    minimum_monthly_fee_in_cents BIGINT NOT NULL,
    created_at TIMESTAMPTZ NOT NULL,
    CONSTRAINT merchant_reference_unique UNIQUE (reference)
);