-- =====================================================================
-- CSDL mẫu của Hệ thống quản lý & bán quần áo trực tuyến (database `store`)
-- Gồm cấu trúc 16 bảng + dữ liệu mẫu: 3 tài khoản (admin, staff, customer),
-- danh mục, 25 sản phẩm kèm biến thể size–màu và ảnh, mã khuyến mãi, vài đơn thử.
-- Ảnh sản phẩm nằm ở backend/uploads/ (đường dẫn /uploads/<tên file>).
--
-- Cách nhập (XAMPP / phpMyAdmin):
--   1. Tạo database `store`, bảng mã utf8mb4_general_ci
--   2. Chọn database `store` → Import → chọn file này → Go
-- Hoặc dòng lệnh:  mysql -u root store < database/store.sql
-- =====================================================================

-- MariaDB dump 10.20-13.1.2-MariaDB, for osx10.23 (arm64)
--
-- Host: 127.0.0.1    Database: store
-- ------------------------------------------------------
-- Server version	13.1.2-MariaDB

SET @OLD_CHARACTER_SET_CLIENT=@@CHARACTER_SET_CLIENT;
SET @OLD_CHARACTER_SET_RESULTS=@@CHARACTER_SET_RESULTS;
SET @OLD_COLLATION_CONNECTION=@@COLLATION_CONNECTION;
SET NAMES utf8mb4;
SET @OLD_TIME_ZONE=@@TIME_ZONE;
SET TIME_ZONE='+00:00';
SET @OLD_UNIQUE_CHECKS=@@UNIQUE_CHECKS, UNIQUE_CHECKS=0;
SET @OLD_FOREIGN_KEY_CHECKS=@@FOREIGN_KEY_CHECKS, FOREIGN_KEY_CHECKS=0;
SET @OLD_SQL_MODE=@@SQL_MODE, SQL_MODE='NO_AUTO_VALUE_ON_ZERO';
/*M!100616 SET @OLD_NOTE_VERBOSITY=@@NOTE_VERBOSITY, NOTE_VERBOSITY=0 */;

--
-- Table structure for table `addresses`
--

DROP TABLE IF EXISTS `addresses`;
SET @saved_cs_client     = @@character_set_client;
SET character_set_client = utf8mb4;
CREATE TABLE `addresses` (
  `id` bigint(20) NOT NULL AUTO_INCREMENT,
  `created_at` datetime(6) DEFAULT NULL,
  `district` varchar(255) NOT NULL,
  `is_default` bit(1) DEFAULT NULL,
  `phone` varchar(255) NOT NULL,
  `province` varchar(255) NOT NULL,
  `receiver_name` varchar(255) NOT NULL,
  `street_address` varchar(255) NOT NULL,
  `ward` varchar(255) NOT NULL,
  `user_id` bigint(20) NOT NULL,
  PRIMARY KEY (`id`),
  KEY `FK1fa36y2oqhao3wgg2rw1pi459` (`user_id`),
  CONSTRAINT `FK1fa36y2oqhao3wgg2rw1pi459` FOREIGN KEY (`user_id`) REFERENCES `users` (`id`)
) ENGINE=InnoDB AUTO_INCREMENT=2 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci;
SET character_set_client = @saved_cs_client;

--
-- Dumping data for table `addresses`
--

SET @OLD_AUTOCOMMIT=@@AUTOCOMMIT, @@AUTOCOMMIT=0;
LOCK TABLES `addresses` WRITE;
ALTER TABLE `addresses` DISABLE KEYS;
INSERT INTO `addresses` VALUES
(1,'2026-12-16 01:24:12.309054','Cầu Giấy',0x01,'0912345678','Hà Nội','Nguyễn Văn A','144 Xuân Thủy','Dịch Vọng Hậu',3);
ALTER TABLE `addresses` ENABLE KEYS;
UNLOCK TABLES;
COMMIT;
SET AUTOCOMMIT=@OLD_AUTOCOMMIT;

--
-- Table structure for table `cart_items`
--

DROP TABLE IF EXISTS `cart_items`;
SET @saved_cs_client     = @@character_set_client;
SET character_set_client = utf8mb4;
CREATE TABLE `cart_items` (
  `id` bigint(20) NOT NULL AUTO_INCREMENT,
  `created_at` datetime(6) DEFAULT NULL,
  `quantity` int(11) NOT NULL,
  `updated_at` datetime(6) DEFAULT NULL,
  `user_id` bigint(20) NOT NULL,
  `variant_id` bigint(20) NOT NULL,
  PRIMARY KEY (`id`),
  UNIQUE KEY `UKtqui2xapupvn22rpgk9ytimt5` (`user_id`,`variant_id`),
  KEY `FK5yyw1o0dor9gmxfra1dqvn4qa` (`variant_id`),
  CONSTRAINT `FK5yyw1o0dor9gmxfra1dqvn4qa` FOREIGN KEY (`variant_id`) REFERENCES `product_variants` (`id`),
  CONSTRAINT `FK709eickf3kc0dujx3ub9i7btf` FOREIGN KEY (`user_id`) REFERENCES `users` (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci;
SET character_set_client = @saved_cs_client;

--
-- Dumping data for table `cart_items`
--

SET @OLD_AUTOCOMMIT=@@AUTOCOMMIT, @@AUTOCOMMIT=0;
LOCK TABLES `cart_items` WRITE;
ALTER TABLE `cart_items` DISABLE KEYS;
ALTER TABLE `cart_items` ENABLE KEYS;
UNLOCK TABLES;
COMMIT;
SET AUTOCOMMIT=@OLD_AUTOCOMMIT;

--
-- Table structure for table `categories`
--

DROP TABLE IF EXISTS `categories`;
SET @saved_cs_client     = @@character_set_client;
SET character_set_client = utf8mb4;
CREATE TABLE `categories` (
  `id` bigint(20) NOT NULL AUTO_INCREMENT,
  `created_at` datetime(6) DEFAULT NULL,
  `description` varchar(255) DEFAULT NULL,
  `image_url` varchar(255) DEFAULT NULL,
  `is_active` bit(1) DEFAULT NULL,
  `name` varchar(255) NOT NULL,
  `slug` varchar(255) NOT NULL,
  `sort_order` int(11) DEFAULT NULL,
  `parent_id` bigint(20) DEFAULT NULL,
  PRIMARY KEY (`id`),
  UNIQUE KEY `UK_oul14ho7bctbefv8jywp5v3i2` (`slug`),
  KEY `FKsaok720gsu4u2wrgbk10b5n8d` (`parent_id`),
  CONSTRAINT `FKsaok720gsu4u2wrgbk10b5n8d` FOREIGN KEY (`parent_id`) REFERENCES `categories` (`id`)
) ENGINE=InnoDB AUTO_INCREMENT=6 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci;
SET character_set_client = @saved_cs_client;

--
-- Dumping data for table `categories`
--

SET @OLD_AUTOCOMMIT=@@AUTOCOMMIT, @@AUTOCOMMIT=0;
LOCK TABLES `categories` WRITE;
ALTER TABLE `categories` DISABLE KEYS;
INSERT INTO `categories` VALUES
(1,'2026-12-16 00:27:41.647540','Áo thun cổ tròn, form boxy và regular',NULL,0x01,'Áo thun','ao-thun',0,NULL),
(2,'2026-12-16 00:27:41.656520','Áo polo cổ bẻ',NULL,0x01,'Áo polo','ao-polo',0,NULL),
(3,'2026-12-16 00:27:41.663904','Quần tây, kaki, jean',NULL,0x01,'Quần','quan',0,NULL),
(4,'2026-12-16 00:27:41.670625','Áo khoác denim',NULL,0x01,'Áo khoác','ao-khoac',0,NULL),
(5,'2026-12-16 00:52:14.543641',NULL,NULL,0x00,'Đầm dự tiệc thử','dam-du-tiec-thu',0,NULL);
ALTER TABLE `categories` ENABLE KEYS;
UNLOCK TABLES;
COMMIT;
SET AUTOCOMMIT=@OLD_AUTOCOMMIT;

--
-- Table structure for table `inventory_logs`
--

DROP TABLE IF EXISTS `inventory_logs`;
SET @saved_cs_client     = @@character_set_client;
SET character_set_client = utf8mb4;
CREATE TABLE `inventory_logs` (
  `id` bigint(20) NOT NULL AUTO_INCREMENT,
  `created_at` datetime(6) DEFAULT NULL,
  `note` varchar(255) DEFAULT NULL,
  `quantity` int(11) NOT NULL,
  `type` enum('IMPORT','EXPORT','ADJUSTMENT','RETURN') NOT NULL,
  `created_by` bigint(20) NOT NULL,
  `variant_id` bigint(20) NOT NULL,
  PRIMARY KEY (`id`),
  KEY `FK4wpkltsrgpqhuvgtn4uschhm1` (`created_by`),
  KEY `FKlaqbtcw8sr9ohhuoa5j37jdds` (`variant_id`),
  CONSTRAINT `FK4wpkltsrgpqhuvgtn4uschhm1` FOREIGN KEY (`created_by`) REFERENCES `users` (`id`),
  CONSTRAINT `FKlaqbtcw8sr9ohhuoa5j37jdds` FOREIGN KEY (`variant_id`) REFERENCES `product_variants` (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci;
SET character_set_client = @saved_cs_client;

--
-- Dumping data for table `inventory_logs`
--

SET @OLD_AUTOCOMMIT=@@AUTOCOMMIT, @@AUTOCOMMIT=0;
LOCK TABLES `inventory_logs` WRITE;
ALTER TABLE `inventory_logs` DISABLE KEYS;
ALTER TABLE `inventory_logs` ENABLE KEYS;
UNLOCK TABLES;
COMMIT;
SET AUTOCOMMIT=@OLD_AUTOCOMMIT;

--
-- Table structure for table `order_items`
--

DROP TABLE IF EXISTS `order_items`;
SET @saved_cs_client     = @@character_set_client;
SET character_set_client = utf8mb4;
CREATE TABLE `order_items` (
  `id` bigint(20) NOT NULL AUTO_INCREMENT,
  `color` varchar(255) NOT NULL,
  `product_name` varchar(255) NOT NULL,
  `quantity` int(11) NOT NULL,
  `size` varchar(255) NOT NULL,
  `total_price` decimal(12,0) NOT NULL,
  `unit_price` decimal(12,0) NOT NULL,
  `order_id` bigint(20) NOT NULL,
  `variant_id` bigint(20) NOT NULL,
  PRIMARY KEY (`id`),
  KEY `FKbioxgbv59vetrxe0ejfubep1w` (`order_id`),
  KEY `FKemq71edpbn9wsxnxncfn1algp` (`variant_id`),
  CONSTRAINT `FKbioxgbv59vetrxe0ejfubep1w` FOREIGN KEY (`order_id`) REFERENCES `orders` (`id`),
  CONSTRAINT `FKemq71edpbn9wsxnxncfn1algp` FOREIGN KEY (`variant_id`) REFERENCES `product_variants` (`id`)
) ENGINE=InnoDB AUTO_INCREMENT=5 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci;
SET character_set_client = @saved_cs_client;

--
-- Dumping data for table `order_items`
--

SET @OLD_AUTOCOMMIT=@@AUTOCOMMIT, @@AUTOCOMMIT=0;
LOCK TABLES `order_items` WRITE;
ALTER TABLE `order_items` DISABLE KEYS;
INSERT INTO `order_items` VALUES
(1,'Đỏ gạch','Áo thun Original đỏ gạch',1,'M',249000,249000,1,2),
(2,'Be','Quần tây kaki be',2,'L',798000,399000,2,23),
(3,'Trắng','Áo thun Simple Life',1,'M',260000,260000,3,10),
(4,'Xanh nhạt','Áo khoác denim xanh nhạt',1,'L',590000,590000,4,35);
ALTER TABLE `order_items` ENABLE KEYS;
UNLOCK TABLES;
COMMIT;
SET AUTOCOMMIT=@OLD_AUTOCOMMIT;

--
-- Table structure for table `orders`
--

DROP TABLE IF EXISTS `orders`;
SET @saved_cs_client     = @@character_set_client;
SET character_set_client = utf8mb4;
CREATE TABLE `orders` (
  `id` bigint(20) NOT NULL AUTO_INCREMENT,
  `cancel_reason` varchar(255) DEFAULT NULL,
  `created_at` datetime(6) DEFAULT NULL,
  `discount_amount` decimal(12,0) DEFAULT NULL,
  `note` varchar(255) DEFAULT NULL,
  `order_code` varchar(255) NOT NULL,
  `receiver_name` varchar(255) NOT NULL,
  `receiver_phone` varchar(255) NOT NULL,
  `refund_amount` decimal(12,0) DEFAULT NULL,
  `shipping_address` varchar(255) NOT NULL,
  `shipping_fee` decimal(12,0) DEFAULT NULL,
  `status` enum('PENDING_PAYMENT','PENDING','CONFIRMED','PROCESSING','SHIPPING','DELIVERED','CANCELLED','RETURNED') NOT NULL,
  `subtotal` decimal(12,0) NOT NULL,
  `total_amount` decimal(12,0) NOT NULL,
  `updated_at` datetime(6) DEFAULT NULL,
  `user_id` bigint(20) NOT NULL,
  `promotion_code` varchar(50) DEFAULT NULL,
  PRIMARY KEY (`id`),
  UNIQUE KEY `UK_dhk2umg8ijjkg4njg6891trit` (`order_code`),
  KEY `FK32ql8ubntj5uh44ph9659tiih` (`user_id`),
  CONSTRAINT `FK32ql8ubntj5uh44ph9659tiih` FOREIGN KEY (`user_id`) REFERENCES `users` (`id`)
) ENGINE=InnoDB AUTO_INCREMENT=5 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci;
SET character_set_client = @saved_cs_client;

--
-- Dumping data for table `orders`
--

SET @OLD_AUTOCOMMIT=@@AUTOCOMMIT, @@AUTOCOMMIT=0;
LOCK TABLES `orders` WRITE;
ALTER TABLE `orders` DISABLE KEYS;
INSERT INTO `orders` VALUES
(1,NULL,'2026-12-16 01:24:12.341420',24900,NULL,'DH20261216012412943E','Nguyễn Văn A','0912345678',NULL,'144 Xuân Thủy, Dịch Vọng Hậu, Cầu Giấy, Hà Nội',30000,'PENDING',249000,254100,'2026-12-16 01:24:36.103732',3,NULL),
(2,NULL,'2026-12-16 01:32:44.313516',0,NULL,'DH20261216013244F5EA','Nguyễn Văn A','0912345678',NULL,'144 Xuân Thủy, Dịch Vọng Hậu, Cầu Giấy, Hà Nội',0,'PENDING',798000,798000,'2026-12-16 01:32:44.375177',3,NULL),
(3,NULL,'2026-12-16 01:33:36.789152',0,NULL,'DH202612160133366CD8','Nguyễn Văn A','0912345678',NULL,'144 Xuân Thủy, Dịch Vọng Hậu, Cầu Giấy, Hà Nội',30000,'PENDING',260000,290000,'2026-12-16 01:33:36.982495',3,NULL),
(4,NULL,'2026-12-16 01:50:19.196285',0,'Tu kiem thu webhook','DH202612160150196BB9','Nguyễn Văn A','0912345678',NULL,'144 Xuân Thủy, Dịch Vọng Hậu, Cầu Giấy, Hà Nội',0,'PENDING',590000,590000,'2026-12-16 01:50:31.583863',3,NULL);
ALTER TABLE `orders` ENABLE KEYS;
UNLOCK TABLES;
COMMIT;
SET AUTOCOMMIT=@OLD_AUTOCOMMIT;

--
-- Table structure for table `password_reset_tokens`
--

DROP TABLE IF EXISTS `password_reset_tokens`;
SET @saved_cs_client     = @@character_set_client;
SET character_set_client = utf8mb4;
CREATE TABLE `password_reset_tokens` (
  `id` bigint(20) NOT NULL AUTO_INCREMENT,
  `created_at` datetime(6) DEFAULT NULL,
  `expiry_date` datetime(6) NOT NULL,
  `token` varchar(255) NOT NULL,
  `used` bit(1) DEFAULT NULL,
  `user_id` bigint(20) NOT NULL,
  PRIMARY KEY (`id`),
  UNIQUE KEY `UK_71lqwbwtklmljk3qlsugr1mig` (`token`),
  KEY `FKk3ndxg5xp6v7wd4gjyusp15gq` (`user_id`),
  CONSTRAINT `FKk3ndxg5xp6v7wd4gjyusp15gq` FOREIGN KEY (`user_id`) REFERENCES `users` (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci;
SET character_set_client = @saved_cs_client;

--
-- Dumping data for table `password_reset_tokens`
--

SET @OLD_AUTOCOMMIT=@@AUTOCOMMIT, @@AUTOCOMMIT=0;
LOCK TABLES `password_reset_tokens` WRITE;
ALTER TABLE `password_reset_tokens` DISABLE KEYS;
ALTER TABLE `password_reset_tokens` ENABLE KEYS;
UNLOCK TABLES;
COMMIT;
SET AUTOCOMMIT=@OLD_AUTOCOMMIT;

--
-- Table structure for table `payments`
--

DROP TABLE IF EXISTS `payments`;
SET @saved_cs_client     = @@character_set_client;
SET character_set_client = utf8mb4;
CREATE TABLE `payments` (
  `id` bigint(20) NOT NULL AUTO_INCREMENT,
  `amount` decimal(12,0) NOT NULL,
  `created_at` datetime(6) DEFAULT NULL,
  `method` enum('COD','BANK_TRANSFER','MOMO','VNPAY','BALANCE') NOT NULL,
  `paid_at` datetime(6) DEFAULT NULL,
  `status` enum('PENDING','COMPLETED','FAILED','REFUNDED') NOT NULL,
  `transaction_id` varchar(255) DEFAULT NULL,
  `order_id` bigint(20) NOT NULL,
  PRIMARY KEY (`id`),
  UNIQUE KEY `UK_8vo36cen604as7etdfwmyjsxt` (`order_id`),
  CONSTRAINT `FK81gagumt0r8y3rmudcgpbk42l` FOREIGN KEY (`order_id`) REFERENCES `orders` (`id`)
) ENGINE=InnoDB AUTO_INCREMENT=5 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci;
SET character_set_client = @saved_cs_client;

--
-- Dumping data for table `payments`
--

SET @OLD_AUTOCOMMIT=@@AUTOCOMMIT, @@AUTOCOMMIT=0;
LOCK TABLES `payments` WRITE;
ALTER TABLE `payments` DISABLE KEYS;
INSERT INTO `payments` VALUES
(1,254100,'2026-12-16 01:24:12.343686','BANK_TRANSFER','2026-12-16 01:24:36.103289','COMPLETED','FT1797359076',1),
(2,798000,'2026-12-16 01:32:44.318984','BANK_TRANSFER','2026-12-16 01:32:44.374691','COMPLETED','FT3',2),
(3,290000,'2026-12-16 01:33:36.790496','BANK_TRANSFER','2026-12-16 01:33:36.982029','COMPLETED','FT1797359616',3),
(4,590000,'2026-12-16 01:50:19.205974','BANK_TRANSFER','2026-12-16 01:50:31.582711','COMPLETED','FT1797360630TEST',4);
ALTER TABLE `payments` ENABLE KEYS;
UNLOCK TABLES;
COMMIT;
SET AUTOCOMMIT=@OLD_AUTOCOMMIT;

--
-- Table structure for table `product_images`
--

DROP TABLE IF EXISTS `product_images`;
SET @saved_cs_client     = @@character_set_client;
SET character_set_client = utf8mb4;
CREATE TABLE `product_images` (
  `id` bigint(20) NOT NULL AUTO_INCREMENT,
  `alt_text` varchar(255) DEFAULT NULL,
  `created_at` datetime(6) DEFAULT NULL,
  `image_url` varchar(255) NOT NULL,
  `is_primary` bit(1) DEFAULT NULL,
  `sort_order` int(11) DEFAULT NULL,
  `product_id` bigint(20) NOT NULL,
  PRIMARY KEY (`id`),
  KEY `FKqnq71xsohugpqwf3c9gxmsuy` (`product_id`),
  CONSTRAINT `FKqnq71xsohugpqwf3c9gxmsuy` FOREIGN KEY (`product_id`) REFERENCES `products` (`id`)
) ENGINE=InnoDB AUTO_INCREMENT=121 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci;
SET character_set_client = @saved_cs_client;

--
-- Dumping data for table `product_images`
--

SET @OLD_AUTOCOMMIT=@@AUTOCOMMIT, @@AUTOCOMMIT=0;
LOCK TABLES `product_images` WRITE;
ALTER TABLE `product_images` DISABLE KEYS;
INSERT INTO `product_images` VALUES
(26,NULL,'2026-12-16 02:16:04.582372','/uploads/1f68f15b-a416-4084-a415-e1db759ae132.jpg',0x01,0,1),
(27,NULL,'2026-12-16 02:16:04.589295','/uploads/3639c476-19cb-42c3-906f-92faa36f6249.jpg',0x00,1,1),
(28,NULL,'2026-12-16 02:16:04.590118','/uploads/1dc6161e-5a65-4e55-ae9f-7dd8d134dc3a.jpg',0x00,2,1),
(29,NULL,'2026-12-16 02:16:04.590795','/uploads/012a4940-9184-4cd4-b26f-7d900738f4c9.jpg',0x00,3,1),
(30,NULL,'2026-12-16 02:16:04.591393','/uploads/04e386b5-000d-43b3-b34e-71ea811cbd59.jpg',0x00,4,1),
(31,NULL,'2026-12-16 02:16:04.611750','/uploads/3bd3ea09-b59e-46a4-828d-c0fe76d7c1b7.jpg',0x01,0,2),
(32,NULL,'2026-12-16 02:16:04.612325','/uploads/ae58341b-9f3d-44c6-b3ae-7f4a6323f3f7.jpg',0x00,1,2),
(33,NULL,'2026-12-16 02:16:04.612829','/uploads/2c536033-29a7-4626-b2a1-8237d002fe04.jpg',0x00,2,2),
(34,NULL,'2026-12-16 02:16:04.613313','/uploads/ddfae2c1-18d2-4a44-8187-ba91c5f7663a.jpg',0x00,3,2),
(35,NULL,'2026-12-16 02:16:04.613765','/uploads/2bc981a3-5f9b-4bdb-96fc-5190e0d6c910.jpg',0x00,4,2),
(36,NULL,'2026-12-16 02:16:04.614167','/uploads/17419514-5356-482c-aaf0-313bac241acb.jpg',0x00,5,2),
(37,NULL,'2026-12-16 02:16:04.632031','/uploads/0440b484-853b-4773-b013-e3858175f593.jpg',0x01,0,3),
(38,NULL,'2026-12-16 02:16:04.632806','/uploads/091045e8-7290-4e59-a229-45289fbd9493.jpg',0x00,1,3),
(39,NULL,'2026-12-16 02:16:04.633299','/uploads/ad2d325a-24b7-4199-89fc-df6559836dc2.jpg',0x00,2,3),
(40,NULL,'2026-12-16 02:16:04.650658','/uploads/40483e59-77c8-4b1e-8b64-7a8f457809af.jpg',0x01,0,4),
(41,NULL,'2026-12-16 02:16:04.651304','/uploads/19a6abd4-57d2-4852-add8-6dee6bc35f9b.jpg',0x00,1,4),
(42,NULL,'2026-12-16 02:16:04.651728','/uploads/13bc9873-c5f6-433b-a5de-243937cb7dc2.jpg',0x00,2,4),
(43,NULL,'2026-12-16 02:16:04.669056','/uploads/427b6884-c756-4b63-92c6-b3a93b3122fd.jpg',0x01,0,5),
(44,NULL,'2026-12-16 02:16:04.669596','/uploads/13bc9873-c5f6-433b-a5de-243937cb7dc2.jpg',0x00,1,5),
(45,NULL,'2026-12-16 02:16:04.685896','/uploads/0bd52a7b-2188-48a1-89d0-675f8e796a4f.jpg',0x01,0,6),
(46,NULL,'2026-12-16 02:16:04.686403','/uploads/20bed35d-d6d0-42d4-9cba-aa79e3010c35.jpg',0x00,1,6),
(47,NULL,'2026-12-16 02:16:04.686781','/uploads/176b44c4-a38f-4ba2-b47d-fc82bae5b62c.jpg',0x00,2,6),
(48,NULL,'2026-12-16 02:16:04.687192','/uploads/6490b117-7194-4750-a968-d2442b5a1d9a.jpg',0x00,3,6),
(49,NULL,'2026-12-16 02:16:04.687539','/uploads/0187fa6a-794b-414f-b0f4-6c6fa294e7f9.jpg',0x00,4,6),
(50,NULL,'2026-12-16 02:16:04.687887','/uploads/31fc87b0-e290-4a72-8fe0-2f6d2f59620c.jpg',0x00,5,6),
(51,NULL,'2026-12-16 02:16:04.703932','/uploads/27a28de8-d199-469b-80b1-52156c9b8eed.jpg',0x01,0,7),
(52,NULL,'2026-12-16 02:16:04.704539','/uploads/73b728b8-c5cf-45be-b040-b867d55ad2f8.jpg',0x00,1,7),
(53,NULL,'2026-12-16 02:16:04.705012','/uploads/5e4a39da-3b4c-44f7-b009-d108a272e43f.jpg',0x00,2,7),
(54,NULL,'2026-12-16 02:16:04.705425','/uploads/cat-251fdf5a-3358-40d6-969f-e28c9848b3ec.jpg',0x00,3,7),
(55,NULL,'2026-12-16 02:16:04.705760','/uploads/b3fe00f2-c850-4c5b-a63d-7cad220b2377.jpg',0x00,4,7),
(56,NULL,'2026-12-16 02:16:04.721841','/uploads/1525bdbb-ab26-458b-aa75-58ad7a364d66.jpg',0x01,0,8),
(57,NULL,'2026-12-16 02:16:04.722567','/uploads/47f98ef6-6a5a-4057-90c9-c248bb4dd8bf.jpg',0x00,1,8),
(58,NULL,'2026-12-16 02:16:04.723134','/uploads/e820b8a6-c634-4cac-96ff-497e012ce2db.jpg',0x00,2,8),
(59,NULL,'2026-12-16 02:16:04.723653','/uploads/d4123ae0-a0d5-4f5c-99d1-b6d3c052af49.webp',0x00,3,8),
(60,NULL,'2026-12-16 02:16:04.739727','/uploads/9e5d2186-fd7a-45cb-a0f9-92cde6af7783.jpg',0x01,0,9),
(61,NULL,'2026-12-16 02:16:04.740141','/uploads/e8c70e63-2f5a-4854-8916-7c3cae1238f7.jpg',0x00,1,9),
(62,NULL,'2026-12-16 02:16:04.740460','/uploads/04e386b5-000d-43b3-b34e-71ea811cbd59.jpg',0x00,2,9),
(63,NULL,'2026-12-16 02:16:04.753256','/uploads/7d0b379f-b2df-4de5-b445-d499886f28ea.jpg',0x01,0,10),
(64,NULL,'2026-12-16 02:16:04.753557','/uploads/c07e19eb-f5ec-4c92-879d-da4e11aa0581.jpg',0x00,1,10),
(65,NULL,'2026-12-16 02:16:04.753854','/uploads/ff3794c2-2984-44e3-a756-8e4c92dcf9ae.jpg',0x00,2,10),
(66,NULL,'2026-12-16 02:16:04.754171','/uploads/7519c1b5-adb3-4d41-ba25-344cd34a3d91.jpg',0x00,3,10),
(67,NULL,'2026-12-16 02:16:04.754469','/uploads/305b978b-85da-47a1-b88e-5b0505f1fd5b.jpg',0x00,4,10),
(68,NULL,'2026-12-16 02:16:04.754895','/uploads/9e6e1524-82d1-4ceb-b4fd-fb36ec664ad9.jpg',0x00,5,10),
(69,NULL,'2026-12-16 02:16:04.755216','/uploads/20ccb68e-15be-4878-9e49-37af1bbb7a48.jpg',0x00,6,10),
(70,NULL,'2026-12-16 02:16:04.765849','/uploads/3d3c8335-e48d-472f-9ccc-5fd2d550b70c.jpg',0x01,0,11),
(71,NULL,'2026-12-16 02:16:04.766153','/uploads/a31179ac-31e0-4d9a-9499-6a747299c6a4.jpg',0x00,1,11),
(72,NULL,'2026-12-16 02:16:04.766453','/uploads/162b714f-9188-4826-a821-af490c245b32.jpg',0x00,2,11),
(73,NULL,'2026-12-16 02:16:04.766726','/uploads/ad2d325a-24b7-4199-89fc-df6559836dc2.jpg',0x00,3,11),
(74,NULL,'2026-12-16 02:16:04.775897','/uploads/5acb9464-0885-4e53-9478-c29f117ff966.jpg',0x01,0,12),
(75,NULL,'2026-12-16 02:16:04.776258','/uploads/cat-4fb7a167-3d2a-428d-bfee-3c734120d9ff.jpg',0x00,1,12),
(76,NULL,'2026-12-16 02:16:04.776592','/uploads/d09e57cf-c163-4237-a2e8-1f60d68c707f.jpg',0x00,2,12),
(77,NULL,'2026-12-16 02:16:04.784512','/uploads/cat-68d0c6f5-ee76-4f2b-9258-c2ef5297a789.jpeg',0x01,0,13),
(78,NULL,'2026-12-16 02:16:04.784845','/uploads/e9227726-eecb-4185-970a-3a5391eb44c2.jpg',0x00,1,13),
(79,NULL,'2026-12-16 02:16:04.792933','/uploads/cat-ac7ac0ee-1ea7-475b-87fc-847c38b86ead.png',0x01,0,14),
(80,NULL,'2026-12-16 02:16:04.793276','/uploads/f89d465c-fef3-4502-8e81-a3aab2100c08.jpg',0x00,1,14),
(81,NULL,'2026-12-16 02:16:04.801460','/uploads/192b0ab6-7420-49a6-959f-3c614ee87383.jpg',0x01,0,15),
(82,NULL,'2026-12-16 02:16:04.801770','/uploads/04e386b5-000d-43b3-b34e-71ea811cbd59.jpg',0x00,1,15),
(83,NULL,'2026-12-16 02:16:04.810843','/uploads/4dd92900-3492-4efe-a524-a080afb7de8f.jpg',0x01,0,16),
(84,NULL,'2026-12-16 02:16:04.811324','/uploads/742493e5-7966-4f15-8efd-737d191d1435.jpg',0x00,1,16),
(85,NULL,'2026-12-16 02:16:04.811692','/uploads/13bc9873-c5f6-433b-a5de-243937cb7dc2.jpg',0x00,2,16),
(86,NULL,'2026-12-16 02:16:04.822148','/uploads/fbf68a15-f93b-486e-967c-1b582755f554.jpg',0x01,0,17),
(87,NULL,'2026-12-16 02:16:04.822488','/uploads/427b6884-c756-4b63-92c6-b3a93b3122fd.jpg',0x00,1,17),
(88,NULL,'2026-12-16 02:16:04.822820','/uploads/a7463e32-2203-49a9-a05f-e5c33206bbdd.jpg',0x00,2,17),
(89,NULL,'2026-12-16 02:16:04.823102','/uploads/a42b552b-9640-4b2f-a971-a6ae74503b58.jpg',0x00,3,17),
(90,NULL,'2026-12-16 02:16:04.823363','/uploads/ddff571d-26cc-4398-a378-d1386d70075d.jpg',0x00,4,17),
(91,NULL,'2026-12-16 02:16:04.823628','/uploads/13bc9873-c5f6-433b-a5de-243937cb7dc2.jpg',0x00,5,17),
(92,NULL,'2026-12-16 02:16:04.832588','/uploads/41914052-5a20-42de-ae7b-350c8269345a.jpg',0x01,0,18),
(93,NULL,'2026-12-16 02:16:04.832906','/uploads/6f342557-8207-41a4-adfe-75df565f1acc.jpg',0x00,1,18),
(94,NULL,'2026-12-16 02:16:04.833170','/uploads/13bc9873-c5f6-433b-a5de-243937cb7dc2.jpg',0x00,2,18),
(95,NULL,'2026-12-16 02:16:04.842566','/uploads/cat-be56772d-a92a-43ec-b833-3f6e6d55a4c1.jpg',0x01,0,19),
(96,NULL,'2026-12-16 02:16:04.842875','/uploads/cat-be7ccfae-adb3-41aa-aeee-5af2f1e40646.jpg',0x00,1,19),
(97,NULL,'2026-12-16 02:16:04.843123','/uploads/13bc9873-c5f6-433b-a5de-243937cb7dc2.jpg',0x00,2,19),
(98,NULL,'2026-12-16 02:16:04.853487','/uploads/61e60baf-2648-4ad6-8e36-03269b1e4c6f.jpg',0x01,0,20),
(99,NULL,'2026-12-16 02:16:04.853757','/uploads/719e4f11-7fd4-4989-b4dc-5465ac57ae78.jpg',0x00,1,20),
(100,NULL,'2026-12-16 02:16:04.854034','/uploads/7951598c-af5c-4e56-b3d6-531175e55893.jpg',0x00,2,20),
(101,NULL,'2026-12-16 02:16:04.854298','/uploads/89a2c3db-f827-4f85-ace3-e63782066ba2.jpg',0x00,3,20),
(102,NULL,'2026-12-16 02:16:04.854548','/uploads/e0b137ef-3012-4532-b997-31fa4452e946.jpg',0x00,4,20),
(103,NULL,'2026-12-16 02:16:04.854807','/uploads/ad5cd968-e7bf-4313-b13a-14a74204d656.jpg',0x00,5,20),
(104,NULL,'2026-12-16 02:16:04.864801','/uploads/4845d455-6d95-45b5-bc4d-d9bbaccba2fb.jpg',0x01,0,21),
(105,NULL,'2026-12-16 02:16:04.865076','/uploads/aa8d3e9f-93c5-477c-bb31-eea6d6e58b2f.jpg',0x00,1,21),
(106,NULL,'2026-12-16 02:16:04.865332','/uploads/0001c8bd-2c5e-4826-b427-3b080d1dbfdb.jpg',0x00,2,21),
(107,NULL,'2026-12-16 02:16:04.865581','/uploads/64765a71-3866-48ba-8ee8-8c1d02f0dd8d.jpg',0x00,3,21),
(108,NULL,'2026-12-16 02:16:04.865830','/uploads/c3823747-feba-4e99-8b4f-eca1ce71cf76.jpg',0x00,4,21),
(109,NULL,'2026-12-16 02:16:04.874791','/uploads/7cbb1d0a-9398-445c-a864-9db918a20144.jpg',0x01,0,22),
(110,NULL,'2026-12-16 02:16:04.875028','/uploads/bce78a3d-288e-4714-9585-c78ae68ed00b.jpg',0x00,1,22),
(111,NULL,'2026-12-16 02:16:04.875264','/uploads/d4a5e8f0-e72f-4426-9992-ce1781557584.jpg',0x00,2,22),
(112,NULL,'2026-12-16 02:16:04.883254','/uploads/cat-88f52f6d-ef0c-4efe-87ce-72fc45eb0fb4.png',0x01,0,23),
(113,NULL,'2026-12-16 02:16:04.883519','/uploads/b3fe00f2-c850-4c5b-a63d-7cad220b2377.jpg',0x00,1,23),
(114,NULL,'2026-12-16 02:16:04.891176','/uploads/cat-1c1a187c-978d-47d2-93c0-65e412bfa8aa.jpg',0x01,0,24),
(115,NULL,'2026-12-16 02:16:04.891440','/uploads/c3823747-feba-4e99-8b4f-eca1ce71cf76.jpg',0x00,1,24),
(116,NULL,'2026-12-16 02:16:04.900244','/uploads/20f50533-3f31-45fd-8af1-f2e0e094d0a0.jpg',0x01,0,25),
(117,NULL,'2026-12-16 02:16:04.900475','/uploads/89817ec1-5fc5-4711-9b59-a513ae3197a9.jpg',0x00,1,25),
(118,NULL,'2026-12-16 02:16:04.900693','/uploads/a24e90e8-b3dd-48ef-a003-8846cdc832de.jpg',0x00,2,25),
(119,NULL,'2026-12-16 02:16:04.900903','/uploads/50b071e6-5aeb-42ea-92d4-4f9d96bb5596.jpg',0x00,3,25),
(120,NULL,'2026-12-16 02:16:04.901116','/uploads/d4123ae0-a0d5-4f5c-99d1-b6d3c052af49.webp',0x00,4,25);
ALTER TABLE `product_images` ENABLE KEYS;
UNLOCK TABLES;
COMMIT;
SET AUTOCOMMIT=@OLD_AUTOCOMMIT;

--
-- Table structure for table `product_variants`
--

DROP TABLE IF EXISTS `product_variants`;
SET @saved_cs_client     = @@character_set_client;
SET character_set_client = utf8mb4;
CREATE TABLE `product_variants` (
  `id` bigint(20) NOT NULL AUTO_INCREMENT,
  `color` varchar(255) NOT NULL,
  `color_code` varchar(255) DEFAULT NULL,
  `created_at` datetime(6) DEFAULT NULL,
  `image_index` int(11) DEFAULT NULL,
  `is_active` bit(1) DEFAULT NULL,
  `price_adjustment` decimal(12,0) DEFAULT NULL,
  `size` varchar(255) NOT NULL,
  `sku` varchar(255) NOT NULL,
  `stock_quantity` int(11) NOT NULL,
  `product_id` bigint(20) NOT NULL,
  PRIMARY KEY (`id`),
  UNIQUE KEY `UKqftlp982upbw9ey6wuyt4a4ga` (`product_id`,`size`,`color`),
  UNIQUE KEY `UK_q935p2d1pbjm39n0063ghnfgn` (`sku`),
  CONSTRAINT `FKosqitn4s405cynmhb87lkvuau` FOREIGN KEY (`product_id`) REFERENCES `products` (`id`)
) ENGINE=InnoDB AUTO_INCREMENT=144 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci;
SET character_set_client = @saved_cs_client;

--
-- Dumping data for table `product_variants`
--

SET @OLD_AUTOCOMMIT=@@AUTOCOMMIT, @@AUTOCOMMIT=0;
LOCK TABLES `product_variants` WRITE;
ALTER TABLE `product_variants` DISABLE KEYS;
INSERT INTO `product_variants` VALUES
(1,'Đỏ gạch','#A0503C','2026-12-16 00:27:41.690964',0,0x01,0,'S','SP01-A05-S',15,1),
(2,'Đỏ gạch','#A0503C','2026-12-16 00:27:41.692488',0,0x01,0,'M','SP01-A05-M',14,1),
(3,'Đỏ gạch','#A0503C','2026-12-16 00:27:41.693194',0,0x01,0,'L','SP01-A05-L',15,1),
(4,'Đỏ gạch','#A0503C','2026-12-16 00:27:41.693767',0,0x01,0,'XL','SP01-A05-XL',15,1),
(5,'Đen','#111111','2026-12-16 00:27:41.715626',0,0x01,0,'S','SP02-111-S',12,2),
(6,'Đen','#111111','2026-12-16 00:27:41.716568',0,0x01,0,'M','SP02-111-M',12,2),
(7,'Đen','#111111','2026-12-16 00:27:41.717211',0,0x01,0,'L','SP02-111-L',12,2),
(8,'Đen','#111111','2026-12-16 00:27:41.717783',0,0x01,0,'XL','SP02-111-XL',3,2),
(9,'Trắng','#F5F5F5','2026-12-16 00:27:41.730563',0,0x01,0,'S','SP03-F5F-S',10,3),
(10,'Trắng','#F5F5F5','2026-12-16 00:27:41.731244',0,0x01,0,'M','SP03-F5F-M',9,3),
(11,'Trắng','#F5F5F5','2026-12-16 00:27:41.731797',0,0x01,0,'L','SP03-F5F-L',10,3),
(12,'Trắng','#F5F5F5','2026-12-16 00:27:41.732585',0,0x01,0,'XL','SP03-F5F-XL',10,3),
(13,'Trắng sọc','#FFFFFF','2026-12-16 00:27:41.745819',0,0x01,0,'S','SP04-FFF-S',8,4),
(14,'Trắng sọc','#FFFFFF','2026-12-16 00:27:41.746377',0,0x01,0,'M','SP04-FFF-M',8,4),
(15,'Trắng sọc','#FFFFFF','2026-12-16 00:27:41.746903',0,0x01,0,'L','SP04-FFF-L',8,4),
(16,'Trắng sọc','#FFFFFF','2026-12-16 00:27:41.747615',0,0x01,0,'XL','SP04-FFF-XL',8,4),
(17,'Đen','#111111','2026-12-16 00:27:41.759029',0,0x01,0,'S','SP05-111-S',0,5),
(18,'Đen','#111111','2026-12-16 00:27:41.759514',0,0x01,0,'M','SP05-111-M',9,5),
(19,'Đen','#111111','2026-12-16 00:27:41.760053',0,0x01,0,'L','SP05-111-L',9,5),
(20,'Đen','#111111','2026-12-16 00:27:41.760564',0,0x01,0,'XL','SP05-111-XL',9,5),
(21,'Be','#E8E0CC','2026-12-16 00:27:41.771194',0,0x01,0,'S','SP06-E8E-S',14,6),
(22,'Be','#E8E0CC','2026-12-16 00:27:41.771710',0,0x01,0,'M','SP06-E8E-M',14,6),
(23,'Be','#E8E0CC','2026-12-16 00:27:41.772202',0,0x01,0,'L','SP06-E8E-L',12,6),
(24,'Be','#E8E0CC','2026-12-16 00:27:41.772606',0,0x01,0,'XL','SP06-E8E-XL',14,6),
(25,'Xám rêu','#9A9278','2026-12-16 00:27:41.773016',1,0x01,0,'S','SP06-9A9-S',6,6),
(26,'Xám rêu','#9A9278','2026-12-16 00:27:41.773421',1,0x01,0,'M','SP06-9A9-M',6,6),
(27,'Xám rêu','#9A9278','2026-12-16 00:27:41.774128',1,0x01,0,'L','SP06-9A9-L',6,6),
(28,'Xám rêu','#9A9278','2026-12-16 00:27:41.774827',1,0x01,0,'XL','SP06-9A9-XL',6,6),
(29,'Đen wash','#2B2522','2026-12-16 00:27:41.787312',0,0x01,0,'S','SP07-2B2-S',7,7),
(30,'Đen wash','#2B2522','2026-12-16 00:27:41.787815',0,0x01,0,'M','SP07-2B2-M',7,7),
(31,'Đen wash','#2B2522','2026-12-16 00:27:41.788223',0,0x01,0,'L','SP07-2B2-L',7,7),
(32,'Đen wash','#2B2522','2026-12-16 00:27:41.788597',0,0x01,0,'XL','SP07-2B2-XL',7,7),
(33,'Xanh nhạt','#A9C3DA','2026-12-16 00:27:41.798249',0,0x01,0,'S','SP08-A9C-S',5,8),
(34,'Xanh nhạt','#A9C3DA','2026-12-16 00:27:41.798891',0,0x01,0,'M','SP08-A9C-M',5,8),
(35,'Xanh nhạt','#A9C3DA','2026-12-16 00:27:41.799567',0,0x01,0,'L','SP08-A9C-L',4,8),
(36,'Xanh nhạt','#A9C3DA','2026-12-16 00:27:41.800292',0,0x01,0,'XL','SP08-A9C-XL',5,8),
(37,'Đen','#1A1A1A','2026-12-16 02:16:04.736067',0,0x01,0,'S','SP09-DEN-S',18,9),
(38,'Đen','#1A1A1A','2026-12-16 02:16:04.736542',0,0x01,0,'M','SP09-DEN-M',18,9),
(39,'Đen','#1A1A1A','2026-12-16 02:16:04.736916',0,0x01,0,'L','SP09-DEN-L',18,9),
(40,'Đen','#1A1A1A','2026-12-16 02:16:04.737298',0,0x01,0,'XL','SP09-DEN-XL',15,9),
(41,'Be cát','#D8C8A8','2026-12-16 02:16:04.737778',1,0x01,0,'S','SP09-BEC-S',11,9),
(42,'Be cát','#D8C8A8','2026-12-16 02:16:04.738378',1,0x01,0,'M','SP09-BEC-M',11,9),
(43,'Be cát','#D8C8A8','2026-12-16 02:16:04.738920',1,0x01,0,'L','SP09-BEC-L',11,9),
(44,'Be cát','#D8C8A8','2026-12-16 02:16:04.739363',1,0x01,0,'XL','SP09-BEC-XL',8,9),
(45,'Trắng','#F7F7F5','2026-12-16 02:16:04.750382',0,0x01,0,'S','SP10-TRG-S',20,10),
(46,'Trắng','#F7F7F5','2026-12-16 02:16:04.750757',0,0x01,0,'M','SP10-TRG-M',20,10),
(47,'Trắng','#F7F7F5','2026-12-16 02:16:04.751111',0,0x01,0,'L','SP10-TRG-L',20,10),
(48,'Trắng','#F7F7F5','2026-12-16 02:16:04.751430',0,0x01,0,'XL','SP10-TRG-XL',17,10),
(49,'Xanh navy','#1F3A5F','2026-12-16 02:16:04.751751',1,0x01,0,'S','SP10-NVY-S',9,10),
(50,'Xanh navy','#1F3A5F','2026-12-16 02:16:04.752069',1,0x01,0,'M','SP10-NVY-M',9,10),
(51,'Xanh navy','#1F3A5F','2026-12-16 02:16:04.752439',1,0x01,0,'L','SP10-NVY-L',9,10),
(52,'Xanh navy','#1F3A5F','2026-12-16 02:16:04.752909',1,0x01,0,'XL','SP10-NVY-XL',6,10),
(53,'Trắng','#F5F5F5','2026-12-16 02:16:04.763203',0,0x01,0,'S','SP11-TRG-S',12,11),
(54,'Trắng','#F5F5F5','2026-12-16 02:16:04.763746',0,0x01,0,'M','SP11-TRG-M',12,11),
(55,'Trắng','#F5F5F5','2026-12-16 02:16:04.764091',0,0x01,0,'L','SP11-TRG-L',12,11),
(56,'Trắng','#F5F5F5','2026-12-16 02:16:04.764393',0,0x01,0,'XL','SP11-TRG-XL',9,11),
(57,'Đen','#111111','2026-12-16 02:16:04.764682',1,0x01,0,'S','SP11-DEN-S',16,11),
(58,'Đen','#111111','2026-12-16 02:16:04.764989',1,0x01,0,'M','SP11-DEN-M',16,11),
(59,'Đen','#111111','2026-12-16 02:16:04.765280',1,0x01,0,'L','SP11-DEN-L',16,11),
(60,'Đen','#111111','2026-12-16 02:16:04.765562',1,0x01,0,'XL','SP11-DEN-XL',13,11),
(61,'Kem','#EFE6D2','2026-12-16 02:16:04.774567',0,0x01,0,'S','SP12-KEM-S',25,12),
(62,'Kem','#EFE6D2','2026-12-16 02:16:04.774936',0,0x01,0,'M','SP12-KEM-M',25,12),
(63,'Kem','#EFE6D2','2026-12-16 02:16:04.775247',0,0x01,0,'L','SP12-KEM-L',25,12),
(64,'Kem','#EFE6D2','2026-12-16 02:16:04.775547',0,0x01,0,'XL','SP12-KEM-XL',22,12),
(65,'Kem','#EFE9DC','2026-12-16 02:16:04.783258',0,0x01,0,'S','SP13-KEM-S',9,13),
(66,'Kem','#EFE9DC','2026-12-16 02:16:04.783587',0,0x01,0,'M','SP13-KEM-M',9,13),
(67,'Kem','#EFE9DC','2026-12-16 02:16:04.783910',0,0x01,0,'L','SP13-KEM-L',9,13),
(68,'Kem','#EFE9DC','2026-12-16 02:16:04.784194',0,0x01,0,'XL','SP13-KEM-XL',6,13),
(69,'Đen','#111111','2026-12-16 02:16:04.791707',0,0x01,0,'S','SP14-DEN-S',6,14),
(70,'Đen','#111111','2026-12-16 02:16:04.792006',0,0x01,0,'M','SP14-DEN-M',6,14),
(71,'Đen','#111111','2026-12-16 02:16:04.792292',0,0x01,0,'L','SP14-DEN-L',6,14),
(72,'Đen','#111111','2026-12-16 02:16:04.792600',0,0x01,0,'XL','SP14-DEN-XL',3,14),
(73,'Be','#D9CFBF','2026-12-16 02:16:04.800208',0,0x01,0,'S','SP15-BE-S',30,15),
(74,'Be','#D9CFBF','2026-12-16 02:16:04.800545',0,0x01,0,'M','SP15-BE-M',30,15),
(75,'Be','#D9CFBF','2026-12-16 02:16:04.800858',0,0x01,0,'L','SP15-BE-L',30,15),
(76,'Be','#D9CFBF','2026-12-16 02:16:04.801159',0,0x01,0,'XL','SP15-BE-XL',27,15),
(77,'Trắng sọc nâu','#FFFFFF','2026-12-16 02:16:04.809251',0,0x01,0,'S','SP16-TSN-S',10,16),
(78,'Trắng sọc nâu','#FFFFFF','2026-12-16 02:16:04.809559',0,0x01,0,'M','SP16-TSN-M',10,16),
(79,'Trắng sọc nâu','#FFFFFF','2026-12-16 02:16:04.809950',0,0x01,0,'L','SP16-TSN-L',10,16),
(80,'Trắng sọc nâu','#FFFFFF','2026-12-16 02:16:04.810462',0,0x01,0,'XL','SP16-TSN-XL',7,16),
(81,'Be','#D6CDBE','2026-12-16 02:16:04.818751',0,0x01,0,'S','SP17-BE-S',11,17),
(82,'Be','#D6CDBE','2026-12-16 02:16:04.819114',0,0x01,0,'M','SP17-BE-M',11,17),
(83,'Be','#D6CDBE','2026-12-16 02:16:04.819588',0,0x01,0,'L','SP17-BE-L',11,17),
(84,'Be','#D6CDBE','2026-12-16 02:16:04.820079',0,0x01,0,'XL','SP17-BE-XL',8,17),
(85,'Đen','#111111','2026-12-16 02:16:04.820477',1,0x01,0,'S','SP17-DEN-S',7,17),
(86,'Đen','#111111','2026-12-16 02:16:04.820819',1,0x01,0,'M','SP17-DEN-M',7,17),
(87,'Đen','#111111','2026-12-16 02:16:04.821328',1,0x01,0,'L','SP17-DEN-L',7,17),
(88,'Đen','#111111','2026-12-16 02:16:04.821789',1,0x01,0,'XL','SP17-DEN-XL',4,17),
(89,'Xanh rêu','#3E5A4A','2026-12-16 02:16:04.831058',0,0x01,0,'S','SP18-XRE-S',8,18),
(90,'Xanh rêu','#3E5A4A','2026-12-16 02:16:04.831514',0,0x01,0,'M','SP18-XRE-M',8,18),
(91,'Xanh rêu','#3E5A4A','2026-12-16 02:16:04.831879',0,0x01,0,'L','SP18-XRE-L',8,18),
(92,'Xanh rêu','#3E5A4A','2026-12-16 02:16:04.832259',0,0x01,0,'XL','SP18-XRE-XL',5,18),
(93,'Tím','#6B3FA0','2026-12-16 02:16:04.840136',0,0x01,0,'S','SP19-TIM-S',14,19),
(94,'Tím','#6B3FA0','2026-12-16 02:16:04.840521',0,0x01,0,'M','SP19-TIM-M',14,19),
(95,'Tím','#6B3FA0','2026-12-16 02:16:04.840853',0,0x01,0,'L','SP19-TIM-L',14,19),
(96,'Tím','#6B3FA0','2026-12-16 02:16:04.841145',0,0x01,0,'XL','SP19-TIM-XL',11,19),
(97,'Trắng phối xanh','#F2F4F7','2026-12-16 02:16:04.841438',1,0x01,0,'S','SP19-TPX-S',10,19),
(98,'Trắng phối xanh','#F2F4F7','2026-12-16 02:16:04.841715',1,0x01,0,'M','SP19-TPX-M',10,19),
(99,'Trắng phối xanh','#F2F4F7','2026-12-16 02:16:04.841996',1,0x01,0,'L','SP19-TPX-L',10,19),
(100,'Trắng phối xanh','#F2F4F7','2026-12-16 02:16:04.842282',1,0x01,0,'XL','SP19-TPX-XL',7,19),
(101,'Kem','#E9E2D0','2026-12-16 02:16:04.850368',0,0x01,0,'29','SP20-KEM-29',12,20),
(102,'Kem','#E9E2D0','2026-12-16 02:16:04.850708',0,0x01,0,'30','SP20-KEM-30',12,20),
(103,'Kem','#E9E2D0','2026-12-16 02:16:04.850981',0,0x01,0,'31','SP20-KEM-31',12,20),
(104,'Kem','#E9E2D0','2026-12-16 02:16:04.851252',0,0x01,0,'32','SP20-KEM-32',12,20),
(105,'Kem','#E9E2D0','2026-12-16 02:16:04.851524',0,0x01,0,'34','SP20-KEM-34',9,20),
(106,'Xanh đen','#1C2230','2026-12-16 02:16:04.851864',1,0x01,0,'29','SP20-XDE-29',9,20),
(107,'Xanh đen','#1C2230','2026-12-16 02:16:04.852202',1,0x01,0,'30','SP20-XDE-30',9,20),
(108,'Xanh đen','#1C2230','2026-12-16 02:16:04.852513',1,0x01,0,'31','SP20-XDE-31',9,20),
(109,'Xanh đen','#1C2230','2026-12-16 02:16:04.852849',1,0x01,0,'32','SP20-XDE-32',9,20),
(110,'Xanh đen','#1C2230','2026-12-16 02:16:04.853187',1,0x01,0,'34','SP20-XDE-34',6,20),
(111,'Nâu be','#C2A27A','2026-12-16 02:16:04.861758',0,0x01,0,'29','SP21-NBE-29',10,21),
(112,'Nâu be','#C2A27A','2026-12-16 02:16:04.862082',0,0x01,0,'30','SP21-NBE-30',10,21),
(113,'Nâu be','#C2A27A','2026-12-16 02:16:04.862569',0,0x01,0,'31','SP21-NBE-31',10,21),
(114,'Nâu be','#C2A27A','2026-12-16 02:16:04.862871',0,0x01,0,'32','SP21-NBE-32',10,21),
(115,'Nâu be','#C2A27A','2026-12-16 02:16:04.863211',0,0x01,0,'34','SP21-NBE-34',7,21),
(116,'Xám be','#A79F8C','2026-12-16 02:16:04.863492',1,0x01,0,'29','SP21-XBE-29',8,21),
(117,'Xám be','#A79F8C','2026-12-16 02:16:04.863751',1,0x01,0,'30','SP21-XBE-30',8,21),
(118,'Xám be','#A79F8C','2026-12-16 02:16:04.864021',1,0x01,0,'31','SP21-XBE-31',8,21),
(119,'Xám be','#A79F8C','2026-12-16 02:16:04.864276',1,0x01,0,'32','SP21-XBE-32',8,21),
(120,'Xám be','#A79F8C','2026-12-16 02:16:04.864534',1,0x01,0,'34','SP21-XBE-34',5,21),
(121,'Xanh đen','#1B2130','2026-12-16 02:16:04.873417',0,0x01,0,'29','SP22-XDE-29',13,22),
(122,'Xanh đen','#1B2130','2026-12-16 02:16:04.873710',0,0x01,0,'30','SP22-XDE-30',13,22),
(123,'Xanh đen','#1B2130','2026-12-16 02:16:04.873982',0,0x01,0,'31','SP22-XDE-31',13,22),
(124,'Xanh đen','#1B2130','2026-12-16 02:16:04.874267',0,0x01,0,'32','SP22-XDE-32',13,22),
(125,'Xanh đen','#1B2130','2026-12-16 02:16:04.874533',0,0x01,0,'34','SP22-XDE-34',10,22),
(126,'Đen','#111111','2026-12-16 02:16:04.881802',0,0x01,0,'29','SP23-DEN-29',7,23),
(127,'Đen','#111111','2026-12-16 02:16:04.882074',0,0x01,0,'30','SP23-DEN-30',7,23),
(128,'Đen','#111111','2026-12-16 02:16:04.882359',0,0x01,0,'31','SP23-DEN-31',7,23),
(129,'Đen','#111111','2026-12-16 02:16:04.882627',0,0x01,0,'32','SP23-DEN-32',7,23),
(130,'Đen','#111111','2026-12-16 02:16:04.882888',0,0x01,0,'34','SP23-DEN-34',4,23),
(131,'Xanh navy','#1F2A44','2026-12-16 02:16:04.889780',0,0x01,0,'29','SP24-NVY-29',15,24),
(132,'Xanh navy','#1F2A44','2026-12-16 02:16:04.890066',0,0x01,0,'30','SP24-NVY-30',15,24),
(133,'Xanh navy','#1F2A44','2026-12-16 02:16:04.890321',0,0x01,0,'31','SP24-NVY-31',15,24),
(134,'Xanh navy','#1F2A44','2026-12-16 02:16:04.890579',0,0x01,0,'32','SP24-NVY-32',15,24),
(135,'Xanh navy','#1F2A44','2026-12-16 02:16:04.890844',0,0x01,0,'34','SP24-NVY-34',12,24),
(136,'Trắng kem','#ECE8DF','2026-12-16 02:16:04.897518',0,0x01,0,'S','SP25-TKE-S',6,25),
(137,'Trắng kem','#ECE8DF','2026-12-16 02:16:04.897838',0,0x01,0,'M','SP25-TKE-M',6,25),
(138,'Trắng kem','#ECE8DF','2026-12-16 02:16:04.898204',0,0x01,0,'L','SP25-TKE-L',6,25),
(139,'Trắng kem','#ECE8DF','2026-12-16 02:16:04.898634',0,0x01,0,'XL','SP25-TKE-XL',3,25),
(140,'Xanh nhạt','#A9C3DA','2026-12-16 02:16:04.899024',1,0x01,0,'S','SP25-XNH-S',9,25),
(141,'Xanh nhạt','#A9C3DA','2026-12-16 02:16:04.899326',1,0x01,0,'M','SP25-XNH-M',9,25),
(142,'Xanh nhạt','#A9C3DA','2026-12-16 02:16:04.899652',1,0x01,0,'L','SP25-XNH-L',9,25),
(143,'Xanh nhạt','#A9C3DA','2026-12-16 02:16:04.899971',1,0x01,0,'XL','SP25-XNH-XL',6,25);
ALTER TABLE `product_variants` ENABLE KEYS;
UNLOCK TABLES;
COMMIT;
SET AUTOCOMMIT=@OLD_AUTOCOMMIT;

--
-- Table structure for table `products`
--

DROP TABLE IF EXISTS `products`;
SET @saved_cs_client     = @@character_set_client;
SET character_set_client = utf8mb4;
CREATE TABLE `products` (
  `id` bigint(20) NOT NULL AUTO_INCREMENT,
  `base_price` decimal(12,0) NOT NULL,
  `brand` varchar(255) DEFAULT NULL,
  `created_at` datetime(6) DEFAULT NULL,
  `description` text DEFAULT NULL,
  `gender` enum('NAM','NU','UNISEX') DEFAULT NULL,
  `is_active` bit(1) DEFAULT NULL,
  `is_featured` bit(1) DEFAULT NULL,
  `material` varchar(255) DEFAULT NULL,
  `name` varchar(255) NOT NULL,
  `sale_price` decimal(12,0) DEFAULT NULL,
  `slug` varchar(255) NOT NULL,
  `updated_at` datetime(6) DEFAULT NULL,
  `view_count` int(11) DEFAULT NULL,
  `category_id` bigint(20) NOT NULL,
  PRIMARY KEY (`id`),
  UNIQUE KEY `UK_ostq1ec3toafnjok09y9l7dox` (`slug`),
  KEY `FKog2rp4qthbtt2lfyhfo32lsw9` (`category_id`),
  CONSTRAINT `FKog2rp4qthbtt2lfyhfo32lsw9` FOREIGN KEY (`category_id`) REFERENCES `categories` (`id`)
) ENGINE=InnoDB AUTO_INCREMENT=26 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci;
SET character_set_client = @saved_cs_client;

--
-- Dumping data for table `products`
--

SET @OLD_AUTOCOMMIT=@@AUTOCOMMIT, @@AUTOCOMMIT=0;
LOCK TABLES `products` WRITE;
ALTER TABLE `products` DISABLE KEYS;
INSERT INTO `products` VALUES
(1,290000,'Icon Denim','2026-12-16 00:27:41.689420','Áo thun Original đỏ gạch — chất liệu cotton 100%, phù hợp đi học, đi làm, đi chơi.','UNISEX',0x01,0x01,'Cotton 100%','Áo thun Original đỏ gạch',249000,'ao-thun-original-do-gach','2026-12-16 01:24:12.315665',1,1),
(2,320000,'Icon Denim','2026-12-16 00:27:41.714536','Áo thun 304 Icon Denim — chất liệu cotton 100%, phù hợp đi học, đi làm, đi chơi.','NAM',0x01,0x01,'Cotton 100%','Áo thun 304 Icon Denim',NULL,'ao-thun-304-icon-denim','2026-12-16 00:27:41.714545',0,1),
(3,260000,'Icon Denim','2026-12-16 00:27:41.729636','Áo thun Simple Life — chất liệu cotton compact, phù hợp đi học, đi làm, đi chơi.','UNISEX',0x01,0x00,'Cotton compact','Áo thun Simple Life',NULL,'ao-thun-simple-life','2026-12-16 01:33:36.775267',1,1),
(4,390000,'Icon Denim','2026-12-16 00:27:41.744908','Áo polo kẻ sọc viền nâu — chất liệu cotton pique, phù hợp đi học, đi làm, đi chơi.','NAM',0x01,0x01,'Cotton pique','Áo polo kẻ sọc viền nâu',350000,'ao-polo-ke-soc-vien-nau','2026-12-16 00:27:41.744921',0,2),
(5,350000,'Icon Denim','2026-12-16 00:27:41.758162','Áo polo basic đen — chất liệu cotton pique, phù hợp đi học, đi làm, đi chơi.','NAM',0x01,0x00,'Cotton pique','Áo polo basic đen',NULL,'ao-polo-basic-den','2026-12-16 00:52:28.245912',3,2),
(6,450000,'Icon Denim','2026-12-16 00:27:41.770393','Quần tây kaki be — chất liệu kaki co giãn, phù hợp đi học, đi làm, đi chơi.','NAM',0x01,0x01,'Kaki co giãn','Quần tây kaki be',399000,'quan-tay-kaki-be','2026-12-16 02:17:00.462748',3,3),
(7,520000,'Icon Denim','2026-12-16 00:27:41.786533','Quần jean đen wash — chất liệu denim 12oz, phù hợp đi học, đi làm, đi chơi.','UNISEX',0x01,0x00,'Denim 12oz','Quần jean đen wash',NULL,'quan-jean-den-wash','2026-12-16 00:27:41.786546',0,3),
(8,690000,'Icon Denim','2026-12-16 00:27:41.797509','Áo khoác denim xanh nhạt — chất liệu denim, phù hợp đi học, đi làm, đi chơi.','NAM',0x01,0x01,'Denim','Áo khoác denim xanh nhạt',590000,'ao-khoac-denim-xanh-nhat','2026-12-16 00:27:41.797521',0,4),
(9,320000,'Icon Denim','2026-12-16 02:16:04.734881','Áo thun boxy Original thêu nổi – chất liệu cotton 100% 250gsm. Form rộng vừa, cổ tròn bo dày giữ dáng sau nhiều lần giặt. Hình in/thêu bền màu, phù hợp đi học, đi chơi. Màu: Đen, Be cát. Size: S, M, L, XL.','UNISEX',0x01,0x01,'Cotton 100% 250gsm','Áo thun boxy Original thêu nổi',279000,'ao-thun-boxy-original-theu-noi','2026-12-16 02:16:04.734890',0,1),
(10,299000,'Icon Denim','2026-12-16 02:16:04.749721','Áo thun Original Refined – chất liệu cotton 100%. Form rộng vừa, cổ tròn bo dày giữ dáng sau nhiều lần giặt. Hình in/thêu bền màu, phù hợp đi học, đi chơi. Màu: Trắng, Xanh navy. Size: S, M, L, XL.','UNISEX',0x01,0x01,'Cotton 100%','Áo thun Original Refined',NULL,'ao-thun-original-refined','2026-12-16 02:27:26.007785',1,1),
(11,280000,'Icon Denim','2026-12-16 02:16:04.762594','Áo thun túi ngực Icon Originals – chất liệu cotton 100%. Form rộng vừa, cổ tròn bo dày giữ dáng sau nhiều lần giặt. Hình in/thêu bền màu, phù hợp đi học, đi chơi. Màu: Trắng, Đen. Size: S, M, L, XL.','UNISEX',0x01,0x00,'Cotton 100%','Áo thun túi ngực Icon Originals',249000,'ao-thun-tui-nguc-icon-originals','2026-12-16 02:16:04.762602',0,1),
(12,220000,'Icon Denim','2026-12-16 02:16:04.773949','Áo thun Icon basic kem – chất liệu cotton compact. Form rộng vừa, cổ tròn bo dày giữ dáng sau nhiều lần giặt. Hình in/thêu bền màu, phù hợp đi học, đi chơi. Màu: Kem. Size: S, M, L, XL.','UNISEX',0x01,0x00,'Cotton compact','Áo thun Icon basic kem',199000,'ao-thun-icon-basic-kem','2026-12-16 02:16:04.773956',0,1),
(13,250000,'Fashion Store','2026-12-16 02:16:04.782670','Áo thun Pause Pray Proceed – chất liệu cotton 100%. Form rộng vừa, cổ tròn bo dày giữ dáng sau nhiều lần giặt. Hình in/thêu bền màu, phù hợp đi học, đi chơi. Màu: Kem. Size: S, M, L, XL.','NAM',0x01,0x00,'Cotton 100%','Áo thun Pause Pray Proceed',NULL,'ao-thun-pause-pray-proceed','2026-12-16 02:16:04.782677',0,1),
(14,270000,'Fashion Store','2026-12-16 02:16:04.791187','Áo thun oversize HK đen – chất liệu cotton 2 chiều. Form rộng vừa, cổ tròn bo dày giữ dáng sau nhiều lần giặt. Hình in/thêu bền màu, phù hợp đi học, đi chơi. Màu: Đen. Size: S, M, L, XL.','NAM',0x01,0x00,'Cotton 2 chiều','Áo thun oversize HK đen',239000,'ao-thun-oversize-hk-den','2026-12-16 02:16:04.791195',0,1),
(15,199000,'Icon Denim','2026-12-16 02:16:04.799618','Áo thun trơn be – chất liệu cotton 100%. Form rộng vừa, cổ tròn bo dày giữ dáng sau nhiều lần giặt. Hình in/thêu bền màu, phù hợp đi học, đi chơi. Màu: Be. Size: S, M, L, XL.','UNISEX',0x01,0x00,'Cotton 100%','Áo thun trơn be',NULL,'ao-thun-tron-be','2026-12-16 02:16:04.799625',0,1),
(16,420000,'Icon Denim','2026-12-16 02:16:04.808715','Áo polo League sọc nâu – chất liệu vải lưới thể thao. Cổ bẻ đứng form, vải thoáng mát, mặc đi làm hay đi chơi đều lịch sự. Màu: Trắng sọc nâu. Size: S, M, L, XL.','NAM',0x01,0x01,'Vải lưới thể thao','Áo polo League sọc nâu',379000,'ao-polo-league-soc-nau','2026-12-16 02:16:04.808723',0,2),
(17,390000,'Icon Denim','2026-12-16 02:16:04.818195','Áo polo khóa kéo – chất liệu cotton pique. Cổ bẻ đứng form, vải thoáng mát, mặc đi làm hay đi chơi đều lịch sự. Màu: Be, Đen. Size: S, M, L, XL.','NAM',0x01,0x01,'Cotton pique','Áo polo khóa kéo',NULL,'ao-polo-khoa-keo','2026-12-16 03:09:30.075138',2,2),
(18,450000,'Icon Denim','2026-12-16 02:16:04.830124','Áo polo len dệt kim xanh rêu – chất liệu len dệt kim. Cổ bẻ đứng form, vải thoáng mát, mặc đi làm hay đi chơi đều lịch sự. Màu: Xanh rêu. Size: S, M, L, XL.','NAM',0x01,0x00,'Len dệt kim','Áo polo len dệt kim xanh rêu',399000,'ao-polo-len-det-kim-xanh-reu','2026-12-16 02:16:04.830131',0,2),
(19,260000,'Fashion Store','2026-12-16 02:16:04.839544','Áo polo thể thao phối viền – chất liệu polyester thoáng khí. Cổ bẻ đứng form, vải thoáng mát, mặc đi làm hay đi chơi đều lịch sự. Màu: Tím, Trắng phối xanh. Size: S, M, L, XL.','UNISEX',0x01,0x00,'Polyester thoáng khí','Áo polo thể thao phối viền',NULL,'ao-polo-the-thao-phoi-vien','2026-12-16 02:16:04.839552',0,2),
(20,550000,'Icon Denim','2026-12-16 02:16:04.849826','Quần tây Airflex co giãn – chất liệu airflex co giãn 4 chiều. Đường may chắc chắn, cạp có đỉa đeo thắt lưng, túi sâu tiện dụng. Phối được với áo thun, polo, sơ mi. Màu: Kem, Xanh đen. Size: 29, 30, 31, 32, 34.','NAM',0x01,0x01,'Airflex co giãn 4 chiều','Quần tây Airflex co giãn',490000,'quan-tay-airflex-co-gian','2026-12-16 02:16:04.849833',0,3),
(21,420000,'Icon Denim','2026-12-16 02:16:04.861209','Quần kaki slim fit – chất liệu kaki cotton. Đường may chắc chắn, cạp có đỉa đeo thắt lưng, túi sâu tiện dụng. Phối được với áo thun, polo, sơ mi. Màu: Nâu be, Xám be. Size: 29, 30, 31, 32, 34.','NAM',0x01,0x00,'Kaki cotton','Quần kaki slim fit',NULL,'quan-kaki-slim-fit','2026-12-16 02:16:04.861217',0,3),
(22,480000,'Icon Denim','2026-12-16 02:16:04.872845','Quần tây công sở xanh đen – chất liệu polyester pha rayon. Đường may chắc chắn, cạp có đỉa đeo thắt lưng, túi sâu tiện dụng. Phối được với áo thun, polo, sơ mi. Màu: Xanh đen. Size: 29, 30, 31, 32, 34.','NAM',0x01,0x00,'Polyester pha rayon','Quần tây công sở xanh đen',429000,'quan-tay-cong-so-xanh-den','2026-12-16 02:19:46.880827',1,3),
(23,460000,'Fashion Store','2026-12-16 02:16:04.881315','Quần âu ống suông đen – chất liệu tuyết mưa. Đường may chắc chắn, cạp có đỉa đeo thắt lưng, túi sâu tiện dụng. Phối được với áo thun, polo, sơ mi. Màu: Đen. Size: 29, 30, 31, 32, 34.','UNISEX',0x01,0x00,'Tuyết mưa','Quần âu ống suông đen',NULL,'quan-au-ong-suong-den','2026-12-16 02:16:04.881322',0,3),
(24,290000,'Fashion Store','2026-12-16 02:16:04.889269','Quần short kaki navy – chất liệu kaki cotton. Đường may chắc chắn, cạp có đỉa đeo thắt lưng, túi sâu tiện dụng. Phối được với áo thun, polo, sơ mi. Màu: Xanh navy. Size: 29, 30, 31, 32, 34.','NAM',0x01,0x00,'Kaki cotton','Quần short kaki navy',259000,'quan-short-kaki-navy','2026-12-16 02:16:04.889276',0,3),
(25,750000,'Icon Denim','2026-12-16 02:16:04.897015','Áo khoác denim Trucker – chất liệu denim 100% cotton. Chất denim dày dặn, khuy kim loại, hai túi ngực có nắp. Khoác ngoài áo thun là đủ phong cách. Màu: Trắng kem, Xanh nhạt. Size: S, M, L, XL.','NAM',0x01,0x01,'Denim 100% cotton','Áo khoác denim Trucker',650000,'ao-khoac-denim-trucker','2026-12-16 02:16:04.897019',0,4);
ALTER TABLE `products` ENABLE KEYS;
UNLOCK TABLES;
COMMIT;
SET AUTOCOMMIT=@OLD_AUTOCOMMIT;

--
-- Table structure for table `promotion_products`
--

DROP TABLE IF EXISTS `promotion_products`;
SET @saved_cs_client     = @@character_set_client;
SET character_set_client = utf8mb4;
CREATE TABLE `promotion_products` (
  `promotion_id` bigint(20) NOT NULL,
  `product_id` bigint(20) NOT NULL,
  KEY `FK9rm5m4rnoamh56kxetmoe1kk9` (`product_id`),
  KEY `FKkn7hllhf1o8jjrolro4rqmxt7` (`promotion_id`),
  CONSTRAINT `FK9rm5m4rnoamh56kxetmoe1kk9` FOREIGN KEY (`product_id`) REFERENCES `products` (`id`),
  CONSTRAINT `FKkn7hllhf1o8jjrolro4rqmxt7` FOREIGN KEY (`promotion_id`) REFERENCES `promotions` (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci;
SET character_set_client = @saved_cs_client;

--
-- Dumping data for table `promotion_products`
--

SET @OLD_AUTOCOMMIT=@@AUTOCOMMIT, @@AUTOCOMMIT=0;
LOCK TABLES `promotion_products` WRITE;
ALTER TABLE `promotion_products` DISABLE KEYS;
ALTER TABLE `promotion_products` ENABLE KEYS;
UNLOCK TABLES;
COMMIT;
SET AUTOCOMMIT=@OLD_AUTOCOMMIT;

--
-- Table structure for table `promotions`
--

DROP TABLE IF EXISTS `promotions`;
SET @saved_cs_client     = @@character_set_client;
SET character_set_client = utf8mb4;
CREATE TABLE `promotions` (
  `id` bigint(20) NOT NULL AUTO_INCREMENT,
  `code` varchar(255) NOT NULL,
  `created_at` datetime(6) DEFAULT NULL,
  `description` varchar(255) DEFAULT NULL,
  `discount_type` enum('PERCENTAGE','FIXED_AMOUNT') NOT NULL,
  `discount_value` decimal(12,2) NOT NULL,
  `end_date` datetime(6) NOT NULL,
  `is_active` bit(1) DEFAULT NULL,
  `max_discount` decimal(12,0) DEFAULT NULL,
  `min_order_amount` decimal(12,0) DEFAULT NULL,
  `name` varchar(255) NOT NULL,
  `start_date` datetime(6) NOT NULL,
  `usage_limit` int(11) DEFAULT NULL,
  `used_count` int(11) DEFAULT NULL,
  PRIMARY KEY (`id`),
  UNIQUE KEY `UK_jdho73ymbyu46p2hh562dk4kk` (`code`)
) ENGINE=InnoDB AUTO_INCREMENT=3 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci;
SET character_set_client = @saved_cs_client;

--
-- Dumping data for table `promotions`
--

SET @OLD_AUTOCOMMIT=@@AUTOCOMMIT, @@AUTOCOMMIT=0;
LOCK TABLES `promotions` WRITE;
ALTER TABLE `promotions` DISABLE KEYS;
INSERT INTO `promotions` VALUES
(1,'SALE10','2026-12-16 00:27:41.820957','Đơn từ 200.000đ','PERCENTAGE',10.00,'2027-02-14 00:27:41.000000',0x01,30000,200000,'Giảm 10% tối đa 30.000đ','2026-12-15 00:27:41.000000',100,1),
(2,'GIAM50K','2026-12-16 00:27:41.832637','Đơn từ 500.000đ','FIXED_AMOUNT',50000.00,'2027-02-14 00:27:41.000000',0x01,NULL,500000,'Giảm 50.000đ','2026-12-15 00:27:41.000000',50,0);
ALTER TABLE `promotions` ENABLE KEYS;
UNLOCK TABLES;
COMMIT;
SET AUTOCOMMIT=@OLD_AUTOCOMMIT;

--
-- Table structure for table `reviews`
--

DROP TABLE IF EXISTS `reviews`;
SET @saved_cs_client     = @@character_set_client;
SET character_set_client = utf8mb4;
CREATE TABLE `reviews` (
  `id` bigint(20) NOT NULL AUTO_INCREMENT,
  `comment` text DEFAULT NULL,
  `created_at` datetime(6) DEFAULT NULL,
  `is_approved` bit(1) DEFAULT NULL,
  `rating` int(11) NOT NULL,
  `product_id` bigint(20) NOT NULL,
  `user_id` bigint(20) NOT NULL,
  PRIMARY KEY (`id`),
  UNIQUE KEY `UK1nv3auyahyyy79hvtrcqgtfo9` (`product_id`,`user_id`),
  KEY `FKcgy7qjc1r99dp117y9en6lxye` (`user_id`),
  CONSTRAINT `FKcgy7qjc1r99dp117y9en6lxye` FOREIGN KEY (`user_id`) REFERENCES `users` (`id`),
  CONSTRAINT `FKpl51cejpw4gy5swfar8br9ngi` FOREIGN KEY (`product_id`) REFERENCES `products` (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci;
SET character_set_client = @saved_cs_client;

--
-- Dumping data for table `reviews`
--

SET @OLD_AUTOCOMMIT=@@AUTOCOMMIT, @@AUTOCOMMIT=0;
LOCK TABLES `reviews` WRITE;
ALTER TABLE `reviews` DISABLE KEYS;
ALTER TABLE `reviews` ENABLE KEYS;
UNLOCK TABLES;
COMMIT;
SET AUTOCOMMIT=@OLD_AUTOCOMMIT;

--
-- Table structure for table `store_settings`
--

DROP TABLE IF EXISTS `store_settings`;
SET @saved_cs_client     = @@character_set_client;
SET character_set_client = utf8mb4;
CREATE TABLE `store_settings` (
  `id` bigint(20) NOT NULL,
  `address` varchar(255) DEFAULT NULL,
  `copyright_text` varchar(255) DEFAULT NULL,
  `email` varchar(255) DEFAULT NULL,
  `facebook_link` varchar(255) DEFAULT NULL,
  `hotline` varchar(255) DEFAULT NULL,
  `instagram_link` varchar(255) DEFAULT NULL,
  `tiktok_link` varchar(255) DEFAULT NULL,
  `website_status` bit(1) NOT NULL,
  PRIMARY KEY (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci;
SET character_set_client = @saved_cs_client;

--
-- Dumping data for table `store_settings`
--

SET @OLD_AUTOCOMMIT=@@AUTOCOMMIT, @@AUTOCOMMIT=0;
LOCK TABLES `store_settings` WRITE;
ALTER TABLE `store_settings` DISABLE KEYS;
ALTER TABLE `store_settings` ENABLE KEYS;
UNLOCK TABLES;
COMMIT;
SET AUTOCOMMIT=@OLD_AUTOCOMMIT;

--
-- Table structure for table `users`
--

DROP TABLE IF EXISTS `users`;
SET @saved_cs_client     = @@character_set_client;
SET character_set_client = utf8mb4;
CREATE TABLE `users` (
  `id` bigint(20) NOT NULL AUTO_INCREMENT,
  `avatar_url` varchar(255) DEFAULT NULL,
  `balance` decimal(12,0) DEFAULT NULL,
  `created_at` datetime(6) DEFAULT NULL,
  `email` varchar(255) NOT NULL,
  `full_name` varchar(255) NOT NULL,
  `is_active` bit(1) DEFAULT NULL,
  `lock_reason` varchar(255) DEFAULT NULL,
  `password` varchar(255) NOT NULL,
  `phone` varchar(255) DEFAULT NULL,
  `role` enum('ADMIN','STAFF','CUSTOMER') NOT NULL,
  `updated_at` datetime(6) DEFAULT NULL,
  PRIMARY KEY (`id`),
  UNIQUE KEY `UK_6dotkott2kjsp8vw4d0m25fb7` (`email`)
) ENGINE=InnoDB AUTO_INCREMENT=4 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci;
SET character_set_client = @saved_cs_client;

--
-- Dumping data for table `users`
--

SET @OLD_AUTOCOMMIT=@@AUTOCOMMIT, @@AUTOCOMMIT=0;
LOCK TABLES `users` WRITE;
ALTER TABLE `users` DISABLE KEYS;
INSERT INTO `users` VALUES
(1,NULL,0,'2026-12-16 00:26:42.537161','admin@cuahang.com','Quản Trị Viên',0x01,NULL,'$2a$10$Mvt1mno928C94otsoF6Mg.sQ3KP0ZZlOfruR7nm2E5x1nE.rVpeWO','0901234567','ADMIN','2026-12-16 00:26:42.537182'),
(2,NULL,0,'2026-12-16 00:26:42.648185','staff@cuahang.com','Nhân Viên',0x01,NULL,'$2a$10$UPCt9zuo2xv.dWvS7.fkTOkA2iRpo90WJXbyHQJ6AO6uHRC7J6L.K','0909876543','STAFF','2026-12-16 00:26:42.648200'),
(3,NULL,0,'2026-12-16 00:26:42.741473','customer@gmail.com','Nguyễn Văn A',0x01,NULL,'$2a$10$ULpSFk1CPgl0281u8hvOuO1GUTrDK9M7lsc8Rh4ABc8GhOjo92.iK','0912345678','CUSTOMER','2026-12-16 00:26:42.741484');
ALTER TABLE `users` ENABLE KEYS;
UNLOCK TABLES;
COMMIT;
SET AUTOCOMMIT=@OLD_AUTOCOMMIT;

--
-- Table structure for table `wishlist_items`
--

DROP TABLE IF EXISTS `wishlist_items`;
SET @saved_cs_client     = @@character_set_client;
SET character_set_client = utf8mb4;
CREATE TABLE `wishlist_items` (
  `id` bigint(20) NOT NULL AUTO_INCREMENT,
  `created_at` datetime(6) DEFAULT NULL,
  `product_id` bigint(20) NOT NULL,
  `user_id` bigint(20) NOT NULL,
  PRIMARY KEY (`id`),
  UNIQUE KEY `UKtp53unkks741xiqi6m620i7mx` (`user_id`,`product_id`),
  KEY `FKqxj7lncd242b59fb78rqegyxj` (`product_id`),
  CONSTRAINT `FKmmj2k1i459yu449k3h1vx5abp` FOREIGN KEY (`user_id`) REFERENCES `users` (`id`),
  CONSTRAINT `FKqxj7lncd242b59fb78rqegyxj` FOREIGN KEY (`product_id`) REFERENCES `products` (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci;
SET character_set_client = @saved_cs_client;

--
-- Dumping data for table `wishlist_items`
--

SET @OLD_AUTOCOMMIT=@@AUTOCOMMIT, @@AUTOCOMMIT=0;
LOCK TABLES `wishlist_items` WRITE;
ALTER TABLE `wishlist_items` DISABLE KEYS;
ALTER TABLE `wishlist_items` ENABLE KEYS;
UNLOCK TABLES;
COMMIT;
SET AUTOCOMMIT=@OLD_AUTOCOMMIT;
SET TIME_ZONE=@OLD_TIME_ZONE;

SET SQL_MODE=@OLD_SQL_MODE;
SET FOREIGN_KEY_CHECKS=@OLD_FOREIGN_KEY_CHECKS;
SET UNIQUE_CHECKS=@OLD_UNIQUE_CHECKS;
SET CHARACTER_SET_CLIENT=@OLD_CHARACTER_SET_CLIENT;
SET CHARACTER_SET_RESULTS=@OLD_CHARACTER_SET_RESULTS;
SET COLLATION_CONNECTION=@OLD_COLLATION_CONNECTION;
/*M!100616 SET NOTE_VERBOSITY=@OLD_NOTE_VERBOSITY */;

-- Dump completed
