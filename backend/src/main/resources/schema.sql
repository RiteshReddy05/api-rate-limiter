-- =============================================
-- API Rate Limiter - Database Schema
-- =============================================

CREATE DATABASE IF NOT EXISTS ratelimiter_db;
USE ratelimiter_db;

-- Admin users table
CREATE TABLE admin_users (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    username VARCHAR(50) NOT NULL UNIQUE,
    email VARCHAR(100) NOT NULL UNIQUE,
    password_hash VARCHAR(255) NOT NULL,
    role ENUM('SUPER_ADMIN', 'ADMIN', 'VIEWER') NOT NULL DEFAULT 'ADMIN',
    is_active BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP
);

-- Rate limit plans table
CREATE TABLE rate_limit_plans (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    name VARCHAR(50) NOT NULL UNIQUE,
    requests_per_minute INT NOT NULL DEFAULT 0,
    requests_per_hour INT NOT NULL DEFAULT 0,
    requests_per_day INT NOT NULL DEFAULT 0,
    algorithm ENUM('TOKEN_BUCKET', 'SLIDING_WINDOW', 'FIXED_WINDOW') NOT NULL DEFAULT 'SLIDING_WINDOW',
    burst_capacity INT NOT NULL DEFAULT 0,
    is_active BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP
);

-- API keys table
CREATE TABLE api_keys (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    key_value VARCHAR(64) NOT NULL UNIQUE,
    name VARCHAR(100) NOT NULL,
    description VARCHAR(500),
    plan_id BIGINT NOT NULL,
    status ENUM('ACTIVE', 'REVOKED', 'EXPIRED') NOT NULL DEFAULT 'ACTIVE',
    allowed_endpoints TEXT,
    owner_email VARCHAR(100),
    expires_at TIMESTAMP NULL,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    revoked_at TIMESTAMP NULL,
    updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    FOREIGN KEY (plan_id) REFERENCES rate_limit_plans(id)
);

-- Request logs table
CREATE TABLE request_logs (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    api_key_id BIGINT,
    api_key_value VARCHAR(64),
    ip_address VARCHAR(45) NOT NULL,
    endpoint VARCHAR(500) NOT NULL,
    method VARCHAR(10) NOT NULL,
    status_code INT NOT NULL,
    response_time_ms BIGINT NOT NULL,
    request_body_size BIGINT DEFAULT 0,
    response_body_size BIGINT DEFAULT 0,
    user_agent VARCHAR(500),
    blocked_reason VARCHAR(200),
    timestamp TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    FOREIGN KEY (api_key_id) REFERENCES api_keys(id),
    INDEX idx_timestamp (timestamp),
    INDEX idx_api_key (api_key_value),
    INDEX idx_ip (ip_address),
    INDEX idx_status (status_code)
);

-- IP rules table
CREATE TABLE ip_rules (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    ip_address VARCHAR(45) NOT NULL,
    rule_type ENUM('WHITELIST', 'BLACKLIST') NOT NULL,
    reason VARCHAR(500),
    auto_blocked BOOLEAN NOT NULL DEFAULT FALSE,
    expires_at TIMESTAMP NULL,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    UNIQUE KEY unique_ip_rule (ip_address, rule_type),
    INDEX idx_ip_rule_type (ip_address, rule_type)
);

-- Alert logs table
CREATE TABLE alert_logs (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    alert_type ENUM('RATE_LIMIT_WARNING', 'HIGH_ERROR_RATE', 'SUSPECTED_DDOS', 'AUTO_BLACKLIST') NOT NULL,
    severity ENUM('INFO', 'WARNING', 'CRITICAL') NOT NULL,
    message VARCHAR(1000) NOT NULL,
    api_key_value VARCHAR(64),
    ip_address VARCHAR(45),
    metadata JSON,
    resolved BOOLEAN NOT NULL DEFAULT FALSE,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    INDEX idx_alert_type (alert_type),
    INDEX idx_created_at (created_at)
);

-- Insert default rate limit plans
INSERT INTO rate_limit_plans (name, requests_per_minute, requests_per_hour, requests_per_day, algorithm, burst_capacity) VALUES
('FREE', 10, 100, 1000, 'SLIDING_WINDOW', 15),
('PRO', 100, 10000, 100000, 'SLIDING_WINDOW', 150),
('ENTERPRISE', 1000, 100000, 1000000, 'TOKEN_BUCKET', 2000);

-- Insert default admin user (password: admin123)
INSERT INTO admin_users (username, email, password_hash, role) VALUES
('admin', 'admin@ratelimiter.com', '$2a$10$N9qo8uLOickgx2ZMRZoMyeIjZAgcfl7p92ldGxad68LJZdL17lhWy', 'SUPER_ADMIN');
