-- A 4-digit delivery code must not be guessable by trying them all.
ALTER TABLE delivery_assignments
    ADD COLUMN otp_attempts INTEGER NOT NULL DEFAULT 0 CHECK (otp_attempts >= 0),
    ADD COLUMN otp_locked_until TIMESTAMPTZ;
