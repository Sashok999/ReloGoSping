CREATE TABLE clients (
 id UUID PRIMARY KEY, version BIGINT NOT NULL, created_at TIMESTAMP WITH TIME ZONE NOT NULL, updated_at TIMESTAMP WITH TIME ZONE NOT NULL,
 name VARCHAR(150) NOT NULL, phone VARCHAR(30) NOT NULL, email VARCHAR(254), enabled BOOLEAN NOT NULL
);
CREATE TABLE employees (
 id UUID PRIMARY KEY, version BIGINT NOT NULL, created_at TIMESTAMP WITH TIME ZONE NOT NULL, updated_at TIMESTAMP WITH TIME ZONE NOT NULL,
 full_name VARCHAR(150) NOT NULL, phone VARCHAR(30) NOT NULL, role VARCHAR(30) NOT NULL CHECK(role IN ('LOADER','DRIVER','FOREMAN','MANAGER')),
 salary INTEGER NOT NULL CHECK(salary>=0), enabled BOOLEAN NOT NULL
);
CREATE TABLE user_accounts (
 id UUID PRIMARY KEY, version BIGINT NOT NULL, created_at TIMESTAMP WITH TIME ZONE NOT NULL, updated_at TIMESTAMP WITH TIME ZONE NOT NULL,
 email VARCHAR(254) NOT NULL UNIQUE, name VARCHAR(150) NOT NULL, password_hash VARCHAR(100) NOT NULL, active BOOLEAN NOT NULL, must_change_password BOOLEAN NOT NULL
);
CREATE TABLE user_roles (
 user_id UUID NOT NULL REFERENCES user_accounts(id),role VARCHAR(20) NOT NULL CHECK(role IN ('VIEWER','EDITOR','ADMIN')), PRIMARY KEY(user_id,role)
);
CREATE TABLE refresh_sessions (
 id UUID PRIMARY KEY,user_id UUID NOT NULL REFERENCES user_accounts(id), token_hash VARCHAR(64) NOT NULL UNIQUE,expires_at TIMESTAMP WITH TIME ZONE NOT NULL,revoked BOOLEAN NOT NULL
);
CREATE INDEX idx_refresh_user ON refresh_sessions(user_id);
CREATE INDEX idx_refresh_expiry ON refresh_sessions(expires_at);
CREATE TABLE moving_orders (
 id UUID PRIMARY KEY, version BIGINT NOT NULL, created_at TIMESTAMP WITH TIME ZONE NOT NULL, updated_at TIMESTAMP WITH TIME ZONE NOT NULL,
 order_number VARCHAR(64) NOT NULL UNIQUE,client_id UUID NOT NULL REFERENCES clients(id),foreman_id UUID NOT NULL REFERENCES employees(id),
 start_address VARCHAR(500) NOT NULL,end_address VARCHAR(500) NOT NULL,description VARCHAR(2000) NOT NULL,
 mass INTEGER NOT NULL CHECK(mass BETWEEN 1 AND 100000),fragile BOOLEAN NOT NULL,
 status VARCHAR(30) NOT NULL CHECK(status IN ('IN_PROCESSING','IN_PROGRESS','FINISHED')),
 complexity VARCHAR(30) NOT NULL CHECK(complexity IN ('LOW','MEDIUM','HIGH')),archived BOOLEAN NOT NULL
);
CREATE INDEX idx_orders_client ON moving_orders(client_id);
CREATE INDEX idx_orders_foreman ON moving_orders(foreman_id);
CREATE INDEX idx_orders_status ON moving_orders(status);
CREATE INDEX idx_orders_complexity ON moving_orders(complexity);
CREATE INDEX idx_orders_archived_created ON moving_orders(archived,created_at);
CREATE INDEX idx_orders_mass ON moving_orders(mass);
CREATE INDEX idx_orders_fragile ON moving_orders(fragile);
CREATE TABLE moving_order_tag (
 order_id UUID NOT NULL REFERENCES moving_orders(id) ON DELETE CASCADE,tag VARCHAR(40) NOT NULL,PRIMARY KEY(order_id,tag)
);
CREATE INDEX idx_order_tag ON moving_order_tag(tag);
CREATE TABLE order_notes (
 id UUID PRIMARY KEY, version BIGINT NOT NULL, created_at TIMESTAMP WITH TIME ZONE NOT NULL, updated_at TIMESTAMP WITH TIME ZONE NOT NULL,
 order_id UUID NOT NULL REFERENCES moving_orders(id) ON DELETE CASCADE,author_id UUID NOT NULL REFERENCES user_accounts(id),text VARCHAR(4000) NOT NULL,pinned BOOLEAN NOT NULL
);
CREATE INDEX idx_notes_order ON order_notes(order_id,created_at);
CREATE TABLE audit_events (
 id UUID PRIMARY KEY,occurred_at TIMESTAMP WITH TIME ZONE NOT NULL,actor VARCHAR(254) NOT NULL,event_type VARCHAR(50) NOT NULL,
 entity_type VARCHAR(50) NOT NULL,entity_id UUID,description VARCHAR(500) NOT NULL,correlation_id VARCHAR(64) NOT NULL
);
CREATE INDEX idx_audit_time ON audit_events(occurred_at);
CREATE INDEX idx_audit_actor ON audit_events(actor);
CREATE INDEX idx_audit_correlation ON audit_events(correlation_id);
