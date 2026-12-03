-- Snapshot of the complete schema after V4, used only for a genuinely empty database.
-- Existing installations keep using V1..V4 and ignore this baseline migration.

CREATE TABLE users (
    id BIGSERIAL PRIMARY KEY,
    nome VARCHAR(255), email VARCHAR(255) UNIQUE, google_subject VARCHAR(255) UNIQUE,
    password VARCHAR(255), img VARCHAR(255), roles VARCHAR(255), telefone VARCHAR(255),
    data_nascimento DATE, cidade VARCHAR(255), estado VARCHAR(255), igreja VARCHAR(255),
    data_batismo DATE, ministerio VARCHAR(255), cargo VARCHAR(255), observacoes VARCHAR(1000),
    motivo_bloqueio VARCHAR(1000), data_cadastro TIMESTAMP, data_aprovacao TIMESTAMP,
    aprovado_por VARCHAR(255), ultimo_acesso TIMESTAMP, status VARCHAR(255)
);

CREATE TABLE actividade (
    id SERIAL PRIMARY KEY, descricao TEXT, tema VARCHAR(255), titulo VARCHAR(255),
    endereco VARCHAR(255), tipo_evento VARCHAR(255), publico_alvo VARCHAR(255),
    duracao VARCHAR(255), organizador VARCHAR(255), palestrantes TEXT, edicao INTEGER,
    data_publicacao TIMESTAMP, data_evento TIMESTAMP, contactos VARCHAR(255),
    img VARCHAR(255), capacidade INTEGER
);

CREATE TABLE artigo (
    id SERIAL PRIMARY KEY, descricao VARCHAR(255), titulo VARCHAR(255), n_pagina INTEGER,
    data_publicacao TIMESTAMP, escritor VARCHAR(255), img VARCHAR(255), conteudo TEXT,
    tipo VARCHAR(255), pdf VARCHAR(255)
);

CREATE TABLE midia (
    id SERIAL PRIMARY KEY, type VARCHAR(255), audio_type VARCHAR(255), video_type VARCHAR(255),
    descricao VARCHAR(255), titulo VARCHAR(255), autor VARCHAR(255), tempo VARCHAR(255),
    url VARCHAR(255), imagem VARCHAR(255), data_publicacao DATE,
    actividade_id INTEGER REFERENCES actividade(id)
);

CREATE TABLE file (
    id BIGSERIAL PRIMARY KEY, file_type INTEGER, file_url VARCHAR(255),
    file_description VARCHAR(255), file_status INTEGER
);

CREATE TABLE comentario (
    id SERIAL PRIMARY KEY, user_id BIGINT NOT NULL REFERENCES users(id),
    midia_id INTEGER REFERENCES midia(id), artigo_id INTEGER REFERENCES artigo(id),
    actividade_id INTEGER REFERENCES actividade(id), descricao VARCHAR(255), data_publicacao DATE,
    analise BOOLEAN, nota_interna VARCHAR(255), parent_id INTEGER REFERENCES comentario(id),
    status VARCHAR(255), denuncias INTEGER
);

CREATE TABLE comentario_like (
    id BIGSERIAL PRIMARY KEY, comentario_id INTEGER NOT NULL REFERENCES comentario(id),
    user_id BIGINT NOT NULL REFERENCES users(id), data_like TIMESTAMP,
    CONSTRAINT uk_comentario_like_comentario_user UNIQUE (comentario_id, user_id)
);

CREATE TABLE actividade_favorito (
    id BIGSERIAL PRIMARY KEY, actividade_id INTEGER NOT NULL REFERENCES actividade(id),
    user_id BIGINT NOT NULL REFERENCES users(id), data_favorito TIMESTAMP,
    CONSTRAINT uk_actividade_favorito_actividade_user UNIQUE (actividade_id, user_id)
);

CREATE TABLE inscritos (
    id BIGSERIAL PRIMARY KEY, user_id BIGINT REFERENCES users(id),
    actividade_id INTEGER NOT NULL REFERENCES actividade(id), nome VARCHAR(255),
    email VARCHAR(255), telefone VARCHAR(255), data_inscricao TIMESTAMP,
    data_checkin TIMESTAMP, status VARCHAR(255)
);

CREATE TABLE programacao_actividade (
    id SERIAL PRIMARY KEY, actividade_id INTEGER REFERENCES actividade(id),
    titulo VARCHAR(255), inicio TIMESTAMP, fim TIMESTAMP, tipo VARCHAR(255), ordem INTEGER
);

CREATE TABLE vistos (
    id SERIAL PRIMARY KEY, artigo_id INTEGER REFERENCES artigo(id), midia_id INTEGER REFERENCES midia(id),
    data TIMESTAMP, ip VARCHAR(255), user_agent VARCHAR(300), watched_seconds INTEGER,
    viewer_username VARCHAR(120)
);

CREATE TABLE user_sessions (
    id BIGSERIAL PRIMARY KEY, user_id BIGINT NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    refresh_token_hash VARCHAR(64) NOT NULL UNIQUE, created_at TIMESTAMP NOT NULL,
    expires_at TIMESTAMP NOT NULL, last_used_at TIMESTAMP NOT NULL, revoked_at TIMESTAMP
);
CREATE INDEX idx_user_sessions_user_id ON user_sessions(user_id);
CREATE INDEX idx_user_sessions_expires_at ON user_sessions(expires_at);

CREATE TABLE password_reset_tokens (
    id BIGSERIAL PRIMARY KEY, user_id BIGINT NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    token_hash VARCHAR(64) NOT NULL UNIQUE, expires_at TIMESTAMP NOT NULL, used_at TIMESTAMP
);
CREATE INDEX idx_password_reset_tokens_user_id ON password_reset_tokens(user_id);

CREATE TABLE user_download (
    id BIGSERIAL PRIMARY KEY, user_id BIGINT NOT NULL REFERENCES users(id),
    artigo_id INTEGER REFERENCES artigo(id), midia_id INTEGER REFERENCES midia(id),
    tipo VARCHAR(255), data TIMESTAMP
);

CREATE TABLE notificacao (
    id SERIAL PRIMARY KEY, ref_key VARCHAR(255), descricao VARCHAR(255), assunto VARCHAR(255),
    lido BOOLEAN, status INTEGER, user_id BIGINT REFERENCES users(id),
    type VARCHAR(255), data_notificacao TIMESTAMP
);

CREATE TABLE admin_audit_log (
    id BIGSERIAL PRIMARY KEY, user_id BIGINT REFERENCES users(id), acao VARCHAR(255),
    detalhes VARCHAR(255), ip VARCHAR(255), tipo VARCHAR(255), data TIMESTAMP
);

CREATE TABLE acessos (id BIGSERIAL PRIMARY KEY, data_acesso TIMESTAMP);
CREATE TABLE newlester (id BIGSERIAL PRIMARY KEY, nome VARCHAR(255), email VARCHAR(255));
CREATE TABLE config_actividade_tipo (
    id VARCHAR(255) PRIMARY KEY, label VARCHAR(255), color VARCHAR(255), icon VARCHAR(255)
);
CREATE TABLE configuracao (
    id SERIAL PRIMARY KEY, type VARCHAR(255), value JSONB, editado TIMESTAMP, lancado TIMESTAMP
);
CREATE TABLE home_carousel (
    id BIGSERIAL PRIMARY KEY, url VARCHAR(255), titulo VARCHAR(255), legenda TEXT,
    ordem INTEGER, ativo BOOLEAN
);
CREATE TABLE info (
    id SERIAL PRIMARY KEY, type VARCHAR(255), descricao TEXT, img VARCHAR(255)
);
CREATE TABLE sobre (id INTEGER PRIMARY KEY, conteudo TEXT);
CREATE TABLE salvacao (id INTEGER PRIMARY KEY, conteudo TEXT);

-- Quartz JDBC job-store tables (the regular runtime never creates these).
CREATE TABLE qrtz_job_details (
    sched_name VARCHAR(120) NOT NULL, job_name VARCHAR(200) NOT NULL, job_group VARCHAR(200) NOT NULL,
    description VARCHAR(250), job_class_name VARCHAR(250) NOT NULL, is_durable BOOLEAN NOT NULL,
    is_nonconcurrent BOOLEAN NOT NULL, is_update_data BOOLEAN NOT NULL,
    requests_recovery BOOLEAN NOT NULL, job_data BYTEA,
    PRIMARY KEY (sched_name, job_name, job_group)
);
CREATE TABLE qrtz_triggers (
    sched_name VARCHAR(120) NOT NULL, trigger_name VARCHAR(200) NOT NULL, trigger_group VARCHAR(200) NOT NULL,
    job_name VARCHAR(200) NOT NULL, job_group VARCHAR(200) NOT NULL, description VARCHAR(250),
    next_fire_time BIGINT, prev_fire_time BIGINT, priority INTEGER, trigger_state VARCHAR(16) NOT NULL,
    trigger_type VARCHAR(8) NOT NULL, start_time BIGINT NOT NULL, end_time BIGINT, calendar_name VARCHAR(200),
    misfire_instr SMALLINT, job_data BYTEA,
    PRIMARY KEY (sched_name, trigger_name, trigger_group),
    FOREIGN KEY (sched_name, job_name, job_group) REFERENCES qrtz_job_details(sched_name, job_name, job_group)
);
CREATE TABLE qrtz_simple_triggers (
    sched_name VARCHAR(120) NOT NULL, trigger_name VARCHAR(200) NOT NULL, trigger_group VARCHAR(200) NOT NULL,
    repeat_count BIGINT NOT NULL, repeat_interval BIGINT NOT NULL, times_triggered BIGINT NOT NULL,
    PRIMARY KEY (sched_name, trigger_name, trigger_group),
    FOREIGN KEY (sched_name, trigger_name, trigger_group) REFERENCES qrtz_triggers(sched_name, trigger_name, trigger_group)
);
CREATE TABLE qrtz_cron_triggers (
    sched_name VARCHAR(120) NOT NULL, trigger_name VARCHAR(200) NOT NULL, trigger_group VARCHAR(200) NOT NULL,
    cron_expression VARCHAR(120) NOT NULL, time_zone_id VARCHAR(80),
    PRIMARY KEY (sched_name, trigger_name, trigger_group),
    FOREIGN KEY (sched_name, trigger_name, trigger_group) REFERENCES qrtz_triggers(sched_name, trigger_name, trigger_group)
);
CREATE TABLE qrtz_simprop_triggers (
    sched_name VARCHAR(120) NOT NULL, trigger_name VARCHAR(200) NOT NULL, trigger_group VARCHAR(200) NOT NULL,
    str_prop_1 VARCHAR(512), str_prop_2 VARCHAR(512), str_prop_3 VARCHAR(512),
    int_prop_1 INTEGER, int_prop_2 INTEGER, long_prop_1 BIGINT, long_prop_2 BIGINT,
    dec_prop_1 NUMERIC(13,4), dec_prop_2 NUMERIC(13,4), bool_prop_1 BOOLEAN, bool_prop_2 BOOLEAN,
    PRIMARY KEY (sched_name, trigger_name, trigger_group),
    FOREIGN KEY (sched_name, trigger_name, trigger_group) REFERENCES qrtz_triggers(sched_name, trigger_name, trigger_group)
);
CREATE TABLE qrtz_blob_triggers (
    sched_name VARCHAR(120) NOT NULL, trigger_name VARCHAR(200) NOT NULL, trigger_group VARCHAR(200) NOT NULL,
    blob_data BYTEA, PRIMARY KEY (sched_name, trigger_name, trigger_group),
    FOREIGN KEY (sched_name, trigger_name, trigger_group) REFERENCES qrtz_triggers(sched_name, trigger_name, trigger_group)
);
CREATE TABLE qrtz_calendars (
    sched_name VARCHAR(120) NOT NULL, calendar_name VARCHAR(200) NOT NULL, calendar BYTEA NOT NULL,
    PRIMARY KEY (sched_name, calendar_name)
);
CREATE TABLE qrtz_paused_trigger_grps (
    sched_name VARCHAR(120) NOT NULL, trigger_group VARCHAR(200) NOT NULL,
    PRIMARY KEY (sched_name, trigger_group)
);
CREATE TABLE qrtz_fired_triggers (
    sched_name VARCHAR(120) NOT NULL, entry_id VARCHAR(95) NOT NULL, trigger_name VARCHAR(200) NOT NULL,
    trigger_group VARCHAR(200) NOT NULL, instance_name VARCHAR(200) NOT NULL, fired_time BIGINT NOT NULL,
    sched_time BIGINT NOT NULL, priority INTEGER NOT NULL, state VARCHAR(16) NOT NULL,
    job_name VARCHAR(200), job_group VARCHAR(200), is_nonconcurrent BOOLEAN,
    requests_recovery BOOLEAN, PRIMARY KEY (sched_name, entry_id)
);
CREATE TABLE qrtz_scheduler_state (
    sched_name VARCHAR(120) NOT NULL, instance_name VARCHAR(200) NOT NULL,
    last_checkin_time BIGINT NOT NULL, checkin_interval BIGINT NOT NULL,
    PRIMARY KEY (sched_name, instance_name)
);
CREATE TABLE qrtz_locks (
    sched_name VARCHAR(120) NOT NULL, lock_name VARCHAR(40) NOT NULL,
    PRIMARY KEY (sched_name, lock_name)
);
CREATE INDEX idx_qrtz_j_req_recovery ON qrtz_job_details(requests_recovery);
CREATE INDEX idx_qrtz_j_grp ON qrtz_job_details(sched_name, job_group);
CREATE INDEX idx_qrtz_t_j ON qrtz_triggers(sched_name, job_name, job_group);
CREATE INDEX idx_qrtz_t_jg ON qrtz_triggers(sched_name, job_group);
CREATE INDEX idx_qrtz_t_c ON qrtz_triggers(sched_name, calendar_name);
CREATE INDEX idx_qrtz_t_g ON qrtz_triggers(sched_name, trigger_group);
CREATE INDEX idx_qrtz_t_state ON qrtz_triggers(sched_name, trigger_state);
CREATE INDEX idx_qrtz_t_n_state ON qrtz_triggers(sched_name, trigger_name, trigger_group, trigger_state);
CREATE INDEX idx_qrtz_t_n_g_state ON qrtz_triggers(sched_name, trigger_group, trigger_state);
CREATE INDEX idx_qrtz_t_next_fire_time ON qrtz_triggers(sched_name, next_fire_time);
CREATE INDEX idx_qrtz_t_nft_st ON qrtz_triggers(sched_name, trigger_state, next_fire_time);
CREATE INDEX idx_qrtz_t_nft_misfire ON qrtz_triggers(sched_name, misfire_instr, next_fire_time);
CREATE INDEX idx_qrtz_t_nft_st_misfire ON qrtz_triggers(sched_name, misfire_instr, next_fire_time, trigger_state);
CREATE INDEX idx_qrtz_t_nft_st_misfire_grp ON qrtz_triggers(sched_name, misfire_instr, next_fire_time, trigger_state, trigger_group);
CREATE INDEX idx_qrtz_ft_trig_inst_name ON qrtz_fired_triggers(sched_name, instance_name);
CREATE INDEX idx_qrtz_ft_inst_job_req_rcvry ON qrtz_fired_triggers(sched_name, instance_name, requests_recovery);
CREATE INDEX idx_qrtz_ft_j_g ON qrtz_fired_triggers(sched_name, job_name, job_group);
CREATE INDEX idx_qrtz_ft_jg ON qrtz_fired_triggers(sched_name, job_group);
CREATE INDEX idx_qrtz_ft_t_g ON qrtz_fired_triggers(sched_name, trigger_name, trigger_group);
CREATE INDEX idx_qrtz_ft_tg ON qrtz_fired_triggers(sched_name, trigger_group);

-- Same transaction-local RLS functions and policies as V4.
CREATE OR REPLACE FUNCTION app_rls_user_id() RETURNS BIGINT LANGUAGE SQL STABLE AS $$
    SELECT NULLIF(current_setting('app.user_id', true), '')::BIGINT
$$;
CREATE OR REPLACE FUNCTION app_rls_is_admin() RETURNS BOOLEAN LANGUAGE SQL STABLE AS $$
    SELECT COALESCE(NULLIF(current_setting('app.is_admin', true), '')::BOOLEAN, FALSE)
$$;
CREATE OR REPLACE FUNCTION app_rls_auth_flow() RETURNS BOOLEAN LANGUAGE SQL STABLE AS $$
    SELECT COALESCE(NULLIF(current_setting('app.auth_flow', true), '')::BOOLEAN, FALSE)
$$;

DO $$
DECLARE table_name TEXT;
BEGIN
    FOREACH table_name IN ARRAY ARRAY[
        'users', 'user_sessions', 'password_reset_tokens', 'user_download', 'notificacao',
        'comentario', 'comentario_like', 'inscritos', 'actividade_favorito', 'admin_audit_log',
        'vistos', 'acessos', 'newlester', 'actividade', 'artigo', 'midia', 'file',
        'programacao_actividade', 'config_actividade_tipo', 'configuracao',
        'home_carousel', 'info', 'sobre', 'salvacao'
    ] LOOP
        EXECUTE format('ALTER TABLE public.%I ENABLE ROW LEVEL SECURITY', table_name);
        EXECUTE format('ALTER TABLE public.%I FORCE ROW LEVEL SECURITY', table_name);
        EXECUTE format('CREATE POLICY %I ON public.%I FOR ALL USING (app_rls_is_admin()) WITH CHECK (app_rls_is_admin())',
            table_name || '_rls_admin', table_name);
    END LOOP;
END $$;

DO $$
DECLARE table_name TEXT;
BEGIN
    FOREACH table_name IN ARRAY ARRAY[
        'actividade', 'artigo', 'midia', 'file', 'programacao_actividade',
        'config_actividade_tipo', 'home_carousel', 'info', 'sobre', 'salvacao'
    ] LOOP
        EXECUTE format('CREATE POLICY %I ON public.%I FOR SELECT USING (true)', table_name || '_rls_public_read', table_name);
    END LOOP;
END $$;

CREATE POLICY users_rls_self ON users FOR SELECT USING (id = app_rls_user_id() OR app_rls_auth_flow());
CREATE POLICY users_rls_self_update ON users FOR UPDATE
    USING (id = app_rls_user_id() OR app_rls_auth_flow())
    WITH CHECK (id = app_rls_user_id() OR app_rls_auth_flow());
CREATE POLICY users_rls_registration ON users FOR INSERT WITH CHECK (app_rls_auth_flow());
CREATE OR REPLACE FUNCTION app_rls_guard_user_update() RETURNS TRIGGER LANGUAGE plpgsql AS $$
BEGIN
    IF NOT app_rls_is_admin() AND NOT app_rls_auth_flow() AND (
        NEW.roles IS DISTINCT FROM OLD.roles OR NEW.status IS DISTINCT FROM OLD.status OR
        NEW.password IS DISTINCT FROM OLD.password OR NEW.motivo_bloqueio IS DISTINCT FROM OLD.motivo_bloqueio OR
        NEW.data_aprovacao IS DISTINCT FROM OLD.data_aprovacao OR NEW.aprovado_por IS DISTINCT FROM OLD.aprovado_por
    ) THEN RAISE EXCEPTION 'alteração de campos protegidos do utilizador não autorizada'; END IF;
    RETURN NEW;
END;
$$;
CREATE TRIGGER users_rls_guard_update BEFORE UPDATE ON users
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
CREATE POLICY comentario_rls_self_insert ON comentario FOR INSERT WITH CHECK (user_id = app_rls_user_id());
CREATE POLICY comentario_rls_self_update ON comentario FOR UPDATE
    USING (user_id = app_rls_user_id()) WITH CHECK (user_id = app_rls_user_id());
CREATE POLICY inscritos_rls_self ON inscritos FOR SELECT USING (user_id = app_rls_user_id());
CREATE POLICY inscritos_rls_public_insert ON inscritos FOR INSERT
    WITH CHECK (user_id IS NULL OR user_id = app_rls_user_id());
CREATE POLICY newlester_rls_public_insert ON newlester FOR INSERT WITH CHECK (true);
CREATE POLICY vistos_rls_public_insert ON vistos FOR INSERT WITH CHECK (true);
CREATE POLICY acessos_rls_public_insert ON acessos FOR INSERT WITH CHECK (true);
