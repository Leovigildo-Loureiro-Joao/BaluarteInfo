-- Authenticated users may record their own audit event; only admins may read/manage the log.
CREATE POLICY admin_audit_log_self_insert ON admin_audit_log FOR INSERT
    WITH CHECK (user_id = app_rls_user_id());
