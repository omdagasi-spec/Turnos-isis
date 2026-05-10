-- ============================================================
-- Sistema de Turnos Isis / Tarot
-- Versión: v1.1  |  Estado: CONGELADO
-- Fecha: 2026-05-09
-- ============================================================

-- ============================================================
-- TABLA: turnos
-- ============================================================
CREATE TABLE IF NOT EXISTS turnos (
  id              BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
  folio           TEXT NOT NULL UNIQUE,
  nombre          TEXT NOT NULL,
  mesa            TEXT NOT NULL DEFAULT 'Sin mesa asignada',
  status          TEXT NOT NULL DEFAULT 'en_espera'
                  CHECK (status IN ('en_espera', 'llamado', 'atendiendo', 'atendido', 'omitido')),
  created_at      TIMESTAMPTZ NOT NULL DEFAULT NOW(),
  llamado_at      TIMESTAMPTZ,
  atendiendo_at   TIMESTAMPTZ
);

CREATE INDEX IF NOT EXISTS idx_turnos_status  ON turnos (status);
CREATE INDEX IF NOT EXISTS idx_turnos_created ON turnos (created_at);
CREATE INDEX IF NOT EXISTS idx_turnos_mesa    ON turnos (mesa);

-- ============================================================
-- RLS
-- ============================================================
ALTER TABLE turnos ENABLE ROW LEVEL SECURITY;

DO $$
BEGIN
  IF NOT EXISTS (SELECT 1 FROM pg_policies WHERE tablename = 'turnos' AND policyname = 'anon_select') THEN
    CREATE POLICY anon_select ON turnos FOR SELECT USING (true);
  END IF;
  IF NOT EXISTS (SELECT 1 FROM pg_policies WHERE tablename = 'turnos' AND policyname = 'anon_insert') THEN
    CREATE POLICY anon_insert ON turnos FOR INSERT WITH CHECK (true);
  END IF;
  IF NOT EXISTS (SELECT 1 FROM pg_policies WHERE tablename = 'turnos' AND policyname = 'anon_update') THEN
    CREATE POLICY anon_update ON turnos FOR UPDATE USING (true);
  END IF;
  IF NOT EXISTS (SELECT 1 FROM pg_policies WHERE tablename = 'turnos' AND policyname = 'anon_delete') THEN
    CREATE POLICY anon_delete ON turnos FOR DELETE USING (true);
  END IF;
END $$;

-- ============================================================
-- RPC: crear_turno
-- Genera folio atómico (T-001, T-002…) y crea turno en_espera.
-- ============================================================
CREATE OR REPLACE FUNCTION crear_turno(p_nombre TEXT, p_mesa TEXT)
RETURNS TABLE (folio TEXT)
LANGUAGE plpgsql
AS $$
DECLARE
  v_folio TEXT;
  v_seq   BIGINT;
BEGIN
  SELECT COALESCE(MAX(CAST(SUBSTRING(t.folio FROM 3) AS BIGINT)), 0) + 1
  INTO v_seq
  FROM turnos t
  WHERE t.folio ~ '^T-[0-9]+$';

  LOOP
    v_folio := 'T-' || LPAD(v_seq::TEXT, 3, '0');
    EXIT WHEN NOT EXISTS (SELECT 1 FROM turnos t WHERE t.folio = v_folio);
    v_seq := v_seq + 1;
  END LOOP;

  INSERT INTO turnos (folio, nombre, mesa, status)
  VALUES (v_folio, p_nombre, p_mesa, 'en_espera');

  RETURN QUERY SELECT v_folio;
END;
$$;

-- ============================================================
-- RPC: llamar_siguiente_turno
-- Si hay turno en `llamado`, lo pasa a `omitido`.
-- Luego promueve el siguiente `en_espera` a `llamado`.
-- ============================================================
CREATE OR REPLACE FUNCTION llamar_siguiente_turno()
RETURNS VOID
LANGUAGE plpgsql
AS $$
DECLARE
  v_llamado_id   BIGINT;
  v_siguiente_id BIGINT;
BEGIN
  SELECT id INTO v_llamado_id
  FROM turnos
  WHERE status = 'llamado'
  LIMIT 1;

  IF v_llamado_id IS NOT NULL THEN
    UPDATE turnos SET status = 'omitido' WHERE id = v_llamado_id;
  END IF;

  SELECT id INTO v_siguiente_id
  FROM turnos
  WHERE status = 'en_espera'
  ORDER BY created_at ASC
  LIMIT 1;

  IF v_siguiente_id IS NOT NULL THEN
    UPDATE turnos
    SET status = 'llamado', llamado_at = NOW()
    WHERE id = v_siguiente_id;
  END IF;
END;
$$;

-- ============================================================
-- RPC: iniciar_atencion_turno
-- Pasa `llamado` → `atendiendo`.
-- ============================================================
CREATE OR REPLACE FUNCTION iniciar_atencion_turno(p_turno_id BIGINT)
RETURNS VOID
LANGUAGE plpgsql
AS $$
BEGIN
  UPDATE turnos
  SET status = 'atendiendo', atendiendo_at = NOW()
  WHERE id = p_turno_id AND status = 'llamado';
END;
$$;

-- ============================================================
-- RPC: finalizar_atencion_turno
-- Pasa `atendiendo` → `atendido`.
-- ============================================================
CREATE OR REPLACE FUNCTION finalizar_atencion_turno(p_turno_id BIGINT)
RETURNS VOID
LANGUAGE plpgsql
AS $$
BEGIN
  UPDATE turnos
  SET status = 'atendido'
  WHERE id = p_turno_id AND status = 'atendiendo';
END;
$$;

-- ============================================================
-- RPC: pasar_turno
-- Pasa `llamado` → `omitido` (solo manual).
-- ============================================================
CREATE OR REPLACE FUNCTION pasar_turno(p_turno_id BIGINT)
RETURNS VOID
LANGUAGE plpgsql
AS $$
BEGIN
  UPDATE turnos
  SET status = 'omitido'
  WHERE id = p_turno_id AND status = 'llamado';
END;
$$;

-- ============================================================
-- RPC: borrar_todos_los_turnos
-- Elimina históricos: atendido, omitido, en_espera.
-- Bloqueado en UI si existe turno en llamado o atendiendo.
-- ============================================================
CREATE OR REPLACE FUNCTION borrar_todos_los_turnos()
RETURNS VOID
LANGUAGE plpgsql
AS $$
BEGIN
  DELETE FROM turnos
  WHERE status IN ('atendido', 'omitido', 'en_espera');
END;
$$;
