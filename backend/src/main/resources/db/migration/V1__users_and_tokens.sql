
CREATE TYPE account_status AS ENUM (
    'PENDING',
    'ACTIVE',
    'SUSPENDED',
    'BLOCKED'
);

CREATE TABLE users (
                       id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
                       first_name VARCHAR(100),
                       last_name VARCHAR(100),
                       email VARCHAR(254) NOT NULL,
                       password_hash VARCHAR(100),
                       is_verified BOOLEAN NOT NULL DEFAULT FALSE,
                       status account_status NOT NULL DEFAULT 'PENDING',
                       created_at TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE UNIQUE INDEX ux_users_email ON users (LOWER(email));

CREATE TABLE api_tokens (
                            id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
                            user_id UUID NOT NULL REFERENCES users(id) ON DELETE CASCADE,
                            token_hash VARCHAR(64) NOT NULL UNIQUE,
                            last_used_at TIMESTAMPTZ
);

CREATE INDEX ix_api_tokens_user ON api_tokens(user_id);

CREATE TABLE verification_tokens (
                                     id BIGSERIAL PRIMARY KEY,
                                     user_id UUID NOT NULL UNIQUE,
                                     token_hash VARCHAR(64) NOT NULL UNIQUE,
                                     expires_at TIMESTAMPTZ NOT NULL,
                                     created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),

                                     CONSTRAINT fk_verification_tokens_user
                                         FOREIGN KEY (user_id)
                                             REFERENCES users(id)
                                             ON DELETE CASCADE
);

CREATE INDEX idx_tokens_expires_at
    ON verification_tokens(expires_at);
