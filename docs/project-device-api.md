# 项目/设备模块接口清单

## 1. 通用约定

- 单体服务 `autoiot-server` 在 8080 端口提供 `/auth/**`、`/system/**`、`/project/**`。
- 所有接口除 `/auth/login` 外都需要请求头 `Authorization: Bearer <token>`。
- 服务验签后覆盖当前用户上下文请求头：`X-User-Id`、`X-User-Name`、`X-Is-Admin`。客户端提交的同名头会被移除。
- `/system/internal/**` 不对外提供；登录查询用户在进程内调用。
- 统一响应结构：

```json
{
  "code": 200,
  "message": "success",
  "data": {}
}
```

- `createdBy` / `updatedBy` / `createdTime` / `updatedTime` / `isDeleted` / `version` 由 `BaseEntity` 与 `AutoMetaObjectHandler` 自动填充，接口入参无需传。
- 业务表主键均由后端雪花算法生成，前端不传 `id`。

### 权限级别

| 级别 | 说明 |
|---|---|
| 管理员 | `X-Is-Admin=true`，可访问全部项目、设备、用户，拥有所有增删改权限 |
| 项目负责人 | 在 `au_project_user` 中 `project_role=1`。对本人负责项目可修改项目描述/状态、设备状态/项目备注，并执行绑定/解绑；其他已授权项目只读 |
| 项目编辑 | `project_role=2`，当前仅查看分配项目及设备，不具备写入权限 |
| 项目只读 | `project_role=3`，仅查看分配项目及设备 |

项目列表和项目下拉仅返回用户拥有成员关系的项目。用户即使负责其他项目，也不能因此查看未授权项目。

---

## 2. 通用字典接口

### 2.1 查询字典项

`GET /system/dict/items`

| 参数 | 类型 | 必填 | 说明 |
|---|---|---|---|
| dictType | string | 是 | `project_status` / `device_status` / `project_role` |

权限：所有已登录用户。

返回：`Result<DictItemVO[]>`

```json
{
  "dictType": "project_status",
  "dictCode": 1,
  "dictName": "运行中",
  "sort": 1
}
```

---

## 3. 用户与项目关联接口

### 3.1 项目负责人下拉

`GET /system/user/options`

| 参数 | 类型 | 必填 | 说明 |
|---|---|---|---|
| keyword | string | 否 | 按 nick_name 或 phone 模糊搜索 |

权限：管理员。返回 `nick_name - 电话` 格式的下拉数据。

返回：`Result<UserOptionVO[]>`

```json
{
  "id": "5",
  "nickName": "张三",
  "phone": "13800138000",
  "label": "张三 - 13800138000"
}
```

### 3.2 查询用户已分配项目（编辑用户时回显）

`GET /system/user/{id}/projects`

权限：管理员。

返回：`Result<ProjectRefVO[]>`

```json
{
  "projectId": "10",
  "projectName": "智慧园区",
  "projectRole": 1
}
```

> 该接口只用于回显。旧的 `PUT /system/user/{id}/projects` 手填项目ID+角色接口取消，项目分配统一并入用户新增/修改接口。

### 3.3 新增用户

`POST /system/user`

权限：管理员。

请求体 `UserSaveDTO` 新增字段：

| 字段 | 类型 | 必填 | 说明 |
|---|---|---|---|
| projectIds | string[] | 否 | 分配项目ID列表，可多选；保存时角色写入 `3只读` |

规则：
- 新用户分配的项目角色统一为 `3只读`。
- 电话、密码、确认密码、生日、管理员/启用开关校验保持现有规则。
- 新增用户的 `createdBy` / `updatedBy` 为当前管理员 ID。

### 3.4 修改用户

`PUT /system/user`

权限：管理员。

请求体在现有 `UserSaveDTO` 基础上带 `projectIds`。

规则：
- 已存在的 `project_role=1`（负责人）关系保持不变，不会被 `projectIds` 覆盖。
- 其他项目关联按 `projectIds` 重写，角色写入 `3只读`。
- 负责人关系由项目新增/修改接口维护。
- 不传密码时不修改密码；传密码时走复杂度与确认密码校验。

### 3.5 其他现有用户接口

以下用户分页、统计和管理接口仅管理员可访问；前端路由隐藏不能替代服务端权限校验。

| 方法 | 路径 | 说明 |
|---|---|---|
| GET | `/system/user/page` | 用户分页 |
| GET | `/system/user/check-name` | 用户名查重 |
| DELETE | `/system/user/{id}` | 删除用户（逻辑删除） |
| PUT | `/system/user/{id}/status` | 启用/停用 |
| GET | `/system/user/stats` | 用户总数 |

---

## 4. 项目管理接口

### 4.1 项目分页

`GET /project/page`

| 参数 | 类型 | 必填 | 说明 |
|---|---|---|---|
| projectName | string | 否 | 项目名称模糊查询 |
| projectStatus | int | 否 | 项目状态 |
| pageNum | int | 否 | 默认 1 |
| pageSize | int | 否 | 默认 10 |

权限：管理员看全部；普通用户只看 `au_project_user` 中分配给自己的项目。

返回：`Result<IPage<ProjectVO>>`

### 4.2 项目下拉（首页 / 设备绑定）

`GET /project/options`

| 参数 | 类型 | 必填 | 说明 |
|---|---|---|---|
| keyword | string | 否 | 项目名称模糊搜索 |

权限：管理员返回全部项目；普通用户返回自己被分配的项目。

返回：`Result<ProjectOptionVO[]>`

```json
{ "id": "10", "projectName": "智慧园区" }
```

### 4.3 项目详情

`GET /project/{id}`

权限：管理员或该项目成员。

返回：`Result<ProjectVO>`

### 4.4 新增项目

`POST /project`

权限：管理员。

请求体 `ProjectSaveDTO`：

| 字段 | 类型 | 必填 | 说明 |
|---|---|---|---|
| projectName | string | 是 | 项目名称，新增后不可修改 |
| projectDescription | string | 否 | 项目描述 |
| projectAddr | string | 否 | 项目地址 |
| projectStartTime | datetime | 是 | 格式 `YYYY-MM-DD HH:mm:ss` |
| projectStatus | int | 是 | 0未启动/1运行中/2暂停/3终止/4结束 |
| projectUserId | string | 是 | 项目负责人ID |

规则：
- 根据 `projectUserId` 查 `au_user.nick_name`，写入 `au_project.project_user_name`。
- 同时在 `au_project_user` 插入负责人关系：`project_role=1`。
- `createdBy` / `updatedBy` 自动写入当前管理员 ID。

### 4.5 修改项目

`PUT /project/{id}`

权限：管理员。

请求体同 `ProjectSaveDTO`，额外带 `id` 由路径提供。

规则：
- `projectName` 不可修改；若与库里不一致，返回参数错误。
- 修改负责人时：
  1. 删除原负责人 `project_role=1` 记录（或改为 `3只读`，按“保留可见性”处理）；
  2. 为新负责人新增/更新 `project_role=1`；
  3. 同步 `au_project.project_user_id / project_user_name`。
- 其他字段正常更新，`updatedBy` 自动写入。

### 4.6 删除项目

`DELETE /project/{id}`

权限：管理员。

规则：
- 若项目下仍存在设备（`au_device.device_project_id`），拒绝删除并提示先解绑设备。
- 无设备时，在同一事务中物理删除项目人员关系，再对项目执行逻辑删除。

### 4.7 项目成员查询（可选）

`GET /project/{id}/users`

权限：管理员或项目成员。

返回该项目下所有用户及角色：

```json
{
  "userId": "5",
  "nickName": "张三",
  "phone": "13800138000",
  "projectRole": 1
}
```

---

## 5. 设备类型接口

### 5.1 设备类型下拉

`GET /project/device-type/options`

权限：所有已登录用户。返回全部启用设备类型。

```json
{ "id": "3", "deviceTypeName": "温湿度传感器" }
```

### 5.2 新增设备类型

`POST /project/device-type`

权限：管理员。

请求体：`{ "deviceTypeName": "温湿度传感器" }`

规则：`device_type_name` 全局唯一。

### 5.3 修改设备类型

`PUT /project/device-type/{id}`

权限：管理员。

请求体：`{ "deviceTypeName": "新名称" }`

规则：改名时同步更新 `au_device.device_type_name`。

### 5.4 删除设备类型

`DELETE /project/device-type/{id}`

权限：管理员。

规则：若已有设备使用该类型，拒绝删除。

---

## 6. 设备管理接口

### 6.1 设备分页

`GET /project/device/page`

| 参数 | 类型 | 必填 | 说明 |
|---|---|---|---|
| projectId | string | 否 | 项目ID，首页选中项目后传入 |
| deviceStatus | int | 否 | 设备状态 |
| deviceTypeId | string | 否 | 设备类型 |
| deviceSn | string | 否 | SN 模糊查询 |
| pageNum | int | 否 | 默认 1 |
| pageSize | int | 否 | 默认 10 |

权限：
- 管理员：可传 `projectId` 过滤，不传则查全部。
- 普通用户：强制按当前选中项目过滤，只能看本项目设备。

返回：`Result<IPage<DeviceVO>>`

列表中的 `onlineStatus` 表示最近一次查询时的在线状态（1 在线、0 离线，缺失或异常时界面显示未知），独立于生命周期字段 `deviceStatus`。设备管理和项目设备列表均在重新查询时更新。

### 6.2 设备详情

`GET /project/device/{id}`

权限：管理员或该设备所属项目成员。

### 6.3 新增设备

`POST /project/device`

权限：管理员。

请求体 `DeviceSaveDTO`：

| 字段 | 类型 | 必填 | 说明 |
|---|---|---|---|
| deviceTypeId | string | 是 | 设备类型ID |
| deviceMac | string | 是 | MAC 地址，标准格式且全局唯一 |
| deviceStatus | int | 是 | 0弃用/1正常/2维修 |
| deviceProjectId | string | 否 | 部署项目ID |

规则：
- `deviceSn` 由后端生成：`SN + 10位秒级时间戳 + 4位随机数`，共 16 位，全局唯一，碰撞则重试。
- 前端不传 SN；SN 与 MAC 创建后均不可修改。
- 自动写入 `device_type_name`、`device_project_name` 冗余字段。

### 6.4 修改设备

`PUT /project/device/{id}`

权限：管理员。

可修改字段：`deviceTypeId`、`deviceStatus`、`deviceProjectId`。

规则：
- `deviceSn`、`deviceMac` 不可修改；若请求体包含且值不同，返回参数错误。
- 类型或项目变化时同步冗余名称字段。

### 6.5 删除设备

`DELETE /project/device/{id}`

权限：管理员。逻辑删除。

### 6.6 修改设备状态

`PUT /project/device/{id}/status`

权限：管理员；或设备所属项目负责人（`project_role=1`）。

请求体：`{ "deviceStatus": 2 }`

规则：项目负责人只能修改自己项目下的设备状态。

### 6.7 绑定设备到项目

`PUT /project/device/{id}/bind`

权限：管理员；或项目负责人。

请求体：`{ "projectId": "10" }`

规则：
- 项目负责人只能把设备绑定到自己负责的项目。
- 绑定成功后同步 `device_project_name`。

### 6.8 解绑设备

`PUT /project/device/{id}/unbind`

权限：管理员；或设备所属项目负责人。

规则：清空 `device_project_id` 与 `device_project_name`，设备保留。

### 6.9 未分配设备下拉

`GET /project/device/unbound/options`

权限：管理员；或项目负责人。

返回 `device_project_id is null` 的设备，供负责人绑定时选择。

未分配设备列表最多返回 100 条，避免无界查询。

---

## 7. 首页统计

### 7.1 项目统计

`GET /project/stats`

管理员返回全局统计；普通用户和项目负责人仅统计自己拥有成员关系的项目：

```json
{
  "projectCount": 12,
  "deviceCount": 86,
  "onlineCount": 70
}
```

### 7.2 用户统计

`GET /system/user/stats`

保持现有实现，返回用户总数。

---

## 8. 需补充的业务错误码建议

| 码值 | 常量 | 说明 |
|---|---|---|
| 2001 | PROJECT_NOT_FOUND | 项目不存在 |
| 2002 | PROJECT_NAME_LOCKED | 项目名称不可修改 |
| 2003 | PROJECT_HAS_REFERENCES | 项目下仍有设备或人员，禁止删除 |
| 3001 | DEVICE_TYPE_NOT_FOUND | 设备类型不存在 |
| 3002 | DEVICE_TYPE_IN_USE | 设备类型已被使用，禁止删除 |
| 3003 | DEVICE_SN_GENERATE_FAILED | SN 生成重试后仍重复 |
| 3004 | DEVICE_MAC_EXISTS | MAC 地址已存在 |
| 3005 | DEVICE_IMMUTABLE_FIELD | SN/MAC 不可修改 |
| 3006 | DEVICE_OUT_OF_SCOPE | 无权操作该设备 |

### 设备单日带宽
GET /project/device/{id}/bandwidth?date=YYYY-MM-DD。date 可省略，默认北京时间今天，仅允许今天及前六天。返回 collectTime、uploadSpeed 数组（Mbps），按采集时间升序，时间区间左闭右开。权限与设备详情一致，未授权用户不能读取带宽。无数据返回空数组。页面单日曲线保留缺失采样断点。

## Agent 版本管理
管理员接口 GET /project/agent-version/page（version、pageNum、pageSize）、POST /project/agent-version、PUT /project/agent-version/{id}、DELETE /project/agent-version/{id}。
保存字段 version、deviceTypeIds（字符串 ID 数组，1 至 100 项，服务端去重）、url（HTTP/HTTPS）、remark（可空，最多500字符）。version 最多32字符，三段非负整数且无前导零。返回增加 id（字符串）、deviceTypeNames、createdTime。
表 agent_version.device_type 为类型 ID JSON 字符串数组。同版本不同记录的类型集合不得重叠，冲突返回409。有效版本引用的类型禁止删除，名称动态读取。
实体业务 version 与锁字段 lock_version 分离。新增 V5 增量迁移增加版本表及 au_device.agent_version，不修改既有迁移。
设备接口新增 agentVersion，值为实际心跳上报版本，与安装包登记无强制关联。管理员才可管理版本记录。
