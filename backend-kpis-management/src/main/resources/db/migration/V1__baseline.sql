-- Línea base: esquema de producción tal cual estaba al introducir Flyway (sin datos).
-- En producción NO se ejecuta (baseline-on-migrate con baseline-version=1); sirve para BDs nuevas.

CREATE TABLE `advisers` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `active` bit(1) DEFAULT NULL,
  `lastname` varchar(255) NOT NULL,
  `name` varchar(255) NOT NULL,
  `upt` double DEFAULT NULL,
  `rest_day` tinyint(1) DEFAULT NULL,
  `team_role` varchar(50) NOT NULL DEFAULT 'ADVISER',
  `schedule_order` int DEFAULT NULL,
  PRIMARY KEY (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE `sales` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `amount` double NOT NULL,
  `sale_date` date NOT NULL,
  `adviser_id` bigint NOT NULL,
  PRIMARY KEY (`id`),
  KEY `FKrj17d50l0yadalvbf2tlsmcbp` (`adviser_id`),
  CONSTRAINT `FKrj17d50l0yadalvbf2tlsmcbp` FOREIGN KEY (`adviser_id`) REFERENCES `advisers` (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE `monthly_goal` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `goal_value` double NOT NULL,
  `month` int NOT NULL,
  `year` int NOT NULL,
  `adviser_id` bigint NOT NULL,
  PRIMARY KEY (`id`),
  KEY `FK2iu88y6b3anm6w2158uu0g9os` (`adviser_id`),
  CONSTRAINT `FK2iu88y6b3anm6w2158uu0g9os` FOREIGN KEY (`adviser_id`) REFERENCES `advisers` (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE `monthly_summary` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `goal` double NOT NULL,
  `month` int NOT NULL,
  `total_sales` double NOT NULL,
  `year` int NOT NULL,
  `adviser_id` bigint NOT NULL,
  PRIMARY KEY (`id`),
  KEY `FK462xm28xmo01dc9bnx525o2bc` (`adviser_id`),
  CONSTRAINT `FK462xm28xmo01dc9bnx525o2bc` FOREIGN KEY (`adviser_id`) REFERENCES `advisers` (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE `budget_template` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `month` int NOT NULL,
  `total_budget` double NOT NULL,
  `uploaded_at` datetime(6) NOT NULL,
  `year` int NOT NULL,
  PRIMARY KEY (`id`),
  UNIQUE KEY `UKjc06d59bknh6qxvryypcbn399` (`year`,`month`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE `daily_budget_distribution` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `adviser_count` int NOT NULL,
  `daily_amount` double NOT NULL,
  `date` date NOT NULL,
  `goal_per_adviser` double NOT NULL,
  `manual_override` bit(1) NOT NULL,
  `weight_percentage` double NOT NULL,
  `budget_template_id` bigint NOT NULL,
  PRIMARY KEY (`id`),
  UNIQUE KEY `UKqddu0yv7aqcjupwfus2odd53h` (`budget_template_id`,`date`),
  CONSTRAINT `FK2avayyefc77ood6upy4jt8a6s` FOREIGN KEY (`budget_template_id`) REFERENCES `budget_template` (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE `adviser_daily_exclusion` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `date` date NOT NULL,
  `adviser_id` bigint NOT NULL,
  PRIMARY KEY (`id`),
  UNIQUE KEY `UK3lvtjv6c77s09twg0vq3aoq24` (`adviser_id`,`date`),
  CONSTRAINT `FKkxti5psd7kkgjmqlds762uecv` FOREIGN KEY (`adviser_id`) REFERENCES `advisers` (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE `adviser_sales_report` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `gross_sales` double NOT NULL,
  `invoice_count` int NOT NULL,
  `month` int NOT NULL,
  `net_sales` double NOT NULL,
  `units_sold` int NOT NULL,
  `upt` double NOT NULL,
  `year` int NOT NULL,
  `adviser_id` bigint NOT NULL,
  `star_product_sku` varchar(255) DEFAULT NULL,
  `star_product_qty` int DEFAULT NULL,
  PRIMARY KEY (`id`),
  UNIQUE KEY `UKn47tbcbeu29h0q0s6rqudavm3` (`adviser_id`,`year`,`month`),
  CONSTRAINT `FKm666nv7qudmwhdfex02schh4n` FOREIGN KEY (`adviser_id`) REFERENCES `advisers` (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE `store_metrics` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `month` int NOT NULL,
  `paf` double NOT NULL,
  `percentage_paf` double DEFAULT NULL,
  `percentage_pr` double DEFAULT NULL,
  `year` int NOT NULL,
  PRIMARY KEY (`id`),
  UNIQUE KEY `UKfpe3fjsmkahom1rowb06wbb4m` (`year`,`month`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE `weekly_sales_comparison` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `created_at` datetime(6) NOT NULL,
  `current_week_sales` double DEFAULT NULL,
  `growth_percentage` double DEFAULT NULL,
  `month` int NOT NULL,
  `previous_week_sales` double DEFAULT NULL,
  `week_number` int NOT NULL,
  `year` int NOT NULL,
  `adviser_id` bigint NOT NULL,
  PRIMARY KEY (`id`),
  KEY `FK5twc1he66g1dqe4aurpjx6nho` (`adviser_id`),
  CONSTRAINT `FK5twc1he66g1dqe4aurpjx6nho` FOREIGN KEY (`adviser_id`) REFERENCES `advisers` (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE `weekly_top_product` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `qty` int NOT NULL,
  `sku` varchar(255) NOT NULL,
  `week_number` int NOT NULL,
  `year` int NOT NULL,
  PRIMARY KEY (`id`),
  UNIQUE KEY `UKoh0tcxewpakunbdoqg4hksq82` (`year`,`week_number`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE `users` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `active` bit(1) NOT NULL,
  `email` varchar(255) NOT NULL,
  `password` varchar(255) NOT NULL,
  `username` varchar(255) NOT NULL,
  PRIMARY KEY (`id`),
  UNIQUE KEY `UK6dotkott2kjsp8vw4d0m25fb7` (`email`),
  UNIQUE KEY `UKr43af9ap4edm43mmtq01oddj6` (`username`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE `roles` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `name` enum('ROLE_ADMIN','ROLE_MANAGER','ROLE_USER') NOT NULL,
  PRIMARY KEY (`id`),
  UNIQUE KEY `UKofx66keruapi6vyqpv6f2or37` (`name`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE `user_roles` (
  `user_id` bigint NOT NULL,
  `role_id` bigint NOT NULL,
  PRIMARY KEY (`user_id`,`role_id`),
  KEY `FKh8ciramu9cc9q3qcqiv4ue8a6` (`role_id`),
  CONSTRAINT `FKh8ciramu9cc9q3qcqiv4ue8a6` FOREIGN KEY (`role_id`) REFERENCES `roles` (`id`),
  CONSTRAINT `FKhfh9dx7w3ubf1co1vdev94g3f` FOREIGN KEY (`user_id`) REFERENCES `users` (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE `weekly_schedule` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `created_at` datetime(6) NOT NULL,
  `status` varchar(10) NOT NULL,
  `week_end` date NOT NULL,
  `week_start` date NOT NULL,
  PRIMARY KEY (`id`),
  UNIQUE KEY `UKfw7kekwcx9u0axygbc6qcbnq` (`week_start`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE `schedule_slot` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `day_of_week` int NOT NULL,
  `end_time` time(6) DEFAULT NULL,
  `is_rest_day` bit(1) NOT NULL,
  `notes` varchar(255) DEFAULT NULL,
  `shift_template_id` bigint DEFAULT NULL,
  `start_time` time(6) DEFAULT NULL,
  `adviser_id` bigint NOT NULL,
  `schedule_id` bigint NOT NULL,
  PRIMARY KEY (`id`),
  UNIQUE KEY `UKi4h5w2tb65l9e50ug1wblxo2o` (`schedule_id`,`adviser_id`,`day_of_week`),
  KEY `FK5ybyo55jrvu0td4m4crahahi2` (`adviser_id`),
  CONSTRAINT `FK5ybyo55jrvu0td4m4crahahi2` FOREIGN KEY (`adviser_id`) REFERENCES `advisers` (`id`),
  CONSTRAINT `FK5ywhhmgfmera4r1w4rsma8hdi` FOREIGN KEY (`schedule_id`) REFERENCES `weekly_schedule` (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE `shift_templates` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `active` bit(1) NOT NULL,
  `color` varchar(255) NOT NULL,
  `end_time` varchar(255) DEFAULT NULL,
  `has_lunch` bit(1) NOT NULL,
  `is_rest` bit(1) NOT NULL,
  `name` varchar(255) NOT NULL,
  `sort_order` int DEFAULT NULL,
  `start_time` varchar(255) DEFAULT NULL,
  PRIMARY KEY (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE `schedule_config` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `advisers_per_shift` int NOT NULL,
  `closing_shift_start` time(6) NOT NULL,
  `default_closing_start` time(6) NOT NULL,
  `default_opening_end` time(6) NOT NULL,
  `lunch_minutes` int NOT NULL,
  `min_openings_per_adviser` int NOT NULL,
  `opening_shift_end` time(6) NOT NULL,
  `store_close_time` time(6) NOT NULL,
  `store_open_time` time(6) NOT NULL,
  PRIMARY KEY (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE `generation_rules` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `advisers_per_day` int NOT NULL,
  `auxiliaries_per_day` int NOT NULL,
  `sort_order` int NOT NULL,
  `shift_template_id` bigint NOT NULL,
  PRIMARY KEY (`id`),
  KEY `FKb1hdnfqcgwdahjd7d9vwv0b7p` (`shift_template_id`),
  CONSTRAINT `FKb1hdnfqcgwdahjd7d9vwv0b7p` FOREIGN KEY (`shift_template_id`) REFERENCES `shift_templates` (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
