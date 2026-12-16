CREATE TABLE user_accounts (
 id UUID PRIMARY KEY, version BIGINT NOT NULL, created_at TIMESTAMP WITH TIME ZONE NOT NULL, updated_at TIMESTAMP WITH TIME ZONE NOT NULL,
 email VARCHAR(254) NOT NULL UNIQUE, name VARCHAR(150) NOT NULL, password_hash VARCHAR(100) NOT NULL, active BOOLEAN NOT NULL, must_change_password BOOLEAN NOT NULL,
 failed_attempts INTEGER NOT NULL DEFAULT 0, locked_until TIMESTAMP WITH TIME ZONE
);
CREATE TABLE user_roles (
 user_id UUID NOT NULL REFERENCES user_accounts(id),role VARCHAR(20) NOT NULL CHECK(role IN ('VIEWER','EDITOR','ADMIN')), PRIMARY KEY(user_id,role)
);
CREATE TABLE refresh_sessions (
 id UUID PRIMARY KEY,user_id UUID NOT NULL REFERENCES user_accounts(id), token_hash VARCHAR(64) NOT NULL UNIQUE,expires_at TIMESTAMP WITH TIME ZONE NOT NULL,revoked BOOLEAN NOT NULL, version BIGINT NOT NULL DEFAULT 0
);
CREATE INDEX idx_refresh_user ON refresh_sessions(user_id);
CREATE INDEX idx_refresh_expiry ON refresh_sessions(expires_at);
