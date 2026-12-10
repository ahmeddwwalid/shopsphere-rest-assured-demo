-- ============================================================
--  ShopSphere Mini E-Commerce - MySQL setup
--  Run once as root:  mysql -u root -p < database/init.sql
--  Tables are created automatically by Hibernate on first start,
--  and the sample data is loaded by DataSeeder.java.
-- ============================================================
CREATE DATABASE IF NOT EXISTS mini_ecommerce CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;

-- Optional dedicated user (then start the backend with DB_USERNAME=shop DB_PASSWORD=Shop@1234)
CREATE USER IF NOT EXISTS 'shop'@'localhost' IDENTIFIED BY 'Shop@1234';
GRANT ALL PRIVILEGES ON mini_ecommerce.* TO 'shop'@'localhost';
FLUSH PRIVILEGES;
