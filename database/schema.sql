CREATE DATABASE IF NOT EXISTS college_lost_found;
USE college_lost_found;

CREATE TABLE users (
  user_id INT PRIMARY KEY AUTO_INCREMENT,
  full_name VARCHAR(100) NOT NULL,
  email VARCHAR(150) NOT NULL UNIQUE,
  phone VARCHAR(30),
  password_hash VARCHAR(300) NOT NULL,
  role ENUM('STUDENT','ADMIN') NOT NULL DEFAULT 'STUDENT',
  created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE items (
  item_id INT PRIMARY KEY AUTO_INCREMENT,
  user_id INT NOT NULL,
  report_type ENUM('LOST','FOUND') NOT NULL,
  item_name VARCHAR(120) NOT NULL,
  category VARCHAR(60) NOT NULL,
  description TEXT,
  location VARCHAR(150) NOT NULL,
  item_date DATE NOT NULL,
  image_path VARCHAR(255),
  status ENUM('OPEN','MATCHED','CLAIM_PENDING','RETURNED','REJECTED') DEFAULT 'OPEN',
  approval_status ENUM('PENDING','APPROVED','REJECTED') NOT NULL DEFAULT 'APPROVED',
  reviewed_by INT NULL,
  reviewed_at TIMESTAMP NULL,
  created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
  CONSTRAINT fk_item_user FOREIGN KEY (user_id) REFERENCES users(user_id),
  CONSTRAINT fk_item_reviewer FOREIGN KEY (reviewed_by) REFERENCES users(user_id),
  INDEX idx_item_type_status (report_type,status,approval_status,item_date)
);

CREATE TABLE matches (
  match_id INT PRIMARY KEY AUTO_INCREMENT,
  lost_item_id INT NOT NULL,
  found_item_id INT NOT NULL,
  match_score DECIMAL(5,2) NOT NULL,
  match_status ENUM('SUGGESTED','CONFIRMED','DISMISSED') DEFAULT 'SUGGESTED',
  created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
  UNIQUE KEY unique_pair (lost_item_id, found_item_id),
  FOREIGN KEY (lost_item_id) REFERENCES items(item_id),
  FOREIGN KEY (found_item_id) REFERENCES items(item_id)
);

CREATE TABLE claims (
  claim_id INT PRIMARY KEY AUTO_INCREMENT,
  match_id INT NOT NULL,
  claimant_id INT NOT NULL,
  ownership_detail VARCHAR(500) NOT NULL,
  claim_status ENUM('PENDING','APPROVED','REJECTED') DEFAULT 'PENDING',
  recovery_code VARCHAR(20),
  reviewed_by INT NULL,
  reviewed_at TIMESTAMP NULL,
  returned_at TIMESTAMP NULL,
  created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
  FOREIGN KEY (match_id) REFERENCES matches(match_id),
  FOREIGN KEY (claimant_id) REFERENCES users(user_id),
  FOREIGN KEY (reviewed_by) REFERENCES users(user_id),
  UNIQUE KEY one_claim_per_match (match_id, claimant_id)
);

-- Register your account first, then promote it to administrator:
-- UPDATE users SET role='ADMIN' WHERE email='your-email@example.com';
