-- Customers sign in by mobile or email OTP. A phone or email identifies an account only once verified.
ALTER TABLE users ADD COLUMN phone_verified_at TIMESTAMPTZ;
ALTER TABLE users ADD COLUMN email_verified_at TIMESTAMPTZ;

DROP INDEX uq_users_phone;
DROP INDEX uq_users_staff_email;
CREATE UNIQUE INDEX uq_users_verified_phone ON users (phone)
    WHERE phone_verified_at IS NOT NULL AND deleted_at IS NULL;
CREATE UNIQUE INDEX uq_users_partner_phone ON users (phone)
    WHERE role = 'DELIVERY_PARTNER' AND deleted_at IS NULL;
CREATE UNIQUE INDEX uq_users_login_email ON users (lower(email))
    WHERE (role IN ('ADMIN', 'KITCHEN_STAFF') OR email_verified_at IS NOT NULL) AND deleted_at IS NULL;
CREATE INDEX idx_users_phone ON users (phone);

ALTER TABLE otp_verifications RENAME COLUMN phone TO destination;
ALTER TABLE otp_verifications ALTER COLUMN destination TYPE VARCHAR(254);
ALTER TABLE otp_verifications ALTER COLUMN purpose TYPE VARCHAR(60);
ALTER TABLE otp_verifications ADD COLUMN channel VARCHAR(10) NOT NULL DEFAULT 'MOBILE'
    CHECK (channel IN ('MOBILE', 'EMAIL'));

ALTER TABLE refresh_tokens ADD COLUMN rotated_at TIMESTAMPTZ;
