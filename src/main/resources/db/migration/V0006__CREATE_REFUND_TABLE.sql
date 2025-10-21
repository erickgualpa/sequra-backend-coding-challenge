CREATE TABLE IF NOT EXISTS refunds (
    id UUID PRIMARY KEY,
    order_id varchar(36) NOT NULL references orders(id),
    disbursement_id UUID DEFAULT NULL references disbursements(id),
    amount_in_cents BIGINT NOT NULL,
    merchant_amount_diff_in_cents BIGINT NOT NULL,
    commission_fee_amount_diff_in_cents BIGINT NOT NULL,
    created_at TIMESTAMPTZ NOT NULL
);