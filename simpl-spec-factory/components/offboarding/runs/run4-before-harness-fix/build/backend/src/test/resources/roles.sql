CREATE ROLE offboarding LOGIN PASSWORD 'offboarding';
CREATE ROLE offboarding_retention LOGIN PASSWORD 'offboarding_retention';
GRANT CONNECT ON DATABASE offboarding TO offboarding, offboarding_retention;
REVOKE CREATE ON SCHEMA public FROM PUBLIC;
GRANT USAGE ON SCHEMA public TO offboarding, offboarding_retention;
