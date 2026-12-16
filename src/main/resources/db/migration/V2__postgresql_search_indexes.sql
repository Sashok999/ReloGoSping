-- PostgreSQL trigram indexes support the substring search used by the REST API.
CREATE EXTENSION IF NOT EXISTS pg_trgm;
CREATE INDEX idx_orders_search_number ON moving_orders(LOWER(order_number));
CREATE INDEX idx_clients_name ON clients(LOWER(name));
CREATE INDEX idx_orders_search_address_from ON moving_orders USING gin (LOWER(start_address) gin_trgm_ops);
CREATE INDEX idx_orders_search_address_to ON moving_orders USING gin (LOWER(end_address) gin_trgm_ops);
CREATE INDEX idx_orders_search_description ON moving_orders USING gin (LOWER(description) gin_trgm_ops);
CREATE INDEX idx_orders_search_number_trgm ON moving_orders USING gin (LOWER(order_number) gin_trgm_ops);
CREATE INDEX idx_clients_name_trgm ON clients USING gin (LOWER(name) gin_trgm_ops);
