ALTER TABLE disbursements
    ADD COLUMN merchant_amount BIGINT NOT NULL,
    ADD COLUMN commission_fee_amount BIGINT NOT NULL ;