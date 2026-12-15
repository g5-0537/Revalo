-- Run this once in MySQL Workbench if your existing listings table
-- still has the old quantity_tonnes > 0 check constraint.
USE revalo_viva;

ALTER TABLE listings DROP CHECK listings_chk_1;
ALTER TABLE listings
  ADD CONSTRAINT listings_chk_1 CHECK (quantity_tonnes >= 0);
