CREATE TABLE users (
                       id            UUID PRIMARY KEY DEFAULT gen_random_uuid(),
                       first_name    VARCHAR(100) NOT NULL,
                       last_name     VARCHAR(100),
                       email         VARCHAR(254) NOT NULL,
                       password_hash VARCHAR(100) NOT NULL,
                       created_at    TIMESTAMPTZ  NOT NULL DEFAULT now()
);

CREATE UNIQUE INDEX ux_users_email ON users (lower(email));

CREATE TABLE api_tokens (
                            id           UUID PRIMARY KEY DEFAULT gen_random_uuid(),
                            user_id      UUID        NOT NULL REFERENCES users (id) ON DELETE CASCADE,
                            token_hash   VARCHAR(64) NOT NULL UNIQUE,
                            last_used_at TIMESTAMPTZ
);

CREATE INDEX ix_api_tokens_user ON api_tokens (user_id);