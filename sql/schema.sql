CREATE DATABASE IF NOT EXISTS revalo_viva CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci;
USE revalo_viva;

CREATE TABLE IF NOT EXISTS users (
  user_id BIGINT PRIMARY KEY AUTO_INCREMENT,
  company_name VARCHAR(120) NOT NULL,
  username VARCHAR(60) NOT NULL UNIQUE,
  email VARCHAR(254) NOT NULL UNIQUE,
  contact_number VARCHAR(10) NOT NULL,
  location VARCHAR(160) NOT NULL,
  password_hash VARCHAR(100) NOT NULL,
  password_salt VARCHAR(100) NOT NULL,
  role ENUM('SUPPLIER','BUYER','BOTH') NOT NULL,
  created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE IF NOT EXISTS materials (
  material_id INT PRIMARY KEY AUTO_INCREMENT,
  name VARCHAR(100) NOT NULL UNIQUE,
  category VARCHAR(80) NOT NULL
);

CREATE TABLE IF NOT EXISTS listings (
  listing_id BIGINT PRIMARY KEY AUTO_INCREMENT,
  supplier_name VARCHAR(120) NOT NULL,
  material_id INT NOT NULL,
  quantity_tonnes DECIMAL(10,2) NOT NULL CHECK(quantity_tonnes >= 0),
  price_per_tonne DECIMAL(10,2) NOT NULL CHECK(price_per_tonne >= 0),
  supplier_city VARCHAR(100) NOT NULL,
  quality_note VARCHAR(200) NOT NULL,
  available BOOLEAN NOT NULL DEFAULT TRUE,
  FOREIGN KEY(material_id) REFERENCES materials(material_id)
);

CREATE TABLE IF NOT EXISTS orders (
  order_id BIGINT PRIMARY KEY AUTO_INCREMENT,
  buyer_name VARCHAR(120) NOT NULL,
  listing_id BIGINT NOT NULL,
  destination_city VARCHAR(100) NOT NULL,
  distance_km DECIMAL(10,2) NOT NULL CHECK(distance_km >= 0),
  quantity_tonnes DECIMAL(10,2) NOT NULL,
  material_cost DECIMAL(12,2) NOT NULL,
  transport_cost DECIMAL(12,2) NOT NULL,
  total_cost DECIMAL(12,2) NOT NULL,
  status ENUM('PENDING','ACCEPTED','DISPATCHED','DELIVERED','CANCELLED') NOT NULL DEFAULT 'PENDING',
  created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
  FOREIGN KEY(listing_id) REFERENCES listings(listing_id)
);

INSERT IGNORE INTO materials(name,category) VALUES
 ('Fly Ash','Construction'),('Blast Furnace Slag','Construction'),
 ('Sawdust','Industrial By-product'),('Rice Husk Ash','Construction');
