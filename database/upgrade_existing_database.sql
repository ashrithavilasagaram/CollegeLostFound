-- BACK UP your database before running this migration.
-- Run this only if you already have the earlier CollegeLostFound database.
USE college_lost_found;

ALTER TABLE users ADD COLUMN phone VARCHAR(30) NULL;

ALTER TABLE items
  ADD COLUMN approval_status ENUM('PENDING','APPROVED','REJECTED') NOT NULL DEFAULT 'APPROVED',
  ADD COLUMN reviewed_by INT NULL,
  ADD COLUMN reviewed_at TIMESTAMP NULL;

-- Keep all reports already in your database visible and usable.
UPDATE items SET approval_status='APPROVED';

ALTER TABLE claims
  ADD COLUMN reviewed_by INT NULL,
  ADD COLUMN reviewed_at TIMESTAMP NULL,
  ADD COLUMN returned_at TIMESTAMP NULL;

-- Optional foreign keys for audit fields:
ALTER TABLE items
  ADD CONSTRAINT fk_item_reviewer FOREIGN KEY (reviewed_by) REFERENCES users(user_id);
ALTER TABLE claims
  ADD CONSTRAINT fk_claim_reviewer FOREIGN KEY (reviewed_by) REFERENCES users(user_id);
