-- Run this once in MySQL Workbench when upgrading an existing REVALO-Viva database.
-- New installations already get these columns from schema.sql.
USE revalo_viva;

ALTER TABLE orders
  ADD COLUMN destination_city VARCHAR(100) NULL,
  ADD COLUMN distance_km DECIMAL(10,2) NULL;

UPDATE orders
SET destination_city = 'Not recorded', distance_km = 0
WHERE destination_city IS NULL OR distance_km IS NULL;

ALTER TABLE orders
  MODIFY COLUMN destination_city VARCHAR(100) NOT NULL,
  MODIFY COLUMN distance_km DECIMAL(10,2) NOT NULL,
  ADD CONSTRAINT orders_distance_check CHECK (distance_km >= 0);
