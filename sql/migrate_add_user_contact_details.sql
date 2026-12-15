-- Run this once in MySQL Workbench when upgrading an existing REVALO-Viva database.
-- New databases created from schema.sql already have these columns.
USE revalo_viva;

ALTER TABLE users
  ADD COLUMN email VARCHAR(254) NULL,
  ADD COLUMN contact_number VARCHAR(10) NULL,
  ADD COLUMN location VARCHAR(160) NULL;

-- Keep existing accounts usable. Replace these placeholder details with real ones if desired.
UPDATE users
SET email = CONCAT('legacy+', user_id, '@example.invalid'),
    contact_number = '0000000000',
    location = 'Not provided'
WHERE email IS NULL OR contact_number IS NULL OR location IS NULL;

ALTER TABLE users
  MODIFY COLUMN email VARCHAR(254) NOT NULL,
  MODIFY COLUMN contact_number VARCHAR(10) NOT NULL,
  MODIFY COLUMN location VARCHAR(160) NOT NULL,
  ADD UNIQUE KEY users_email_unique (email);
