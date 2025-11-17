-- ============================================
-- Smart Warehouse System - MySQL Schema
-- ============================================

-- Drop existing tables
DROP TABLE IF EXISTS `audit_log`;
DROP TABLE IF EXISTS `inventory`;
DROP TABLE IF EXISTS `locations`;
DROP TABLE IF EXISTS `warehouses`;
DROP TABLE IF EXISTS `products`;
DROP TABLE IF EXISTS `user_role`;
DROP TABLE IF EXISTS `role_permission`;
DROP TABLE IF EXISTS `permissions`;
DROP TABLE IF EXISTS `roles`;
DROP TABLE IF EXISTS `users`;

-- ============================================
-- User Management Tables
-- ============================================

-- Users Table
CREATE TABLE `users` (
    `id` BIGINT AUTO_INCREMENT PRIMARY KEY,
    `username` VARCHAR(50) NOT NULL UNIQUE COMMENT '用戶名',
    `password` VARCHAR(255) NOT NULL COMMENT '密碼（BCrypt）',
    `email` VARCHAR(100) NOT NULL UNIQUE COMMENT '郵箱',
    `phone` VARCHAR(20) COMMENT '電話',
    `full_name` VARCHAR(100) NOT NULL COMMENT '全名',
    `enabled` BOOLEAN DEFAULT TRUE COMMENT '是否啟用',
    `account_non_locked` BOOLEAN DEFAULT TRUE COMMENT '帳號未鎖定',
    `failed_login_attempts` INT DEFAULT 0 COMMENT '登入失敗次數',
    `last_login_at` DATETIME COMMENT '最後登入時間',
    `last_login_ip` VARCHAR(45) COMMENT '最後登入IP',
    `created_at` DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '創建時間',
    `updated_at` DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新時間',
    `created_by` VARCHAR(50) COMMENT '創建者',
    `updated_by` VARCHAR(50) COMMENT '更新者',
    INDEX `idx_username` (`username`),
    INDEX `idx_email` (`email`),
    INDEX `idx_enabled` (`enabled`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='用戶表';

-- Roles Table
CREATE TABLE `roles` (
    `id` BIGINT AUTO_INCREMENT PRIMARY KEY,
    `role_name` VARCHAR(50) NOT NULL UNIQUE COMMENT '角色名稱',
    `role_code` VARCHAR(50) NOT NULL UNIQUE COMMENT '角色代碼',
    `description` VARCHAR(255) COMMENT '角色描述',
    `enabled` BOOLEAN DEFAULT TRUE COMMENT '是否啟用',
    `created_at` DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '創建時間',
    `updated_at` DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新時間',
    INDEX `idx_role_code` (`role_code`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='角色表';

-- Permissions Table
CREATE TABLE `permissions` (
    `id` BIGINT AUTO_INCREMENT PRIMARY KEY,
    `permission_name` VARCHAR(100) NOT NULL UNIQUE COMMENT '權限名稱',
    `permission_code` VARCHAR(100) NOT NULL UNIQUE COMMENT '權限代碼',
    `resource` VARCHAR(100) NOT NULL COMMENT '資源',
    `action` VARCHAR(50) NOT NULL COMMENT '操作（CREATE/READ/UPDATE/DELETE）',
    `description` VARCHAR(255) COMMENT '權限描述',
    `created_at` DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '創建時間',
    INDEX `idx_permission_code` (`permission_code`),
    INDEX `idx_resource_action` (`resource`, `action`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='權限表';

-- User-Role Association Table
CREATE TABLE `user_role` (
    `id` BIGINT AUTO_INCREMENT PRIMARY KEY,
    `user_id` BIGINT NOT NULL COMMENT '用戶ID',
    `role_id` BIGINT NOT NULL COMMENT '角色ID',
    `assigned_at` DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '分配時間',
    `assigned_by` VARCHAR(50) COMMENT '分配者',
    FOREIGN KEY (`user_id`) REFERENCES `users`(`id`) ON DELETE CASCADE,
    FOREIGN KEY (`role_id`) REFERENCES `roles`(`id`) ON DELETE CASCADE,
    UNIQUE KEY `uk_user_role` (`user_id`, `role_id`),
    INDEX `idx_user_id` (`user_id`),
    INDEX `idx_role_id` (`role_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='用戶角色關聯表';

-- Role-Permission Association Table
CREATE TABLE `role_permission` (
    `id` BIGINT AUTO_INCREMENT PRIMARY KEY,
    `role_id` BIGINT NOT NULL COMMENT '角色ID',
    `permission_id` BIGINT NOT NULL COMMENT '權限ID',
    `granted_at` DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '授權時間',
    FOREIGN KEY (`role_id`) REFERENCES `roles`(`id`) ON DELETE CASCADE,
    FOREIGN KEY (`permission_id`) REFERENCES `permissions`(`id`) ON DELETE CASCADE,
    UNIQUE KEY `uk_role_permission` (`role_id`, `permission_id`),
    INDEX `idx_role_id` (`role_id`),
    INDEX `idx_permission_id` (`permission_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='角色權限關聯表';

-- ============================================
-- Warehouse Management Tables
-- ============================================

-- Products Table
CREATE TABLE `products` (
    `id` BIGINT AUTO_INCREMENT PRIMARY KEY,
    `product_code` VARCHAR(50) NOT NULL UNIQUE COMMENT '商品編號',
    `product_name` VARCHAR(200) NOT NULL COMMENT '商品名稱',
    `category` VARCHAR(100) COMMENT '類別',
    `specification` VARCHAR(500) COMMENT '規格',
    `unit` VARCHAR(20) DEFAULT 'PCS' COMMENT '單位',
    `weight` DECIMAL(10, 3) COMMENT '重量（KG）',
    `volume` DECIMAL(10, 3) COMMENT '體積（M³）',
    `min_stock_level` DECIMAL(10, 2) DEFAULT 10 COMMENT '最低庫存水平',
    `max_stock_level` DECIMAL(10, 2) COMMENT '最高庫存水平',
    `active` BOOLEAN DEFAULT TRUE COMMENT '是否啟用',
    `created_at` DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '創建時間',
    `updated_at` DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新時間',
    `created_by` VARCHAR(50) COMMENT '創建者',
    `updated_by` VARCHAR(50) COMMENT '更新者',
    INDEX `idx_product_code` (`product_code`),
    INDEX `idx_product_name` (`product_name`),
    INDEX `idx_category` (`category`),
    INDEX `idx_active` (`active`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='商品表';

-- Warehouses Table
CREATE TABLE `warehouses` (
    `id` BIGINT AUTO_INCREMENT PRIMARY KEY,
    `warehouse_code` VARCHAR(50) NOT NULL UNIQUE COMMENT '倉庫編號',
    `warehouse_name` VARCHAR(200) NOT NULL COMMENT '倉庫名稱',
    `address` VARCHAR(500) COMMENT '地址',
    `contact_person` VARCHAR(100) COMMENT '聯絡人',
    `contact_phone` VARCHAR(20) COMMENT '聯絡電話',
    `total_capacity` DECIMAL(15, 2) COMMENT '總容量',
    `used_capacity` DECIMAL(15, 2) DEFAULT 0 COMMENT '已使用容量',
    `active` BOOLEAN DEFAULT TRUE COMMENT '是否啟用',
    `created_at` DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '創建時間',
    `updated_at` DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新時間',
    INDEX `idx_warehouse_code` (`warehouse_code`),
    INDEX `idx_active` (`active`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='倉庫表';

-- Locations Table
CREATE TABLE `locations` (
    `id` BIGINT AUTO_INCREMENT PRIMARY KEY,
    `warehouse_id` BIGINT NOT NULL COMMENT '倉庫ID',
    `location_code` VARCHAR(50) NOT NULL UNIQUE COMMENT '庫位編號',
    `zone` VARCHAR(20) COMMENT '區域',
    `aisle` VARCHAR(10) COMMENT '通道',
    `rack` VARCHAR(10) COMMENT '貨架',
    `level` VARCHAR(10) COMMENT '層級',
    `position` VARCHAR(10) COMMENT '位置',
    `capacity` DECIMAL(10, 2) COMMENT '容量',
    `occupied` DECIMAL(10, 2) DEFAULT 0 COMMENT '已佔用',
    `active` BOOLEAN DEFAULT TRUE COMMENT '是否啟用',
    `created_at` DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '創建時間',
    `updated_at` DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新時間',
    FOREIGN KEY (`warehouse_id`) REFERENCES `warehouses`(`id`) ON DELETE CASCADE,
    INDEX `idx_warehouse_id` (`warehouse_id`),
    INDEX `idx_location_code` (`location_code`),
    INDEX `idx_zone` (`zone`),
    INDEX `idx_active` (`active`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='庫位表';

-- Inventory Table
CREATE TABLE `inventory` (
    `id` BIGINT AUTO_INCREMENT PRIMARY KEY,
    `product_id` BIGINT NOT NULL COMMENT '商品ID',
    `location_id` BIGINT NOT NULL COMMENT '庫位ID',
    `quantity` DECIMAL(15, 2) NOT NULL DEFAULT 0 COMMENT '庫存數量',
    `reserved_quantity` DECIMAL(15, 2) NOT NULL DEFAULT 0 COMMENT '預留數量',
    `available_quantity` DECIMAL(15, 2) GENERATED ALWAYS AS (`quantity` - `reserved_quantity`) STORED COMMENT '可用數量',
    `batch_number` VARCHAR(100) COMMENT '批次號',
    `manufacture_date` DATE COMMENT '生產日期',
    `expiry_date` DATE COMMENT '到期日期',
    `last_inbound_at` DATETIME COMMENT '最後入庫時間',
    `last_outbound_at` DATETIME COMMENT '最後出庫時間',
    `last_stocktaking_at` DATETIME COMMENT '最後盤點時間',
    `updated_at` DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新時間',
    FOREIGN KEY (`product_id`) REFERENCES `products`(`id`) ON DELETE CASCADE,
    FOREIGN KEY (`location_id`) REFERENCES `locations`(`id`) ON DELETE CASCADE,
    UNIQUE KEY `uk_product_location_batch` (`product_id`, `location_id`, `batch_number`),
    INDEX `idx_product_id` (`product_id`),
    INDEX `idx_location_id` (`location_id`),
    INDEX `idx_batch_number` (`batch_number`),
    INDEX `idx_expiry_date` (`expiry_date`),
    INDEX `idx_available_quantity` (`available_quantity`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='庫存表';

-- Audit Log Table
CREATE TABLE `audit_log` (
    `id` BIGINT AUTO_INCREMENT PRIMARY KEY,
    `user_id` BIGINT COMMENT '用戶ID',
    `username` VARCHAR(50) COMMENT '用戶名',
    `action_type` VARCHAR(50) NOT NULL COMMENT '操作類型',
    `resource_type` VARCHAR(50) NOT NULL COMMENT '資源類型',
    `resource_id` VARCHAR(100) COMMENT '資源ID',
    `old_value` TEXT COMMENT '舊值（JSON）',
    `new_value` TEXT COMMENT '新值（JSON）',
    `ip_address` VARCHAR(45) COMMENT 'IP地址',
    `user_agent` VARCHAR(500) COMMENT 'User Agent',
    `success` BOOLEAN DEFAULT TRUE COMMENT '是否成功',
    `error_message` TEXT COMMENT '錯誤訊息',
    `created_at` DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '創建時間',
    FOREIGN KEY (`user_id`) REFERENCES `users`(`id`) ON DELETE SET NULL,
    INDEX `idx_user_id` (`user_id`),
    INDEX `idx_action_type` (`action_type`),
    INDEX `idx_resource_type` (`resource_type`),
    INDEX `idx_created_at` (`created_at`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='審計日誌表'
PARTITION BY RANGE (YEAR(created_at)) (
    PARTITION p2024 VALUES LESS THAN (2025),
    PARTITION p2025 VALUES LESS THAN (2026),
    PARTITION p2026 VALUES LESS THAN (2027),
    PARTITION p_future VALUES LESS THAN MAXVALUE
);

-- ============================================
-- Initial Data
-- ============================================

-- Insert Default Roles
INSERT INTO `roles` (`role_name`, `role_code`, `description`) VALUES
('系統管理員', 'ROLE_ADMIN', '系統最高權限管理員'),
('倉庫主管', 'ROLE_WAREHOUSE_MANAGER', '倉庫管理主管'),
('倉管員', 'ROLE_WAREHOUSE_OPERATOR', '倉庫操作員'),
('盤點員', 'ROLE_STOCKTAKER', '庫存盤點員'),
('查詢員', 'ROLE_VIEWER', '只讀查詢權限');

-- Insert Default Permissions
INSERT INTO `permissions` (`permission_name`, `permission_code`, `resource`, `action`, `description`) VALUES
-- Product Permissions
('商品-創建', 'PRODUCT_CREATE', 'PRODUCT', 'CREATE', '創建商品'),
('商品-查詢', 'PRODUCT_READ', 'PRODUCT', 'READ', '查詢商品'),
('商品-更新', 'PRODUCT_UPDATE', 'PRODUCT', 'UPDATE', '更新商品'),
('商品-刪除', 'PRODUCT_DELETE', 'PRODUCT', 'DELETE', '刪除商品'),

-- Warehouse Permissions
('倉庫-創建', 'WAREHOUSE_CREATE', 'WAREHOUSE', 'CREATE', '創建倉庫'),
('倉庫-查詢', 'WAREHOUSE_READ', 'WAREHOUSE', 'READ', '查詢倉庫'),
('倉庫-更新', 'WAREHOUSE_UPDATE', 'WAREHOUSE', 'UPDATE', '更新倉庫'),
('倉庫-刪除', 'WAREHOUSE_DELETE', 'WAREHOUSE', 'DELETE', '刪除倉庫'),

-- Location Permissions
('庫位-創建', 'LOCATION_CREATE', 'LOCATION', 'CREATE', '創建庫位'),
('庫位-查詢', 'LOCATION_READ', 'LOCATION', 'READ', '查詢庫位'),
('庫位-更新', 'LOCATION_UPDATE', 'LOCATION', 'UPDATE', '更新庫位'),
('庫位-刪除', 'LOCATION_DELETE', 'LOCATION', 'DELETE', '刪除庫位'),

-- Inventory Permissions
('庫存-查詢', 'INVENTORY_READ', 'INVENTORY', 'READ', '查詢庫存'),

-- Inbound Permissions
('入庫-執行', 'INBOUND_EXECUTE', 'INBOUND', 'EXECUTE', '執行入庫操作'),
('入庫-查詢', 'INBOUND_READ', 'INBOUND', 'READ', '查詢入庫記錄'),

-- Outbound Permissions
('出庫-執行', 'OUTBOUND_EXECUTE', 'OUTBOUND', 'EXECUTE', '執行出庫操作'),
('出庫-查詢', 'OUTBOUND_READ', 'OUTBOUND', 'READ', '查詢出庫記錄'),

-- Stocktaking Permissions
('盤點-執行', 'STOCKTAKING_EXECUTE', 'STOCKTAKING', 'EXECUTE', '執行盤點操作'),
('盤點-審核', 'STOCKTAKING_REVIEW', 'STOCKTAKING', 'REVIEW', '審核盤點結果'),
('盤點-查詢', 'STOCKTAKING_READ', 'STOCKTAKING', 'READ', '查詢盤點記錄'),

-- User Management Permissions
('用戶-創建', 'USER_CREATE', 'USER', 'CREATE', '創建用戶'),
('用戶-查詢', 'USER_READ', 'USER', 'READ', '查詢用戶'),
('用戶-更新', 'USER_UPDATE', 'USER', 'UPDATE', '更新用戶'),
('用戶-刪除', 'USER_DELETE', 'USER', 'DELETE', '刪除用戶'),

-- Role Management Permissions
('角色-管理', 'ROLE_MANAGE', 'ROLE', 'MANAGE', '管理角色'),

-- Audit Log Permissions
('審計-查詢', 'AUDIT_READ', 'AUDIT', 'READ', '查詢審計日誌');

-- Assign Permissions to ADMIN Role
INSERT INTO `role_permission` (`role_id`, `permission_id`)
SELECT r.id, p.id
FROM `roles` r, `permissions` p
WHERE r.role_code = 'ROLE_ADMIN';

-- Assign Permissions to WAREHOUSE_MANAGER Role
INSERT INTO `role_permission` (`role_id`, `permission_id`)
SELECT r.id, p.id
FROM `roles` r, `permissions` p
WHERE r.role_code = 'ROLE_WAREHOUSE_MANAGER'
  AND p.permission_code IN (
    'PRODUCT_READ', 'PRODUCT_UPDATE',
    'WAREHOUSE_READ', 'WAREHOUSE_UPDATE',
    'LOCATION_CREATE', 'LOCATION_READ', 'LOCATION_UPDATE', 'LOCATION_DELETE',
    'INVENTORY_READ',
    'INBOUND_EXECUTE', 'INBOUND_READ',
    'OUTBOUND_EXECUTE', 'OUTBOUND_READ',
    'STOCKTAKING_EXECUTE', 'STOCKTAKING_REVIEW', 'STOCKTAKING_READ',
    'USER_READ',
    'AUDIT_READ'
);

-- Assign Permissions to WAREHOUSE_OPERATOR Role
INSERT INTO `role_permission` (`role_id`, `permission_id`)
SELECT r.id, p.id
FROM `roles` r, `permissions` p
WHERE r.role_code = 'ROLE_WAREHOUSE_OPERATOR'
  AND p.permission_code IN (
    'PRODUCT_READ',
    'WAREHOUSE_READ',
    'LOCATION_READ',
    'INVENTORY_READ',
    'INBOUND_EXECUTE', 'INBOUND_READ',
    'OUTBOUND_EXECUTE', 'OUTBOUND_READ'
);

-- Assign Permissions to STOCKTAKER Role
INSERT INTO `role_permission` (`role_id`, `permission_id`)
SELECT r.id, p.id
FROM `roles` r, `permissions` p
WHERE r.role_code = 'ROLE_STOCKTAKER'
  AND p.permission_code IN (
    'PRODUCT_READ',
    'LOCATION_READ',
    'INVENTORY_READ',
    'STOCKTAKING_EXECUTE', 'STOCKTAKING_READ'
);

-- Assign Permissions to VIEWER Role
INSERT INTO `role_permission` (`role_id`, `permission_id`)
SELECT r.id, p.id
FROM `roles` r, `permissions` p
WHERE r.role_code = 'ROLE_VIEWER'
  AND p.permission_code LIKE '%_READ';

-- Insert Default Admin User (password: Admin@123)
INSERT INTO `users` (`username`, `password`, `email`, `full_name`, `created_by`)
VALUES ('admin', '$2a$10$N.zmdr9k7uOCQb376NoUnuTJ8iAt6Z5EHsM8lE9lBOsl7iAt6Z5', 'admin@warehouse.com', '系統管理員', 'SYSTEM');

-- Assign ADMIN Role to Admin User
INSERT INTO `user_role` (`user_id`, `role_id`, `assigned_by`)
SELECT u.id, r.id, 'SYSTEM'
FROM `users` u, `roles` r
WHERE u.username = 'admin' AND r.role_code = 'ROLE_ADMIN';

-- Insert Sample Warehouse
INSERT INTO `warehouses` (`warehouse_code`, `warehouse_name`, `address`, `contact_person`, `contact_phone`, `total_capacity`)
VALUES ('WH001', '中央倉庫', '台北市信義區信義路五段7號', '張經理', '02-1234-5678', 10000.00);

-- Insert Sample Locations
INSERT INTO `locations` (`warehouse_id`, `location_code`, `zone`, `aisle`, `rack`, `level`, `position`, `capacity`)
SELECT w.id, CONCAT('WH001-', z.zone, '-', a.aisle, '-', r.rack, '-', l.level, '-', p.position),
       z.zone, a.aisle, r.rack, l.level, p.position, 100.00
FROM `warehouses` w
CROSS JOIN (SELECT 'A' AS zone UNION SELECT 'B' UNION SELECT 'C') z
CROSS JOIN (SELECT '01' AS aisle UNION SELECT '02' UNION SELECT '03') a
CROSS JOIN (SELECT '01' AS rack UNION SELECT '02') r
CROSS JOIN (SELECT '01' AS level UNION SELECT '02' UNION SELECT '03') l
CROSS JOIN (SELECT '01' AS position UNION SELECT '02') p
WHERE w.warehouse_code = 'WH001'
LIMIT 50;

-- Insert Sample Products
INSERT INTO `products` (`product_code`, `product_name`, `category`, `specification`, `unit`, `weight`, `volume`, `min_stock_level`)
VALUES
('PROD-001', '筆記型電腦', '電子產品', 'Core i7, 16GB RAM, 512GB SSD', 'PCS', 2.500, 0.015, 5),
('PROD-002', '無線滑鼠', '電子配件', '2.4GHz, 1200DPI', 'PCS', 0.100, 0.001, 20),
('PROD-003', '機械鍵盤', '電子配件', '青軸, RGB背光', 'PCS', 1.200, 0.008, 10),
('PROD-004', '顯示器', '電子產品', '27吋, 4K, IPS', 'PCS', 5.500, 0.050, 5),
('PROD-005', '印表機', '辦公設備', '雷射, A4, 彩色', 'PCS', 18.000, 0.120, 3);
