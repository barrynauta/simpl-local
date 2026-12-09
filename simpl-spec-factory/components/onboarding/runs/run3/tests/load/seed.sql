-- Load seed (decision D76): clones one onboarding request, created through the API by
-- load/setup_load.py, 10,000 times straight into PostgreSQL. Part of the test suite only.
--
-- The schema is the code writer's (E3), so this script finds the table itself: the table with
-- a uuid column 'id' that holds the source request id. Every clone gets a new id, and every
-- column that a unique index covers, or that names the owner, is changed too (build profile
-- lesson of run 2: organization_key with owner_sub), so the clones belong to nobody, never
-- collide and never count against an applicant's limit (D15 stays unchanged).
--
-- Variables: src = source request id, tag = load run tag, n = number of clones.
-- Usage: psql -v src=<uuid> -v tag=<tag> -v n=10000 < load/seed.sql
\set ON_ERROR_STOP on
SELECT set_config('seed.src', :'src', false), set_config('seed.tag', :'tag', false),
       set_config('seed.n', :'n', false);

DO $$
DECLARE
  src uuid := current_setting('seed.src')::uuid;
  tag text := current_setting('seed.tag');
  n int := current_setting('seed.n')::int;
  t record;
  tbl text := NULL;
  found int;
  c record;
  cols text := '';
  exprs text := '';
  uniq text[];
BEGIN
  FOR t IN
    SELECT c1.table_schema, c1.table_name
    FROM information_schema.columns c1
    JOIN information_schema.tables t1 ON t1.table_schema = c1.table_schema AND t1.table_name = c1.table_name
    WHERE c1.column_name = 'id' AND c1.data_type = 'uuid' AND t1.table_type = 'BASE TABLE'
      AND c1.table_schema NOT IN ('pg_catalog', 'information_schema')
  LOOP
    EXECUTE format('SELECT count(*) FROM %I.%I WHERE id = $1', t.table_schema, t.table_name)
      INTO found USING src;
    IF found = 1 THEN
      tbl := format('%I.%I', t.table_schema, t.table_name);
      EXIT;
    END IF;
  END LOOP;
  IF tbl IS NULL THEN
    RAISE EXCEPTION 'no table holds the source request %', src;
  END IF;

  -- columns covered by a unique index other than the primary key
  SELECT coalesce(array_agg(DISTINCT a.attname::text), ARRAY[]::text[]) INTO uniq
  FROM pg_index i
  JOIN pg_attribute a ON a.attrelid = i.indrelid AND a.attnum = ANY (i.indkey)
  WHERE i.indrelid = tbl::regclass AND i.indisunique AND NOT i.indisprimary;

  FOR c IN
    SELECT a.attname::text AS name, format_type(a.atttypid, a.atttypmod) AS type,
           a.attidentity <> '' OR a.attgenerated <> '' OR pg_get_expr(d.adbin, d.adrelid) LIKE 'nextval%' AS generated
    FROM pg_attribute a
    LEFT JOIN pg_attrdef d ON d.adrelid = a.attrelid AND d.adnum = a.attnum
    WHERE a.attrelid = tbl::regclass AND a.attnum > 0 AND NOT a.attisdropped
    ORDER BY a.attnum
  LOOP
    IF c.generated THEN
      CONTINUE;
    END IF;
    cols := cols || CASE WHEN cols = '' THEN '' ELSE ', ' END || quote_ident(c.name);
    IF c.name = 'id' THEN
      exprs := exprs || CASE WHEN exprs = '' THEN '' ELSE ', ' END || 'gen_random_uuid()';
    ELSIF c.name = ANY (uniq) OR c.name ~* '(owner|sub$|username|organi[sz]ation)' THEN
      exprs := exprs || CASE WHEN exprs = '' THEN '' ELSE ', ' END ||
        CASE
          WHEN c.type = 'uuid' THEN 'gen_random_uuid()'
          WHEN c.type LIKE 'character varying%' OR c.type = 'text' THEN
            format('left(coalesce(%I, %L) || %L || g, 250)', c.name, 'seed', ' seed-' || tag || '-')
          ELSE quote_ident(c.name)
        END;
    ELSE
      exprs := exprs || CASE WHEN exprs = '' THEN '' ELSE ', ' END || quote_ident(c.name);
    END IF;
  END LOOP;

  EXECUTE format('INSERT INTO %s (%s) SELECT %s FROM %s src_row, generate_series(1, %s) g WHERE src_row.id = %L',
                 tbl, cols, replace(exprs, 'coalesce(', 'coalesce(src_row.'), tbl, n, src);
  RAISE NOTICE 'seeded % clones into %', n, tbl;
END $$;
