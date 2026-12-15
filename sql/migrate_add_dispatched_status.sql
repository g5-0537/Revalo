-- Run this once in MySQL Workbench when upgrading an existing REVALO-Viva database.
-- New installations already get DISPATCHED from schema.sql.
USE revalo_viva;

ALTER TABLE orders
  MODIFY COLUMN status ENUM('PENDING','ACCEPTED','DISPATCHED','DELIVERED','CANCELLED')
  NOT NULL DEFAULT 'PENDING';
