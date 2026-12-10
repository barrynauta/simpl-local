CREATE ROLE offboarding_owner LOGIN NOCREATEDB NOCREATEROLE NOSUPERUSER PASSWORD 'owner-pw';
CREATE ROLE offboarding LOGIN NOCREATEDB NOCREATEROLE NOSUPERUSER PASSWORD 'app-pw';
CREATE ROLE offboarding_retention LOGIN NOCREATEDB NOCREATEROLE NOSUPERUSER PASSWORD 'retention-pw';
GRANT CONNECT ON DATABASE offboarding TO offboarding, offboarding_retention, offboarding_owner;
GRANT USAGE, CREATE ON SCHEMA public TO offboarding_owner;
GRANT USAGE ON SCHEMA public TO offboarding, offboarding_retention;
