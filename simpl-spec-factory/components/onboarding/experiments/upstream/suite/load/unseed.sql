-- Removes the clones of load/seed.sql after the load run (the suite cleans up after itself).
-- Usage: psql -v tag=<tag> < load/unseed.sql
\set ON_ERROR_STOP on
SELECT set_config('seed.tag', :'tag', false);

DO $$
DECLARE
  pattern text := '% seed-' || current_setting('seed.tag') || '-%';
  c record;
  removed int;
BEGIN
  FOR c IN
    SELECT col.table_schema, col.table_name, col.column_name
    FROM information_schema.columns col
    JOIN information_schema.tables t ON t.table_schema = col.table_schema AND t.table_name = col.table_name
    WHERE t.table_type = 'BASE TABLE' AND col.data_type IN ('text', 'character varying')
      AND col.table_schema NOT IN ('pg_catalog', 'information_schema')
      AND EXISTS (SELECT 1 FROM information_schema.columns k
                  WHERE k.table_schema = col.table_schema AND k.table_name = col.table_name
                    AND k.column_name = 'id' AND k.data_type = 'uuid')
  LOOP
    EXECUTE format('DELETE FROM %I.%I WHERE %I LIKE $1', c.table_schema, c.table_name, c.column_name)
      USING pattern;
    GET DIAGNOSTICS removed = ROW_COUNT;
    IF removed > 0 THEN
      RAISE NOTICE 'removed % seeded rows from %.%', removed, c.table_schema, c.table_name;
    END IF;
  END LOOP;
END $$;
