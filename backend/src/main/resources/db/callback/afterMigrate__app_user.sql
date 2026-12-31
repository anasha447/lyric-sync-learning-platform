-- Runs after every migration check, as the owner of the tables. The running app signs in as this second
-- user, which may read and write rows, but not create, change or delete tables. Running it at every start
-- brings along databases that are older than this user, new tables, and a changed password.
DO $do$
DECLARE
    app_user TEXT := '${app-user}';
    -- $pw$ allows a quote in the password. The spaces matter: Flyway doesn't fill in a placeholder right after a "$"
    app_password TEXT := trim($pw$ ${app-password} $pw$);
BEGIN
    IF app_user = current_user THEN
        RAISE EXCEPTION 'The app and the migrations need two different database users, but both are "%"', app_user;
    END IF;

    IF NOT EXISTS (SELECT FROM pg_roles WHERE rolname = app_user) THEN
        EXECUTE format('CREATE ROLE %I', app_user);
    END IF;
    EXECUTE format('ALTER ROLE %I LOGIN NOSUPERUSER NOCREATEDB NOCREATEROLE NOREPLICATION NOBYPASSRLS PASSWORD %L',
                   app_user, app_password);

    EXECUTE format('GRANT USAGE ON SCHEMA catalog, dictionary, learning, statistics, events TO %I', app_user);
    EXECUTE format('GRANT SELECT, INSERT, UPDATE, DELETE ON ALL TABLES IN SCHEMA catalog, dictionary, learning, statistics, events TO %I', app_user);
END
$do$;
