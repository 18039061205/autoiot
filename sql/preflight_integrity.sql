-- 只读预检：以下查询必须全部返回 0，才能安全执行完整性约束迁移。
USE autoiot;

SELECT 'active_user_duplicates' AS issue, COUNT(*) AS count
FROM (
    SELECT user_name
    FROM au_user
    WHERE is_deleted = 0
    GROUP BY user_name
    HAVING COUNT(*) > 1
) t;

SELECT 'normalized_mac_duplicates' AS issue, COUNT(*) AS count
FROM (
    SELECT UPPER(REPLACE(device_mac, '-', ':')) AS mac
    FROM au_device
    GROUP BY mac
    HAVING COUNT(*) > 1
) t;

SELECT 'orphan_project_user_project' AS issue, COUNT(*) AS count
FROM au_project_user pu
LEFT JOIN au_project p ON p.id = pu.project_id
WHERE p.id IS NULL;

SELECT 'orphan_project_user_user' AS issue, COUNT(*) AS count
FROM au_project_user pu
LEFT JOIN au_user u ON u.id = pu.user_id
WHERE u.id IS NULL;

SELECT 'orphan_project_leader' AS issue, COUNT(*) AS count
FROM au_project p
LEFT JOIN au_user u ON u.id = p.project_user_id
WHERE u.id IS NULL;

SELECT 'orphan_device_type' AS issue, COUNT(*) AS count
FROM au_device d
LEFT JOIN au_device_type dt ON dt.id = d.device_type_id
WHERE dt.id IS NULL;

SELECT 'orphan_device_project' AS issue, COUNT(*) AS count
FROM au_device d
LEFT JOIN au_project p ON p.id = d.device_project_id
WHERE d.device_project_id IS NOT NULL
  AND p.id IS NULL;

SELECT 'invalid_project_role' AS issue, COUNT(*) AS count
FROM au_project_user
WHERE project_role NOT IN (1, 2, 3);

SELECT 'invalid_project_status' AS issue, COUNT(*) AS count
FROM au_project
WHERE project_status NOT BETWEEN 0 AND 4;

SELECT 'invalid_device_status' AS issue, COUNT(*) AS count
FROM au_device
WHERE device_status NOT BETWEEN 0 AND 2;
