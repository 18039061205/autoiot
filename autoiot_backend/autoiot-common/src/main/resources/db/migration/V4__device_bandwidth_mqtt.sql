ALTER TABLE au_device
    ADD COLUMN online_status TINYINT NOT NULL DEFAULT 0 COMMENT '在线状态：0离线，1在线' AFTER project_remark,
    ADD COLUMN private_ip VARCHAR(45) DEFAULT NULL COMMENT '设备私网IP' AFTER online_status,
    ADD COLUMN public_ip VARCHAR(45) DEFAULT NULL COMMENT '设备公网IP，预留' AFTER private_ip,
    ADD COLUMN last_online_time DATETIME(3) DEFAULT NULL COMMENT '最后在线时间' AFTER public_ip,
    ADD CONSTRAINT chk_device_online_status CHECK (online_status IN (0, 1));

CREATE TABLE au_device_bandwidth (
    id              BIGINT        NOT NULL COMMENT '带宽记录ID，雪花算法',
    device_id       BIGINT        NOT NULL COMMENT '设备ID',
    sn              VARCHAR(16)   NOT NULL COMMENT '设备SN快照',
    mac             VARCHAR(17)   NOT NULL COMMENT '设备MAC快照',
    upload_speed    DECIMAL(12,3) NOT NULL COMMENT '平均上传速度，Mbps',
    collect_time    DATETIME(3)   NOT NULL COMMENT '计划采样整点',
    receive_time    DATETIME(3)   NOT NULL COMMENT '设备实际完成采样时间',
    upload_time     DATETIME(3)   NOT NULL COMMENT '服务器接收时间',
    PRIMARY KEY (id),
    UNIQUE KEY uk_device_bandwidth_collect (device_id, collect_time),
    KEY idx_device_bandwidth_collect_time (collect_time),
    CONSTRAINT fk_device_bandwidth_device
        FOREIGN KEY (device_id) REFERENCES au_device (id)
        ON DELETE RESTRICT
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='设备带宽采集表';

CREATE TABLE au_device_warning (
    id              BIGINT       NOT NULL COMMENT '告警ID，雪花算法',
    device_id       BIGINT       DEFAULT NULL COMMENT '设备ID，未知设备为空',
    sn              VARCHAR(16)  NOT NULL COMMENT '设备SN',
    mac             VARCHAR(17)  NOT NULL COMMENT '设备MAC',
    warning_type    TINYINT      NOT NULL COMMENT '告警类型：1未知设备，2 SN/MAC不一致',
    warning_time    DATETIME(3)  NOT NULL COMMENT '服务器检测到告警的时间',
    PRIMARY KEY (id),
    KEY idx_device_warning_device_time (device_id, warning_time),
    KEY idx_device_warning_type_sn_time (warning_type, sn, warning_time),
    CONSTRAINT chk_device_warning_type CHECK (warning_type IN (1, 2)),
    CONSTRAINT fk_device_warning_device
        FOREIGN KEY (device_id) REFERENCES au_device (id)
        ON DELETE SET NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='设备接入告警表';

CREATE TABLE au_mqtt_dead_letter (
    id              BIGINT        NOT NULL COMMENT '死信ID，雪花算法',
    topic           VARCHAR(255)  NOT NULL COMMENT 'MQTT Topic',
    message_id      VARCHAR(128)  DEFAULT NULL COMMENT '消息ID',
    payload         MEDIUMTEXT    NOT NULL COMMENT '原始消息内容',
    error_type      VARCHAR(64)   NOT NULL COMMENT '错误类型',
    error_message   VARCHAR(500)  DEFAULT NULL COMMENT '错误说明',
    received_time   DATETIME(3)   NOT NULL COMMENT '服务器接收时间',
    PRIMARY KEY (id),
    KEY idx_mqtt_dead_letter_received_time (received_time)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='MQTT死信表';

INSERT INTO au_dict
    (id, dict_type, dict_name, remark, is_deleted, version, created_time, updated_time, created_by, updated_by)
VALUES
    (UUID_SHORT(), 'device_warning_type', '设备告警类型', '1未知设备 2 SN/MAC不一致', 0, 0, NOW(3), NOW(3), NULL, NULL)
ON DUPLICATE KEY UPDATE
    dict_name = VALUES(dict_name),
    remark = VALUES(remark),
    updated_time = NOW(3);

INSERT INTO au_dict_item
    (id, dict_type, dict_code, dict_name, sort, status, remark, is_deleted, version,
     created_time, updated_time, created_by, updated_by)
VALUES
    (UUID_SHORT(), 'device_warning_type', 1, '未知设备', 1, 1, NULL, 0, 0, NOW(3), NOW(3), NULL, NULL),
    (UUID_SHORT(), 'device_warning_type', 2, 'SN/MAC不一致', 2, 1, NULL, 0, 0, NOW(3), NOW(3), NULL, NULL)
ON DUPLICATE KEY UPDATE
    dict_name = VALUES(dict_name),
    sort = VALUES(sort),
    status = VALUES(status),
    updated_time = NOW(3);
