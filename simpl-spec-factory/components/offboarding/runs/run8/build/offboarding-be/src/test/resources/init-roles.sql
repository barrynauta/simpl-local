-- Test database roles, as in the stack (E122): the owner runs Liquibase, the app role may only insert and read
-- attempt entries, the retention role may only run purge_attempts.
CREATE ROLE offboarding_owner LOGIN PASSWORD 'owner-test-pw';
CREATE ROLE offboarding LOGIN PASSWORD 'app-test-pw';
CREATE ROLE offboarding_retention LOGIN PASSWORD 'retention-test-pw';
GRANT ALL ON SCHEMA public TO offboarding_owner;
GRANT USAGE ON SCHEMA public TO offboarding, offboarding_retention;
