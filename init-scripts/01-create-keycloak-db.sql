-- Create keycloak database
CREATE DATABASE keycloak;

-- Create auth service database
CREATE DATABASE ecochain_auth;

-- Create user service database (if separate from main)
CREATE DATABASE ecochain_users;

-- Create keycloak user if not exists
DO
$do$
BEGIN
   IF NOT EXISTS (
      SELECT FROM pg_catalog.pg_roles
      WHERE  rolname = 'keycloak') THEN
      CREATE ROLE keycloak LOGIN PASSWORD 'keycloak123';
   END IF;
END
$do$;

-- Grant privileges
GRANT ALL PRIVILEGES ON DATABASE keycloak TO keycloak;
GRANT ALL PRIVILEGES ON DATABASE keycloak TO ecochain;
GRANT ALL PRIVILEGES ON DATABASE ecochain_auth TO ecochain;
GRANT ALL PRIVILEGES ON DATABASE ecochain_users TO ecochain;

