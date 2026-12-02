CREATE TABLE auth_users (
                            id            UUID         PRIMARY KEY,
                            first_name    VARCHAR(80)  NOT NULL,
                            last_name     VARCHAR(80)  NOT NULL,
                            email         VARCHAR(160) NOT NULL,
                            password_hash VARCHAR(255) NOT NULL,
                            role          VARCHAR(40)  NOT NULL,
                            status        VARCHAR(40)  NOT NULL,
                            created_at    TIMESTAMPTZ  NOT NULL,
                            CONSTRAINT uk_auth_users_email UNIQUE (email)
);