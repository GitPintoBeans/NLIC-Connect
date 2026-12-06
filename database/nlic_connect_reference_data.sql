-- MySQL dump 10.13  Distrib 8.0.44, for Win64 (x86_64)
--
-- Host: localhost    Database: nlic_connect
-- ------------------------------------------------------
-- Server version	8.0.44

/*!40101 SET @OLD_CHARACTER_SET_CLIENT=@@CHARACTER_SET_CLIENT */;
/*!40101 SET @OLD_CHARACTER_SET_RESULTS=@@CHARACTER_SET_RESULTS */;
/*!40101 SET @OLD_COLLATION_CONNECTION=@@COLLATION_CONNECTION */;
/*!50503 SET NAMES utf8mb4 */;
/*!40103 SET @OLD_TIME_ZONE=@@TIME_ZONE */;
/*!40103 SET TIME_ZONE='+00:00' */;
/*!40014 SET @OLD_UNIQUE_CHECKS=@@UNIQUE_CHECKS, UNIQUE_CHECKS=0 */;
/*!40014 SET @OLD_FOREIGN_KEY_CHECKS=@@FOREIGN_KEY_CHECKS, FOREIGN_KEY_CHECKS=0 */;
/*!40101 SET @OLD_SQL_MODE=@@SQL_MODE, SQL_MODE='NO_AUTO_VALUE_ON_ZERO' */;
/*!40111 SET @OLD_SQL_NOTES=@@SQL_NOTES, SQL_NOTES=0 */;

--
-- Dumping data for table `roles`
--

INSERT INTO `roles` (`role_id`, `role_name`, `description`, `is_active`) VALUES (1,'ADMIN','Administrator with full system management access',1);
INSERT INTO `roles` (`role_id`, `role_name`, `description`, `is_active`) VALUES (2,'LEADER','Church leader with ministry management access',1);
INSERT INTO `roles` (`role_id`, `role_name`, `description`, `is_active`) VALUES (3,'MEMBER','Registered church member with standard application access',1);

--
-- Dumping data for table `new_life_path_steps`
--

INSERT INTO `new_life_path_steps` (`step_id`, `title`, `description`, `step_order`, `category`, `is_active`, `created_at`, `updated_at`) VALUES (1,'Know God','Begin your New Life Path by developing a personal relationship with God through faith, prayer, worship, and His Word.',1,'FOUNDATION',1,'2026-09-27 02:50:24','2026-09-27 02:50:24');
INSERT INTO `new_life_path_steps` (`step_id`, `title`, `description`, `step_order`, `category`, `is_active`, `created_at`, `updated_at`) VALUES (2,'Find Freedom','Grow through biblical community, prayer, and meaningful relationships that encourage spiritual freedom and personal growth.',2,'GROWTH',1,'2026-09-27 02:50:24','2026-09-27 02:50:24');
INSERT INTO `new_life_path_steps` (`step_id`, `title`, `description`, `step_order`, `category`, `is_active`, `created_at`, `updated_at`) VALUES (3,'Discover Purpose','Discover your God-given gifts, strengths, and calling and learn how they can be used to serve others.',3,'PURPOSE',1,'2026-09-27 02:50:24','2026-09-27 02:50:24');
INSERT INTO `new_life_path_steps` (`step_id`, `title`, `description`, `step_order`, `category`, `is_active`, `created_at`, `updated_at`) VALUES (4,'Make a Difference','Put your faith and gifts into action by serving the church, the community, and others through meaningful ministry.',4,'SERVICE',1,'2026-09-27 02:50:24','2026-09-27 02:50:24');
/*!40103 SET TIME_ZONE=@OLD_TIME_ZONE */;

/*!40101 SET SQL_MODE=@OLD_SQL_MODE */;
/*!40014 SET FOREIGN_KEY_CHECKS=@OLD_FOREIGN_KEY_CHECKS */;
/*!40014 SET UNIQUE_CHECKS=@OLD_UNIQUE_CHECKS */;
/*!40101 SET CHARACTER_SET_CLIENT=@OLD_CHARACTER_SET_CLIENT */;
/*!40101 SET CHARACTER_SET_RESULTS=@OLD_CHARACTER_SET_RESULTS */;
/*!40101 SET COLLATION_CONNECTION=@OLD_COLLATION_CONNECTION */;
/*!40111 SET SQL_NOTES=@OLD_SQL_NOTES */;

-- Dump completed on 2026-12-06 16:28:15
