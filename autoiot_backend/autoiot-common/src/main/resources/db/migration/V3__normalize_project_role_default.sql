ALTER TABLE au_project_user
    MODIFY COLUMN project_role SMALLINT NOT NULL DEFAULT 3
    COMMENT '项目内角色：1负责人，2编辑，3只读';
