CREATE TABLE IF NOT EXISTS roles (name VARCHAR(32) PRIMARY KEY);
CREATE TABLE IF NOT EXISTS permissions (name VARCHAR(40) PRIMARY KEY);
CREATE TABLE IF NOT EXISTS role_permissions (
  role_name VARCHAR(32) REFERENCES roles(name),
  permission_name VARCHAR(40) REFERENCES permissions(name),
  PRIMARY KEY (role_name, permission_name)
);
CREATE TABLE IF NOT EXISTS accounts (
  username VARCHAR(48) PRIMARY KEY,
  display_name VARCHAR(100) NOT NULL,
  password_hash VARCHAR(100) NOT NULL,
  role_name VARCHAR(32) NOT NULL REFERENCES roles(name),
  department VARCHAR(32) NOT NULL,
  enabled BOOLEAN NOT NULL,
  revision VARCHAR(36) NOT NULL
);
CREATE TABLE IF NOT EXISTS access_requests (
  id VARCHAR(36) PRIMARY KEY,
  requester VARCHAR(48) NOT NULL REFERENCES accounts(username) ON DELETE CASCADE,
  permission_name VARCHAR(40) NOT NULL REFERENCES permissions(name),
  status VARCHAR(16) NOT NULL,
  reviewer VARCHAR(48),
  UNIQUE (requester, permission_name)
);
CREATE TABLE IF NOT EXISTS audit_events (
  id VARCHAR(36) PRIMARY KEY, actor VARCHAR(48) NOT NULL,
  action_name VARCHAR(40) NOT NULL, subject VARCHAR(80) NOT NULL,
  occurred_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP NOT NULL
);
