# AutoIOT 协作指南

本文件适用于仓库根目录及所有子目录。修改代码前先阅读相邻代码和接口文档；若文档与实现冲突，以当前可运行代码为准，并同步修正文档。

## 1. 项目概览

AutoIOT 是一个前后端分离的物联网项目、设备与用户管理后台：

- 前端：Vue 3、TypeScript、Vite、Element Plus、Pinia、Vue Router。
- 后端：Java 17、Spring Boot 3.2.5、Spring Cloud 2023.0.1、MyBatis-Plus、MySQL。
- 基础设施：MySQL、Redis；网关通过显式服务 URL 路由到各业务服务，不使用服务注册中心。
- 鉴权：JWT；网关验签并注入用户请求头；退出登录通过 Redis 黑名单实现。
- UI 与业务提示以简体中文为主。

### 服务与端口

| 模块 | 端口 | 职责 |
|---|---:|---|
| `autoiot-gateway` | 8080 | 统一入口、JWT 校验、路由转发、用户上下文注入 |
| `autoiot-auth` | 8081 | 登录、退出、当前用户信息、JWT 签发 |
| `autoiot-system` | 8082 | 用户、字典、内部用户查询 |
| `autoiot-project` | 8083 | 项目、设备、设备类型、统计 |
| `autoiot-openapi` | 8084 | MQTT 消费、带宽入库、在线状态、告警、清理 |
| `autoiot-agent` | 无 | Linux 设备端普通 Java MQTT 采集程序 |
| Vite 开发服务器 | 5173 | 前端开发，代理三个后端路由到 8080 |

## 2. 目录职责

| 路径 | 说明 |
|---|---|
| `autoiot_backend/pom.xml` | Maven 聚合父工程和统一版本管理 |
| `autoiot_backend/autoiot-common` | `Result`、错误码、异常处理、审计基类、用户上下文 |
| `autoiot_backend/autoiot-gateway` | Spring Cloud Gateway 与全局鉴权过滤器 |
| `autoiot_backend/autoiot-auth` | 登录、退出、JWT、Redis 令牌黑名单 |
| `autoiot_backend/autoiot-system` | 用户、字典、系统内部接口 |
| `autoiot_backend/autoiot-project` | 项目、设备类型、设备及统计 |
| `autoiot_backend/autoiot-openapi` | MQTT 消费与设备接入数据写入 |
| `autoiot_backend/autoiot-agent` | 普通 Java 17、Paho、SQLite 的设备端程序 |
| `autoiot_ui` | Vue 管理端 |
| `sql` | 基础表、项目/设备模块表和增量迁移 |
| `docs/project-device-api.md` | 项目/设备接口、权限与业务规则说明 |
| `nginx/conf.d/default.conf` | 前端静态资源与网关反向代理 |
| `docker-compose*.yml` | 本地或服务器基础设施编排 |

仓库当前没有 `README.md`，也没有项目级 Maven Wrapper。不要虚构尚未存在的启动脚本、测试脚本或部署镜像。

## 3. 常用命令

在执行修改前，先检查工作区状态，保留用户已有的未提交改动。

### 前端

```powershell
cd autoiot_ui
npm ci                 # node_modules 不存在或 lockfile 变化时
npm run dev            # http://localhost:5173
npm run build          # vue-tsc 类型检查 + Vite 生产构建
```

当前没有独立的前端单元测试或 lint 脚本。`npm run build` 是现有最低验证门槛。

### 后端

```powershell
cd autoiot_backend
mvn test
mvn -o test            # 本地依赖已缓存时，避免网络波动
mvn -pl autoiot-system,autoiot-auth -am test
mvn -DskipTests package
```

部分 Windows 环境未把 `mvn` 加入 `PATH`，项目又没有 wrapper。此时使用 IntelliJ IDEA 自带 Maven 或 IDE 的 Maven 面板，不要为此随意提交 `.mvn`/wrapper 文件。

当前自动化测试覆盖 `autoiot-auth`、`autoiot-system`、`autoiot-project`、`autoiot-openapi` 和 `autoiot-agent`。修改设备缓存、MQTT、队列或权限逻辑时必须继续补充测试。

### 基础设施

```powershell
docker compose -f docker-compose.yml up -d
```

`docker-compose.yml` 只启动 MySQL、Redis，不启动前后端。服务器编排使用显式 env 文件：

```powershell
docker compose --env-file .env -f docker-compose.server.yml up -d
```

本仓库没有前后端 Dockerfile；当前流程是在本机构建/运行应用，服务器版 compose 默认只承载中间件。

## 4. 后端约定

### 4.1 分层和命名

- 各业务模块保持 `controller / service / domain / entity / mapper / config` 结构。
- Controller 负责路由、参数绑定和统一 `Result` 返回，不承载复杂业务规则。
- Service 承担业务校验、权限判断、事务和 DTO/VO 转换。
- Mapper 当前均为继承 `BaseMapper` 的接口；需要自定义 SQL 时优先增加明确的 Mapper 方法。
- 请求 DTO 使用 `*DTO`，响应对象使用 `*VO`，数据库对象使用 `Au*` 实体并通过 `@TableName` 映射。
- 新增业务实体默认继承 `BaseEntity`，复用审计字段、逻辑删除和乐观锁；设备带宽、设备告警和 MQTT 死信表按保留策略不继承，使用显式雪花 ID 和业务时间字段。
- Java 使用 4 空格缩进，保持现有导入顺序和 UTF-8。

### 4.2 响应与异常

- HTTP/API 业务响应统一为 `Result<T>`：`{ code, message, data }`。
- 成功使用 `Result.ok(...)`。
- 预期业务失败抛出 `BusinessException` 并使用 `ResultCode`；不要返回无错误码的临时字符串响应。
- 参数校验消息使用中文，并保持 `GlobalExceptionHandler` 的统一处理。
- 新增错误码时先检查 `ResultCode` 是否已有语义相同的常量。
- 不要向接口返回堆栈、SQL、密钥、密码哈希或其他内部实现细节。

### 4.3 数据访问

- `BaseEntity` 的 ID 使用 MyBatis-Plus `ASSIGN_ID` 雪花算法，接口入参不需要传主键。
- `created*`、`updated*`、`isDeleted`、`version` 由 `AutoMetaObjectHandler` 和数据库默认值维护；除非有明确迁移理由，不要从请求 DTO 接收这些字段。
- 用户和业务实体默认逻辑删除；项目人员关系存在显式物理删除。删除逻辑必须显式审查，不能混淆两种语义。
- MyBatis-Plus 的 `updateById` 会忽略 `null` 字段。需要清空描述、备注、项目绑定等字段时，必须使用 `LambdaUpdateWrapper.set(..., null)` 或等价方式。
- `autoiot-system` 和 `autoiot-project` 都必须保留分页插件与乐观锁插件配置。新增使用 `selectPage` 或 `BaseEntity.version` 的服务模块时，先确认对应配置存在。
- 时间字段按 `Asia/Shanghai` 和 `DATETIME(3)` 处理，继续使用 `LocalDateTime` / `LocalDate`。

### 4.4 身份与权限

- 网关只放行 `/auth/login`；受保护请求需要 `Authorization: Bearer <token>`。
- 网关验签后注入 `X-User-Id`、`X-User-Name`、`X-Is-Admin`，业务服务通过 `UserContext` 读取身份。
- 不得信任客户端直接提交的 `X-User-*` 请求头。修改网关时，应先移除客户端传入的同名头再写入可信值。
- 前端菜单和按钮隐藏只是交互约束；所有权限必须在 Controller/Service 中再次校验。
- 管理员 (`is_admin=1`) 拥有全局管理权限。
- 项目角色编码固定为：`1=负责人`，`2=编辑`，`3=只读`。不要使用 `sql/init.sql` 旧注释中的 `0/1/2` 编码。
- 项目负责人对本人负责的项目可修改项目描述/状态、设备状态/项目备注，并执行绑定/解绑；其他已授权项目只读。
- 角色 `2` 和 `3` 只具备查看能力，不能仅凭“编辑”名称推断写入权限。
- 普通用户只能访问分配项目及对应设备；普通用户查询设备时必须提供可访问的项目。
- 项目分页、下拉和统计都只返回用户拥有成员关系的项目。负责人身份不会扩大项目可见范围。

### 4.5 关键业务规则

- 项目名称创建后不可修改；项目负责人变更时，新负责人写入 `project_role=1`，原负责人降为 `3`。
- 项目存在设备时禁止删除；无设备时，在同一事务中物理删除项目成员关系后再逻辑删除项目。
- 设备 SN 由后端生成，MAC 统一转大写；SN、MAC 创建后不可修改，且全局唯一。
- 设备类型改名时同步设备表中的冗余名称；类型正在使用时禁止删除。
- 设备未部署时，`device_project_id`、`device_project_name` 和 `project_remark` 应保持一致的空值状态。
- 设备存在带宽历史时禁止删除，只能将 `device_status` 修改为弃用。
- 设备缓存与布隆过滤器由 project 模块维护；OpenAPI 使用相同 Redis Key 查询。
- 带宽、告警和 MQTT 协议细节见 `docs/device-bandwidth-mqtt.md`。
- 用户密码使用 BCrypt 保存；新密码要求同时包含字母、数字和符号，长度为 7 到 72 个字节。
- 编辑用户不传密码时不得覆盖原密码；负责人关系由项目侧维护，用户表单分配的其他项目默认写为只读。

### 4.6 ID 与 JSON

- 数据库主键是 64 位雪花 ID，超出 JavaScript 安全整数范围。
- TypeScript 接口把 ID 定义为 `string`，公开 VO 中的 `Long` 通过 `ToStringSerializer` 输出为字符串。新增 ID 字段时必须保持该约定。
- 登录响应中的管理员字段必须序列化为 `isAdmin`。前端仍兼容历史 `admin` 字段，不要移除该兼容逻辑。

## 5. 前端约定

- 使用 Vue 3 Composition API、`<script setup lang="ts">`、Element Plus 和现有 Pinia store。
- TypeScript 使用单引号、无分号、2 空格缩进。
- 所有后端调用放在 `src/api/*.ts`，页面组件不要直接调用 Axios。
- API 返回类型使用统一 `Result<T>`；分页使用与 MyBatis-Plus `IPage` 对应的 `{ records, total, current, size }`。
- 请求错误由 `src/api/request.ts` 拦截器统一提示；页面捕获错误时不要再次弹出重复消息。
- 新增页面需同步 `src/router/index.ts`、`MainLayout.vue` 菜单及必要的 `public/adminOnly/projectAccess` 元信息。
- token、用户信息与当前项目保存在约定的 `localStorage` key 中；不要存明文密码或敏感资料。
- 复用全局类 `page-title`、`card`、`toolbar`、`pagination`、`form-tip`，避免为普通页面重复创建同义样式系统。
- 前端构建会打包 Element Plus，当前主 chunk 超过 500 kB 并产生 Vite 警告；除非任务明确要求性能优化，不要顺手引入无关构建改造。

## 6. API 约定

- 网关路由：`/auth/**`、`/system/**`、`/project/**`。
- 项目与设备接口的主要业务说明维护在 `docs/project-device-api.md`。
- 字典类型固定为 `project_status`、`device_status`、`project_role`、`device_warning_type`。
- 项目状态：`0` 未启动、`1` 运行中、`2` 暂停、`3` 终止、`4` 结束。
- 设备状态：`0` 弃用、`1` 正常、`2` 维修。
- 修改请求/响应字段时，同步更新后端 DTO/VO、前端 `src/api` 类型、页面使用点、接口文档和数据库字段。

文档存在滞后内容。例如文档仍写着统计接口“硬编码”，当前 `StatsController` 已改为真实查询；遇到冲突时要核对实现并更新文档。

## 7. 数据库与迁移

- Schema 的唯一来源是 `autoiot-common/src/main/resources/db/migration` 下的 Flyway 脚本。
- Flyway 固定使用 `11.20.3`，用于支持当前 MySQL 8.4。
- `system` 和 `project` 启动时都会自动执行迁移；Flyway 锁会保证并发启动时只有一个实例执行同一版本。
- 旧文件 `sql/init.sql`、`sql/project_device_init.sql`、`sql/alter_device_project_remark.sql` 只保留用于历史追溯，标记为 legacy，不应再用于新环境。
- 已执行的迁移文件不得修改，否则 Flyway checksum 校验会失败。任何 Schema 调整都必须新增后续版本。
- 生产环境区分应用账号和迁移账号，通过 `AUTOIOT_MYSQL_*` 与 `AUTOIOT_FLYWAY_*` 注入。
- 数据库当前包含唯一登录名、角色/状态检查约束和主要外键。修改关联删除逻辑时必须同时考虑外键和逻辑删除语义。
- `docker-compose.yml` 不再挂载手工 SQL 初始化文件；应用启动时由 Flyway 建表。
- 修改约束前先执行只读预检，确认不存在重复登录名、重复 MAC、悬空关联或非法状态。

## 8. 配置、安全与部署

- 配置通过环境变量注入。不得把密码、JWT secret、内部 API key、生产 IP、令牌或数据库 dump 提交到仓库。
- `.env.server.example` 和 `.env.app.example` 只能包含占位值；真实 `.env` 保持忽略。
- 五个 Spring Boot 模块都会自动尝试从当前目录、父目录或祖父目录导入 `.env[.properties]`。在仓库根目录、`autoiot_backend` 或各模块目录启动均可；若从仓库外启动，仍应显式注入环境变量。
- 网关通过 `AUTOIOT_AUTH_SERVICE_URL`、`AUTOIOT_SYSTEM_SERVICE_URL`、`AUTOIOT_PROJECT_SERVICE_URL` 配置下游地址；登录服务通过 `AUTOIOT_SYSTEM_SERVICE_URL` 调用系统服务。分布式部署时必须配置为下游进程实际可访问的完整 `http://host:port` 地址。
- 测试、构建和 mock 不应连接生产/共享 MySQL 或 Redis；确实需要联调时先确认环境，并在结束后清理测试数据。
- 业务服务当前暴露 8081、8082、8083；生产环境应只暴露网关，中间件和内部服务通过网络/防火墙隔离。
- `/system/internal/**` 使用 `X-Internal-Api-Key` 保护，并由网关显式拒绝公开访问；登录服务通过 Feign 拦截器注入 key。
- `system` 和 `project` 的全部业务路由都要求网关或可信服务注入 `X-Internal-Api-Key`。不得信任客户端身份头。
- 服务端权限是唯一权威；前端按钮和菜单隐藏仅用于改善体验。
- 服务器版 Nginx 使用 Vue Router history fallback，并把三个 API 前缀代理到宿主机 8080；前端必须先在本地构建出 `autoiot_ui/dist`。
- 本地 `docker-compose.yml` 的 Redis 未启用密码，`AUTOIOT_REDIS_PASSWORD` 应留空；服务器版 compose 启用密码，环境变量必须一致。
- 凭据轮换后必须结束旧 Java 进程并重新启动所有后端模块，旧连接池或旧 token 不会自动切换到新配置。
- `start-frontend.cmd` 使用脚本所在目录定位 `autoiot_ui`，可跨机器启动；仍然优先使用 `npm run dev` 便于观察终端输出。

## 9. 修改与验收清单

开始修改前：

- 检查 `git status`，不要覆盖或回退用户未提交的改动。
- 用 `rg` 查找同类实现和已有约定，优先复用。
- 涉及权限、数据库或接口字段时，同时阅读 Controller、Service、Mapper、SQL、前端 API 与页面。

完成修改前：

- 后端至少运行 `mvn -o test`；依赖缓存不可用时运行 `mvn test`。
- 前端至少运行 `npm run build`。
- 新增行为应有测试。纯 UI 调整至少验证加载、空数据、失败提示和权限展示。
- 接口契约变化需同步文档；数据库变化需提供可审阅的迁移脚本。
- 检查逻辑删除、空值更新、分页总数、乐观锁、管理员/负责人/普通用户三种角色。
- 检查日志和错误消息中不出现密码、JWT、凭据或敏感连接信息。
- 未经用户明确要求，不提交 commit、不推送、不部署、不对共享数据库执行写操作。

当前已知基线（2026-12-13）：

- `mvn -o test` 通过：8 个 Maven 模块成功，共 63 个测试；其中 common 1 个、auth 2 个、system 39 个、project 7 个、openapi 6 个、agent 8 个。
- `npm run build` 通过，同时存在非阻断的主 chunk 大小警告。
- Flyway 已在现有 MySQL 8.4 数据库执行到 V3，完整性预检、5 个外键、8 个检查约束、活跃用户名唯一索引和 `project_role` 默认值均已验证。
