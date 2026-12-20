-- LEGACY: schema management has moved to Flyway migrations under
-- autoiot_backend/autoiot-common/src/main/resources/db/migration.
-- Do not use this file for new environments.

CREATE DATABASE IF NOT EXISTS autoiot DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci;
USE autoiot;

CREATE TABLE IF NOT EXISTS au_user (
    id              BIGINT       NOT NULL COMMENT '用户ID，雪花算法',
    user_name       VARCHAR(50)  NOT NULL COMMENT '用户登录名',
    password        VARCHAR(100) NOT NULL COMMENT 'BCrypt加密后密码',
    nick_name       VARCHAR(50)  DEFAULT NULL COMMENT '昵称',
    phone           VARCHAR(20)  DEFAULT NULL COMMENT '电话',
    birthday        DATE         DEFAULT NULL COMMENT '出生日期（原age改为生日）',
    is_admin        SMALLINT     NOT NULL DEFAULT 0 COMMENT '是否管理员：1是，0否',
    status          SMALLINT     NOT NULL DEFAULT 1 COMMENT '账号状态：1启用，0停用',
    is_deleted      TINYINT      NOT NULL DEFAULT 0 COMMENT '逻辑删除：1是，0否',
    version         INT          NOT NULL DEFAULT 0 COMMENT '乐观锁版本号',
    created_time    DATETIME(3)  NOT NULL COMMENT '创建时间',
    updated_time    DATETIME(3)  NOT NULL COMMENT '最后修改时间',
    created_by      BIGINT       DEFAULT NULL COMMENT '创建人ID',
    updated_by      BIGINT       DEFAULT NULL COMMENT '最后修改人ID',
    PRIMARY KEY (id),
    KEY idx_user_name (user_name),
    KEY idx_phone (phone),
    KEY idx_created_time (created_time)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='用户表';

CREATE TABLE IF NOT EXISTS au_project_user (
    id              BIGINT      NOT NULL COMMENT '主键，雪花算法',
    project_id      BIGINT      NOT NULL COMMENT '项目ID（项目表后续补充）',
    user_id         BIGINT      NOT NULL COMMENT '用户ID',
    project_role    SMALLINT    NOT NULL DEFAULT 2 COMMENT '项目内角色：0负责人，1编辑，2只读',
    is_deleted      TINYINT     NOT NULL DEFAULT 0 COMMENT '逻辑删除：1是，0否',
    version         INT         NOT NULL DEFAULT 0 COMMENT '乐观锁版本号',
    created_time    DATETIME(3) NOT NULL COMMENT '创建时间',
    updated_time    DATETIME(3) NOT NULL COMMENT '最后修改时间',
    created_by      BIGINT      DEFAULT NULL COMMENT '创建人ID',
    updated_by      BIGINT      DEFAULT NULL COMMENT '最后修改人ID',
    PRIMARY KEY (id),
    UNIQUE KEY uk_project_user (project_id, user_id),
    KEY idx_user_id (user_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='项目人员关联表';

INSERT INTO au_user
    (id, user_name, password, nick_name, phone, birthday, is_admin, status, is_deleted, version, created_time, updated_time, created_by, updated_by)
VALUES
    (1, 'admin', '$2b$10$RDrgNaepI54otKT1ZpexneZVQtHDbe6j3CQMqjCKDWhcNFfbJq6/i', '系统管理员', '13800000000', '1990-01-01', 1, 1, 0, 0, NOW(3), NOW(3), NULL, NULL);
