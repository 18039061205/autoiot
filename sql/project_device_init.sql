-- LEGACY: schema management has moved to Flyway migrations under
-- autoiot_backend/autoiot-common/src/main/resources/db/migration.
-- This script is retained for history. Do not run it again on an existing database.
-- =============================================================
-- 项目/设备模块初始化 SQL
-- 说明：
-- 1. 业务表 id 由后端雪花算法（BaseEntity.IdType.ASSIGN_ID）生成；
-- 2. 字典种子数据使用固定 ID，脚本可重复执行；
-- 3. 所有业务表统一继承 BaseEntity 的审计与逻辑删除字段；
-- 4. au_project_user 不新增 is_responsible，角色统一使用 project_role。
-- =============================================================

SET NAMES utf8mb4;
USE autoiot;

-- -------------------------------------------------------------
-- 1. 通用字典表
-- -------------------------------------------------------------
CREATE TABLE IF NOT EXISTS au_dict (
    id              BIGINT       NOT NULL COMMENT '字典类型ID，雪花算法',
    dict_type       VARCHAR(64)  NOT NULL COMMENT '字典类型编码，如 project_status',
    dict_name       VARCHAR(100) NOT NULL COMMENT '字典类型名称，如 项目状态',
    remark          VARCHAR(255) DEFAULT NULL COMMENT '备注',
    is_deleted      TINYINT      NOT NULL DEFAULT 0 COMMENT '逻辑删除：1是，0否',
    version         INT          NOT NULL DEFAULT 0 COMMENT '乐观锁版本号',
    created_time    DATETIME(3)  NOT NULL COMMENT '创建时间',
    updated_time    DATETIME(3)  NOT NULL COMMENT '最后修改时间',
    created_by      BIGINT       DEFAULT NULL COMMENT '创建人ID',
    updated_by      BIGINT       DEFAULT NULL COMMENT '最后修改人ID',
    PRIMARY KEY (id),
    UNIQUE KEY uk_dict_type (dict_type)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='字典类型表';

CREATE TABLE IF NOT EXISTS au_dict_item (
    id              BIGINT       NOT NULL COMMENT '字典项ID，雪花算法',
    dict_type       VARCHAR(64)  NOT NULL COMMENT '字典类型编码，关联 au_dict.dict_type',
    dict_code       INT          NOT NULL COMMENT '字典项编码',
    dict_name       VARCHAR(100) NOT NULL COMMENT '字典项名称',
    sort            INT          NOT NULL DEFAULT 0 COMMENT '排序值',
    status          SMALLINT     NOT NULL DEFAULT 1 COMMENT '状态：1启用，0停用',
    remark          VARCHAR(255) DEFAULT NULL COMMENT '备注',
    is_deleted      TINYINT      NOT NULL DEFAULT 0 COMMENT '逻辑删除：1是，0否',
    version         INT          NOT NULL DEFAULT 0 COMMENT '乐观锁版本号',
    created_time    DATETIME(3)  NOT NULL COMMENT '创建时间',
    updated_time    DATETIME(3)  NOT NULL COMMENT '最后修改时间',
    created_by      BIGINT       DEFAULT NULL COMMENT '创建人ID',
    updated_by      BIGINT       DEFAULT NULL COMMENT '最后修改人ID',
    PRIMARY KEY (id),
    UNIQUE KEY uk_dict_type_code (dict_type, dict_code),
    KEY idx_dict_type (dict_type)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='字典项表';

-- 字典类型：项目状态 / 设备状态 / 项目角色
INSERT INTO au_dict
    (id, dict_type, dict_name, remark, is_deleted, version, created_time, updated_time, created_by, updated_by)
VALUES
    (1, 'project_status', '项目状态', '0未启动 1运行中 2项目暂停 3项目终止 4项目结束', 0, 0, NOW(3), NOW(3), NULL, NULL),
    (2, 'device_status',  '设备状态', '0弃用 1正常 2维修', 0, 0, NOW(3), NOW(3), NULL, NULL),
    (3, 'project_role',   '项目角色', '1负责人 2编辑 3只读', 0, 0, NOW(3), NOW(3), NULL, NULL)
ON DUPLICATE KEY UPDATE
    dict_name = VALUES(dict_name),
    remark = VALUES(remark),
    updated_time = NOW(3);

-- 字典项
INSERT INTO au_dict_item
    (id, dict_type, dict_code, dict_name, sort, status, remark, is_deleted, version, created_time, updated_time, created_by, updated_by)
VALUES
    -- 项目状态
    (101, 'project_status', 0, '未启动',   0, 1, NULL, 0, 0, NOW(3), NOW(3), NULL, NULL),
    (102, 'project_status', 1, '运行中',   1, 1, NULL, 0, 0, NOW(3), NOW(3), NULL, NULL),
    (103, 'project_status', 2, '项目暂停', 2, 1, NULL, 0, 0, NOW(3), NOW(3), NULL, NULL),
    (104, 'project_status', 3, '项目终止', 3, 1, NULL, 0, 0, NOW(3), NOW(3), NULL, NULL),
    (105, 'project_status', 4, '项目结束', 4, 1, NULL, 0, 0, NOW(3), NOW(3), NULL, NULL),
    -- 设备状态
    (201, 'device_status', 0, '弃用', 0, 1, NULL, 0, 0, NOW(3), NOW(3), NULL, NULL),
    (202, 'device_status', 1, '正常', 1, 1, NULL, 0, 0, NOW(3), NOW(3), NULL, NULL),
    (203, 'device_status', 2, '维修', 2, 1, NULL, 0, 0, NOW(3), NOW(3), NULL, NULL),
    -- 项目角色
    (301, 'project_role', 1, '负责人', 0, 1, NULL, 0, 0, NOW(3), NOW(3), NULL, NULL),
    (302, 'project_role', 2, '编辑',   1, 1, NULL, 0, 0, NOW(3), NOW(3), NULL, NULL),
    (303, 'project_role', 3, '只读',   2, 1, NULL, 0, 0, NOW(3), NOW(3), NULL, NULL)
ON DUPLICATE KEY UPDATE
    dict_name = VALUES(dict_name),
    sort = VALUES(sort),
    status = VALUES(status),
    updated_time = NOW(3);

-- -------------------------------------------------------------
-- 2. 项目表
-- -------------------------------------------------------------
CREATE TABLE IF NOT EXISTS au_project (
    id                  BIGINT       NOT NULL COMMENT '项目ID，雪花算法',
    project_name        VARCHAR(100) NOT NULL COMMENT '项目名称，新增后不可修改',
    project_description VARCHAR(500) DEFAULT NULL COMMENT '项目描述',
    project_addr        VARCHAR(255) DEFAULT NULL COMMENT '项目地址',
    project_start_time  DATETIME(3)  NOT NULL COMMENT '项目启动时间，精确到秒',
    project_status      SMALLINT     NOT NULL DEFAULT 0 COMMENT '项目状态，关联字典 project_status：0未启动，1运行中，2暂停，3终止，4结束',
    project_user_id     BIGINT       NOT NULL COMMENT '项目负责人用户ID，关联 au_user.id',
    project_user_name   VARCHAR(50)  NOT NULL COMMENT '项目负责人姓名，冗余 au_user.nick_name',
    is_deleted          TINYINT      NOT NULL DEFAULT 0 COMMENT '逻辑删除：1是，0否',
    version             INT          NOT NULL DEFAULT 0 COMMENT '乐观锁版本号',
    created_time        DATETIME(3)  NOT NULL COMMENT '创建时间',
    updated_time        DATETIME(3)  NOT NULL COMMENT '最后修改时间',
    created_by          BIGINT       DEFAULT NULL COMMENT '创建人ID',
    updated_by          BIGINT       DEFAULT NULL COMMENT '最后修改人ID',
    PRIMARY KEY (id),
    KEY idx_project_name (project_name),
    KEY idx_project_status (project_status),
    KEY idx_project_user_id (project_user_id),
    KEY idx_created_time (created_time)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='项目表';

-- -------------------------------------------------------------
-- 3. 设备类型表
-- -------------------------------------------------------------
CREATE TABLE IF NOT EXISTS au_device_type (
    id              BIGINT       NOT NULL COMMENT '设备类型ID，雪花算法',
    device_type_name VARCHAR(100) NOT NULL COMMENT '设备类型名称',
    is_deleted      TINYINT      NOT NULL DEFAULT 0 COMMENT '逻辑删除：1是，0否',
    version         INT          NOT NULL DEFAULT 0 COMMENT '乐观锁版本号',
    created_time    DATETIME(3)  NOT NULL COMMENT '创建时间',
    updated_time    DATETIME(3)  NOT NULL COMMENT '最后修改时间',
    created_by      BIGINT       DEFAULT NULL COMMENT '创建人ID',
    updated_by      BIGINT       DEFAULT NULL COMMENT '最后修改人ID',
    PRIMARY KEY (id),
    UNIQUE KEY uk_device_type_name (device_type_name)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='设备类型表';

-- -------------------------------------------------------------
-- 4. 设备表
-- -------------------------------------------------------------
CREATE TABLE IF NOT EXISTS au_device (
    id                  BIGINT       NOT NULL COMMENT '设备ID，雪花算法',
    device_type_id      BIGINT       NOT NULL COMMENT '设备类型ID，关联 au_device_type.id',
    device_type_name    VARCHAR(100) NOT NULL COMMENT '设备类型名称，冗余字段，类型改名时同步',
    device_sn           VARCHAR(16)  NOT NULL COMMENT '设备编号：SN+10位秒级时间戳+4位随机数，共16位，全局唯一，创建后不可修改',
    device_mac          VARCHAR(17)  NOT NULL COMMENT '设备MAC地址，标准格式如 00:1A:2B:3C:4D:5E，全局唯一，创建后不可修改',
    device_status       SMALLINT     NOT NULL DEFAULT 1 COMMENT '设备状态，关联字典 device_status：0弃用，1正常，2维修',
    device_project_id   BIGINT       DEFAULT NULL COMMENT '设备归属项目ID，关联 au_project.id，可为空',
    device_project_name VARCHAR(100) DEFAULT NULL COMMENT '设备归属项目名称，冗余字段，项目改名/解绑时同步，可为空',
    project_remark      VARCHAR(200) DEFAULT NULL COMMENT '设备项目备注，最多200字',
    is_deleted          TINYINT      NOT NULL DEFAULT 0 COMMENT '逻辑删除：1是，0否',
    version             INT          NOT NULL DEFAULT 0 COMMENT '乐观锁版本号',
    created_time        DATETIME(3)  NOT NULL COMMENT '创建时间',
    updated_time        DATETIME(3)  NOT NULL COMMENT '最后修改时间',
    created_by          BIGINT       DEFAULT NULL COMMENT '创建人ID',
    updated_by          BIGINT       DEFAULT NULL COMMENT '最后修改人ID',
    PRIMARY KEY (id),
    UNIQUE KEY uk_device_sn (device_sn),
    UNIQUE KEY uk_device_mac (device_mac),
    KEY idx_device_type_id (device_type_id),
    KEY idx_device_project_id (device_project_id),
    KEY idx_device_status (device_status),
    KEY idx_created_time (created_time)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='设备表';

-- -------------------------------------------------------------
-- 5. 已有项目人员关联表：角色编码升级
-- -------------------------------------------------------------
-- 不新增 is_responsible 字段；负责人由 project_role = 1 标记。
ALTER TABLE au_project_user
    MODIFY COLUMN project_role SMALLINT NOT NULL DEFAULT 3
    COMMENT '项目内角色，关联字典 project_role：1负责人，2编辑，3只读';

-- 历史数据迁移：旧 0负责人 -> 1，旧 1编辑 -> 2，旧 2只读 -> 3
-- 注意执行顺序：先改大再改小，避免连锁误更新。
UPDATE au_project_user SET project_role = 3 WHERE project_role = 2;
UPDATE au_project_user SET project_role = 2 WHERE project_role = 1;
UPDATE au_project_user SET project_role = 1 WHERE project_role = 0;
UPDATE au_project_user SET project_role = 3 WHERE project_role NOT IN (1, 2, 3);
