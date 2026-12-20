ALTER TABLE au_user
    ADD COLUMN active_user_name VARCHAR(50)
        GENERATED ALWAYS AS (CASE WHEN is_deleted = 0 THEN user_name ELSE NULL END) STORED,
    ADD UNIQUE KEY uk_user_active_name (active_user_name),
    ADD CONSTRAINT chk_user_admin CHECK (is_admin IN (0, 1)),
    ADD CONSTRAINT chk_user_status CHECK (status IN (0, 1)),
    ADD CONSTRAINT chk_user_deleted CHECK (is_deleted IN (0, 1));

ALTER TABLE au_project_user
    ADD CONSTRAINT chk_project_role CHECK (project_role IN (1, 2, 3)),
    ADD CONSTRAINT fk_project_user_project
        FOREIGN KEY (project_id) REFERENCES au_project (id),
    ADD CONSTRAINT fk_project_user_user
        FOREIGN KEY (user_id) REFERENCES au_user (id);

ALTER TABLE au_project
    ADD CONSTRAINT chk_project_status CHECK (project_status BETWEEN 0 AND 4),
    ADD CONSTRAINT chk_project_deleted CHECK (is_deleted IN (0, 1)),
    ADD CONSTRAINT fk_project_leader
        FOREIGN KEY (project_user_id) REFERENCES au_user (id);

ALTER TABLE au_device
    MODIFY COLUMN device_mac VARCHAR(17) NOT NULL COMMENT '设备MAC地址，统一使用冒号分隔',
    ADD CONSTRAINT chk_device_status CHECK (device_status BETWEEN 0 AND 2),
    ADD CONSTRAINT chk_device_deleted CHECK (is_deleted IN (0, 1)),
    ADD CONSTRAINT fk_device_type
        FOREIGN KEY (device_type_id) REFERENCES au_device_type (id),
    ADD CONSTRAINT fk_device_project
        FOREIGN KEY (device_project_id) REFERENCES au_project (id);

UPDATE au_device
SET device_mac = UPPER(REPLACE(device_mac, '-', ':'))
WHERE device_mac LIKE '%-%';
