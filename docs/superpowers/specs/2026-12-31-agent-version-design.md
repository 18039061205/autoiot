# Agent 版本管理设计

用户已确认管理员版本管理、Agent 心跳版本上报和设备版本展示。当前阶段编写实施计划，确认计划后实施。

## 数据与权限
表名 agent_version。字段 id BIGINT 雪花 ID、version VARCHAR(32)、device_type TEXT（JSON 字符串数组，元素为设备类型 ID）、url VARCHAR(2048)、remark VARCHAR(500)，以及项目审计、逻辑删除字段。由于 BaseEntity.version 为整数乐观锁，本实体显式声明审计字段，以 lock_version INT 配合 @Version，保留业务 version 字段。
版本号严格为三段非负整数，如 1.0.0，禁止空白、前导零和后缀。同版本允许不同类型使用不同 URL，但同版本的有效记录不得包含任何重叠类型。类型多选必填、去重、校验存活。新增或编辑事务中按 ID 升序锁定涉及的设备类型行，再检查重叠；更新和删除也锁定当前版本行，避免并发编辑覆盖。类型删除同样锁定类型行，拒绝删除被有效版本引用的类型。
URL 仅登记 HTTP/HTTPS 安装包地址，不由后端请求。备注可清空。仅管理员允许列表、新增、修改、删除，服务端独立检查。
新增 V5 Flyway 迁移，不修改 V1-V4。为 au_device 增加 agent_version VARCHAR(32) NULL。不添加自动升级或安装包上传。

## 协议与展示
新增 AgentVersion.java，public static final String AGENT_VERSION = "1.0.0"。每次 ONLINE 状态上报携带 agentVersion，包括连接后首次上报和定时心跳。服务端保存格式合法的 agentVersion，并更新设备缓存。缺失版本兼容旧 Agent，保留已知值；非法版本不覆盖已知值，仍允许原有在线心跳处理。OFFLINE 不清空版本。无需预先登记安装包即可上报实际运行版本。
设备列表和详情展示实际上报版本，未上报显示未知。管理员菜单新增设备版本页面，分页列表、版本筛选、设备类型多选、新增编辑删除。设备类型使用现有选项接口。HTTP 入参 deviceTypeIds 为 string[]，响应额外提供 deviceTypeNames；数据库 device_type 由服务端编码。

## 兼容与验收
类型改名后版本页面显示新名称。URL 以文本展示，避免自动请求或不安全链接。ID 均字符串序列化。
本地五分钟刻度改动和 AGENTS.md 保持独立，不纳入本功能交付。测试仅使用隔离资源。
应用回滚保留 V5 增量表列，不撤销已执行迁移。旧应用可忽略新增数据。上线需更新设备 Agent 才会上报版本。
