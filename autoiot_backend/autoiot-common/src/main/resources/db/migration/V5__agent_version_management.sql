ALTER TABLE au_device ADD COLUMN agent_version VARCHAR(32) DEFAULT NULL COMMENT 'Agent实际运行版本';
CREATE TABLE agent_version (
 id BIGINT NOT NULL PRIMARY KEY,
 version VARCHAR(32) NOT NULL,
 device_type TEXT NOT NULL,
 url VARCHAR(2048) NOT NULL,
 remark VARCHAR(500) DEFAULT NULL,
 created_time DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
 updated_time DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
 created_by BIGINT DEFAULT NULL,
 updated_by BIGINT DEFAULT NULL,
 is_deleted TINYINT NOT NULL DEFAULT 0,
 lock_version INT NOT NULL DEFAULT 0,
 KEY idx_agent_version (version, is_deleted),
 CONSTRAINT chk_agent_version_types CHECK (JSON_VALID(device_type) AND JSON_TYPE(CAST(device_type AS JSON)) = 'ARRAY')
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='Agent安装包版本';
