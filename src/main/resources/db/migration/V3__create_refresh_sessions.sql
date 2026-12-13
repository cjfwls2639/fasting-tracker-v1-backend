CREATE TABLE `refresh_sessions` (
                                    `id` BIGINT NOT NULL AUTO_INCREMENT,
                                    `user_id` BIGINT NOT NULL,
                                    `expires_at` DATETIME(6) NOT NULL,
                                    `revoked_at` DATETIME(6) DEFAULT NULL,
                                    PRIMARY KEY (`id`),
                                    KEY `idx_refresh_sessions_user_id` (`user_id`),
                                    CONSTRAINT `fk_refresh_sessions_user`
                                        FOREIGN KEY (`user_id`) REFERENCES `users` (`id`) ON DELETE CASCADE
) ENGINE=InnoDB;

CREATE TABLE `refresh_tokens` (
                                  `id` BIGINT NOT NULL AUTO_INCREMENT,
                                  `session_id` BIGINT NOT NULL,
                                  `token_hash` VARCHAR(64) CHARACTER SET ascii COLLATE ascii_bin NOT NULL,
                                  `used_at` DATETIME(6) DEFAULT NULL,
                                  PRIMARY KEY (`id`),
                                  UNIQUE KEY `uk_refresh_tokens_hash` (`token_hash`),
                                  KEY `idx_refresh_tokens_session_id` (`session_id`),
                                  CONSTRAINT `fk_refresh_tokens_session`
                                      FOREIGN KEY (`session_id`) REFERENCES `refresh_sessions` (`id`) ON DELETE CASCADE
) ENGINE=InnoDB;