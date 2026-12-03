-- The API runtime role needs DML access to application and Quartz tables.
-- Flyway runs this as the owner/migration role; the backend role remains non-owner.
GRANT USAGE ON SCHEMA public TO authenticated_backend;
GRANT SELECT, INSERT, UPDATE, DELETE ON ALL TABLES IN SCHEMA public TO authenticated_backend;
GRANT USAGE, SELECT, UPDATE ON ALL SEQUENCES IN SCHEMA public TO authenticated_backend;

-- Preserve the same access for tables and sequences created by future migrations.
ALTER DEFAULT PRIVILEGES IN SCHEMA public
    GRANT SELECT, INSERT, UPDATE, DELETE ON TABLES TO authenticated_backend;
ALTER DEFAULT PRIVILEGES IN SCHEMA public
    GRANT USAGE, SELECT, UPDATE ON SEQUENCES TO authenticated_backend;
