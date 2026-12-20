-- LEGACY incremental patch. New environments use Flyway migrations.

SET NAMES utf8mb4;
USE autoiot;

ALTER TABLE au_device
    ADD COLUMN project_remark VARCHAR(200) DEFAULT NULL COMMENT '设备项目备注，最多200字' AFTER device_project_name;
