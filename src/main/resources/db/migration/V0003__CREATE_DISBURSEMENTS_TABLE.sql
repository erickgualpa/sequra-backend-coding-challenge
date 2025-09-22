CREATE TABLE IF NOT EXISTS disbursements (
    id UUID PRIMARY KEY,
    merchant_id UUID NOT NULL REFERENCES merchant(id),
    payment_date TIMESTAMPTZ NOT NULL,
    created_at TIMESTAMPTZ NOT NULL,
    CONSTRAINT disbursement_unique_merchant_payment_date UNIQUE (merchant_id, payment_date)
);
ALTER TABLE orders ADD COLUMN disbursement_id UUID REFERENCES disbursements(id);