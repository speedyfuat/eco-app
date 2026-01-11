-- ============================================================
-- Liquibase Changelog for EcoChain PostgreSQL Database
-- Database: PostgreSQL 15
-- Description: User, Organization, Project, and AuditLog schemas
-- ============================================================

-- ChangeSet: Create organizations table
CREATE TABLE organizations (
    id BIGSERIAL PRIMARY KEY,
    name VARCHAR(255) NOT NULL UNIQUE,
    slug VARCHAR(100) NOT NULL UNIQUE,
    description VARCHAR(500),
    logo_url VARCHAR(500),
    website_url VARCHAR(500),
    industry_sector VARCHAR(100),
    company_size INTEGER,
    tax_id VARCHAR(50),
    registration_number VARCHAR(100),
    street VARCHAR(255),
    city VARCHAR(100),
    state VARCHAR(100),
    postal_code VARCHAR(20),
    country VARCHAR(100),
    country_code VARCHAR(20),
    status VARCHAR(30) DEFAULT 'PENDING_VERIFICATION',
    subscription_plan VARCHAR(20) DEFAULT 'FREE',
    subscription_start_date DATE,
    subscription_end_date DATE,
    max_projects INTEGER DEFAULT 1,
    max_users INTEGER DEFAULT 5,
    storage_quota_gb BIGINT DEFAULT 5,
    api_rate_limit INTEGER DEFAULT 1000,
    created_by BIGINT,
    updated_by BIGINT,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP,
    deleted_at TIMESTAMP,
    CONSTRAINT chk_status CHECK (status IN ('ACTIVE', 'PENDING_VERIFICATION', 'SUSPENDED', 'CANCELLED', 'DELETED')),
    CONSTRAINT chk_subscription_plan CHECK (subscription_plan IN ('FREE', 'STARTER', 'PROFESSIONAL', 'ENTERPRISE', 'CUSTOM'))
);

-- Create indexes for organizations
CREATE INDEX idx_organizations_slug ON organizations(slug);
CREATE INDEX idx_organizations_name ON organizations(name);
CREATE INDEX idx_organizations_status ON organizations(status);

-- ChangeSet: Create projects table
CREATE TABLE projects (
    id BIGSERIAL PRIMARY KEY,
    organization_id BIGINT NOT NULL,
    name VARCHAR(255) NOT NULL,
    slug VARCHAR(100) NOT NULL UNIQUE,
    description VARCHAR(1000),
    reporting_year INTEGER,
    baseline_year INTEGER,
    status VARCHAR(30) DEFAULT 'DRAFT',
    base_currency VARCHAR(3) DEFAULT 'USD',
    reporting_boundary VARCHAR(255),
    target_reduction_percentage DOUBLE PRECISION,
    target_year INTEGER,
    carbon_budget DOUBLE PRECISION,
    carbon_budget_unit VARCHAR(20),
    verification_status VARCHAR(50),
    last_verified_date DATE,
    verified_by VARCHAR(255),
    created_by BIGINT,
    updated_by BIGINT,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP,
    deleted_at TIMESTAMP,
    start_date DATE,
    end_date DATE,
    CONSTRAINT fk_projects_organization FOREIGN KEY (organization_id) REFERENCES organizations(id) ON DELETE CASCADE,
    CONSTRAINT chk_status CHECK (status IN ('DRAFT', 'ACTIVE', 'ON_HOLD', 'COMPLETED', 'ARCHIVED', 'DELETED'))
);

-- Create indexes for projects
CREATE INDEX idx_projects_organization ON projects(organization_id);
CREATE INDEX idx_projects_slug ON projects(slug);
CREATE INDEX idx_projects_status ON projects(status);
CREATE INDEX idx_projects_year ON projects(reporting_year);

-- ChangeSet: Create users table
CREATE TABLE users (
    id BIGSERIAL PRIMARY KEY,
    email VARCHAR(255) NOT NULL UNIQUE,
    username VARCHAR(100) NOT NULL UNIQUE,
    password VARCHAR(255),
    first_name VARCHAR(100),
    last_name VARCHAR(100),
    full_name VARCHAR(255),
    avatar_url VARCHAR(500),
    phone_number VARCHAR(20),
    role VARCHAR(20) DEFAULT 'VIEWER',
    status VARCHAR(20) DEFAULT 'PENDING_VERIFICATION',
    email_verified BOOLEAN DEFAULT FALSE,
    email_verified_at TIMESTAMP,
    last_login_at TIMESTAMP,
    failed_login_attempts INTEGER DEFAULT 0,
    account_locked_until TIMESTAMP,
    organization_id BIGINT NOT NULL,
    keycloak_id VARCHAR(100),
    created_by BIGINT,
    updated_by BIGINT,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP,
    deleted_at TIMESTAMP,
    CONSTRAINT fk_users_organization FOREIGN KEY (organization_id) REFERENCES organizations(id) ON DELETE CASCADE,
    CONSTRAINT chk_role CHECK (role IN ('SUPER_ADMIN', 'ORG_ADMIN', 'PROJECT_MANAGER', 'ANALYST', 'VIEWER')),
    CONSTRAINT chk_user_status CHECK (status IN ('ACTIVE', 'INACTIVE', 'SUSPENDED', 'PENDING_VERIFICATION', 'DELETED'))
);

-- Create indexes for users
CREATE INDEX idx_users_email ON users(email);
CREATE INDEX idx_users_username ON users(username);
CREATE INDEX idx_users_organization ON users(organization_id);

-- ChangeSet: Create user_permissions junction table
CREATE TABLE user_permissions (
    user_id BIGINT NOT NULL,
    permission VARCHAR(100) NOT NULL,
    PRIMARY KEY (user_id, permission),
    CONSTRAINT fk_user_permissions_user FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE
);

-- ChangeSet: Create audit_logs table
CREATE TABLE audit_logs (
    id BIGSERIAL PRIMARY KEY,
    project_id BIGINT,
    user_id BIGINT,
    organization_id BIGINT,
    action VARCHAR(50) NOT NULL,
    entity_type VARCHAR(50),
    entity_id VARCHAR(100),
    action_description VARCHAR(1000),
    changes TEXT,
    ip_address VARCHAR(45),
    user_agent VARCHAR(500),
    request_id VARCHAR(100),
    timestamp TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    client_version VARCHAR(50),
    additional_info JSONB,
    CONSTRAINT fk_audit_logs_project FOREIGN KEY (project_id) REFERENCES projects(id) ON DELETE SET NULL,
    CONSTRAINT fk_audit_logs_user FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE SET NULL,
    CONSTRAINT fk_audit_logs_organization FOREIGN KEY (organization_id) REFERENCES organizations(id) ON DELETE CASCADE
);

-- Create indexes for audit_logs
CREATE INDEX idx_audit_logs_user_id ON audit_logs(user_id);
CREATE INDEX idx_audit_logs_project_id ON audit_logs(project_id);
CREATE INDEX idx_audit_logs_organization_id ON audit_logs(organization_id);
CREATE INDEX idx_audit_logs_action ON audit_logs(action);
CREATE INDEX idx_audit_logs_timestamp ON audit_logs(timestamp);

-- ChangeSet: Create GIN index for JSONB fields
CREATE INDEX idx_audit_logs_additional_info ON audit_logs USING GIN (additional_info);

-- ChangeSet: Insert default organization for super admin
INSERT INTO organizations (name, slug, description, status, subscription_plan, max_projects, max_users, created_at)
VALUES ('EcoChain Admin', 'ecochain-admin', 'Default organization for system administration', 'ACTIVE', 'ENTERPRISE', 1000, 100, CURRENT_TIMESTAMP);

-- ChangeSet: Create triggers for updated_at
CREATE OR REPLACE FUNCTION update_updated_at_column()
RETURNS TRIGGER AS $$
BEGIN
    NEW.updated_at = CURRENT_TIMESTAMP;
    RETURN NEW;
END;
$$ LANGUAGE plpgsql;

CREATE TRIGGER update_organizations_updated_at BEFORE UPDATE ON organizations
    FOR EACH ROW EXECUTE FUNCTION update_updated_at_column();

CREATE TRIGGER update_projects_updated_at BEFORE UPDATE ON projects
    FOR EACH ROW EXECUTE FUNCTION update_updated_at_column();

CREATE TRIGGER update_users_updated_at BEFORE UPDATE ON users
    FOR EACH ROW EXECUTE FUNCTION update_updated_at_column();