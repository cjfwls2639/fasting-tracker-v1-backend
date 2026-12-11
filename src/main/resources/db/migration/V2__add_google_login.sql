ALTER TABLE 'users'
    MODIFY COLUMN 'password' VARCHAR(255) NULL,
    ADD COLUMN 'google_sub' VARCHAR(255)
        CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_bin NULL,
    ADD UNIQUE KEY 'uk_users_google_sub' ('google_sub');