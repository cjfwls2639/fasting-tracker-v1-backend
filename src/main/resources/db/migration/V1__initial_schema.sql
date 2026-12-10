CREATE TABLE `users` (
                         `id` bigint NOT NULL AUTO_INCREMENT,
                         `email` varchar(255) NOT NULL,
                         `nickname` varchar(255) NOT NULL,
                         `password` varchar(255) NOT NULL,
                         PRIMARY KEY (`id`),
                         UNIQUE KEY `UK6dotkott2kjsp8vw4d0m25fb7` (`email`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE `fasting_session` (
                                   `id` bigint NOT NULL AUTO_INCREMENT,
                                   `end_time` datetime(6) DEFAULT NULL,
                                   `start_time` datetime(6) NOT NULL,
                                   `user_id` bigint NOT NULL,
                                   PRIMARY KEY (`id`),
                                   KEY `FK2ibbahbjfbgx8ti18us6gfdl6` (`user_id`),
                                   CONSTRAINT `FK2ibbahbjfbgx8ti18us6gfdl6` FOREIGN KEY (`user_id`) REFERENCES `users` (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE `meal` (
                        `id` bigint NOT NULL AUTO_INCREMENT,
                        `ended_at` datetime(6) DEFAULT NULL,
                        `meal_type` enum('BREAKFAST','DINNER','LUNCH','OTHER','SNACK') DEFAULT NULL,
                        `memo` varchar(255) DEFAULT NULL,
                        `menu` varchar(255) DEFAULT NULL,
                        `user_id` bigint NOT NULL,
                        PRIMARY KEY (`id`),
                        KEY `FK9t9sjb13rhel3nw6uqk9jd0c7` (`user_id`),
                        CONSTRAINT `FK9t9sjb13rhel3nw6uqk9jd0c7` FOREIGN KEY (`user_id`) REFERENCES `users` (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
