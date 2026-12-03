-- Request context is transaction-local and is set by RlsIdentityFilter.
CREATE OR REPLACE FUNCTION app_rls_user_id()
RETURNS BIGINT
LANGUAGE SQL STABLE
AS $$
    SELECT NULLIF(current_setting('app.user_id', true), '')::BIGINT
$$;

CREATE OR REPLACE FUNCTION app_rls_is_admin()
RETURNS BOOLEAN
LANGUAGE SQL STABLE
AS $$
    SELECT COALESCE(NULLIF(current_setting('app.is_admin', true), '')::BOOLEAN, FALSE)
$$;

CREATE OR REPLACE FUNCTION app_rls_auth_flow()
RETURNS BOOLEAN
LANGUAGE SQL STABLE
AS $$
    SELECT COALESCE(NULLIF(current_setting('app.auth_flow', true), '')::BOOLEAN, FALSE)
$$;

DO $$
DECLARE
    table_name TEXT;
    app_tables TEXT[] := ARRAY[
        'users', 'user_sessions', 'password_reset_tokens', 'user_download',
        'notificacao', 'comentario', 'comentario_like', 'inscritos',
        'actividade_favorito', 'admin_audit_log', 'vistos', 'acessos',
        'newlester', 'actividade', 'artigo', 'midia', 'file',
        'programacao_actividade', 'config_actividade_tipo', 'configuracao',
        'home_carousel', 'info', 'sobre', 'salvacao'
    ];
BEGIN
    FOREACH table_name IN ARRAY app_tables LOOP
        IF to_regclass(format('public.%I', table_name)) IS NOT NULL THEN
            EXECUTE format('ALTER TABLE public.%I ENABLE ROW LEVEL SECURITY', table_name);
            EXECUTE format('ALTER TABLE public.%I FORCE ROW LEVEL SECURITY', table_name);
            EXECUTE format(
                'CREATE POLICY %I ON public.%I FOR ALL USING (app_rls_is_admin()) WITH CHECK (app_rls_is_admin())',
                table_name || '_rls_admin', table_name);
        END IF;
    END LOOP;
END $$;

-- Publicly visible content; writes remain restricted to administrators.
DO $$
DECLARE table_name TEXT;
BEGIN
    FOREACH table_name IN ARRAY ARRAY[
        'actividade', 'artigo', 'midia', 'file', 'programacao_actividade',
        'config_actividade_tipo', 'home_carousel', 'info', 'sobre', 'salvacao'
    ] LOOP
        IF to_regclass(format('public.%I', table_name)) IS NOT NULL THEN
            EXECUTE format('CREATE POLICY %I ON public.%I FOR SELECT USING (true)', table_name || '_rls_public_read', table_name);
        END IF;
    END LOOP;
END $$;

-- User-owned records.
CREATE POLICY users_rls_self ON users FOR SELECT
    USING (id = app_rls_user_id() OR app_rls_auth_flow());
CREATE POLICY users_rls_self_update ON users FOR UPDATE
    USING (id = app_rls_user_id() OR app_rls_auth_flow())
    WITH CHECK (id = app_rls_user_id() OR app_rls_auth_flow());
CREATE POLICY users_rls_registration ON users FOR INSERT
    WITH CHECK (app_rls_auth_flow());

CREATE OR REPLACE FUNCTION app_rls_guard_user_update()
RETURNS TRIGGER
LANGUAGE plpgsql
AS $$
BEGIN
    IF NOT app_rls_is_admin() AND NOT app_rls_auth_flow() AND (
        NEW.roles IS DISTINCT FROM OLD.roles OR
        NEW.status IS DISTINCT FROM OLD.status OR
        NEW.password IS DISTINCT FROM OLD.password OR
        NEW.motivo_bloqueio IS DISTINCT FROM OLD.motivo_bloqueio OR
        NEW.data_aprovacao IS DISTINCT FROM OLD.data_aprovacao OR
        NEW.aprovado_por IS DISTINCT FROM OLD.aprovado_por
    ) THEN
        RAISE EXCEPTION 'alteração de campos protegidos do utilizador não autorizada';
    END IF;
    RETURN NEW;
END;
$$;

CREATE TRIGGER users_rls_guard_update
    BEFORE UPDATE ON users
    FOR EACH ROW EXECUTE FUNCTION app_rls_guard_user_update();

CREATE POLICY user_sessions_rls_self ON user_sessions FOR ALL
    USING (user_id = app_rls_user_id() OR app_rls_auth_flow())
    WITH CHECK (user_id = app_rls_user_id() OR app_rls_auth_flow());
CREATE POLICY password_reset_tokens_rls_auth ON password_reset_tokens FOR ALL
    USING (app_rls_auth_flow()) WITH CHECK (app_rls_auth_flow());
CREATE POLICY user_download_rls_self ON user_download FOR ALL
    USING (user_id = app_rls_user_id()) WITH CHECK (user_id = app_rls_user_id());
CREATE POLICY notificacao_rls_self ON notificacao FOR ALL
    USING (user_id = app_rls_user_id()) WITH CHECK (user_id = app_rls_user_id());
CREATE POLICY actividade_favorito_rls_self ON actividade_favorito FOR ALL
    USING (user_id = app_rls_user_id()) WITH CHECK (user_id = app_rls_user_id());
CREATE POLICY comentario_like_rls_self ON comentario_like FOR ALL
    USING (user_id = app_rls_user_id()) WITH CHECK (user_id = app_rls_user_id());
CREATE POLICY comentario_rls_public_read ON comentario FOR SELECT
    USING (status = 'ATIVO' OR user_id = app_rls_user_id());
CREATE POLICY comentario_rls_self_insert ON comentario FOR INSERT
    WITH CHECK (user_id = app_rls_user_id());
CREATE POLICY comentario_rls_self_update ON comentario FOR UPDATE
    USING (user_id = app_rls_user_id()) WITH CHECK (user_id = app_rls_user_id());
CREATE POLICY inscritos_rls_self ON inscritos FOR SELECT
    USING (user_id = app_rls_user_id());
CREATE POLICY inscritos_rls_public_insert ON inscritos FOR INSERT
    WITH CHECK (user_id IS NULL OR user_id = app_rls_user_id());

-- Anonymous endpoints only need to submit signup/analytics data.
CREATE POLICY newlester_rls_public_insert ON newlester FOR INSERT WITH CHECK (true);
CREATE POLICY vistos_rls_public_insert ON vistos FOR INSERT WITH CHECK (true);
CREATE POLICY acessos_rls_public_insert ON acessos FOR INSERT WITH CHECK (true);

-- Fail closed for DB roles that are not administrators. Keep owner bypass disabled.
