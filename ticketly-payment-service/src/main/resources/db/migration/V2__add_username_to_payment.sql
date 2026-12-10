-- the owner of the payment, so a user can only read his own payments.
-- payments created before this migration get 'unknown'.
ALTER TABLE payment ADD COLUMN username VARCHAR(255) NOT NULL DEFAULT 'unknown';
