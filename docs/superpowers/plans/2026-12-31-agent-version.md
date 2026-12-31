# Agent Version Management Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox syntax for tracking.

**Goal:** 管理员维护多设备类型 Agent 安装包版本，设备通过心跳报告实际版本。
**Architecture:** Spring Boot 增加版本 CRUD、Flyway 表列和事务校验。Agent 发布静态版本号，MQTT 消费同步数据库与缓存，Vue 管理页展示。
**Tech Stack:** Java 17、Spring Boot 3.2.5、MyBatis-Plus、MySQL、Redis、Vue 3、TypeScript、Element Plus、Playwright。
**Spec:** docs/superpowers/specs/2026-12-31-agent-version-design.md

## Global Constraints
- 表名 agent_version，业务 version 字符串，device_type 存 JSON 字符串数组。
- AgentVersion.AGENT_VERSION 初值 "1.0.0"，心跳字段 agentVersion。
- 版本号严格三段非负整数，禁止前导零，最长 32 字符。
- 相同版本记录的设备类型集合不得重叠。管理员独享版本 CRUD。
- 继承约定存在字段冲突，AgentVersion 实体显式维护审计字段并使用 lock_version 乐观锁，不修改全局 BaseEntity。
- 无自动升级、无文件上传，不提交真实凭据，不写共享测试资源。

## Review Focus
- 并发请求创建或编辑同版本的重叠类型，必须只有一个成功，见任务 1。
- 旧 Agent 缺少版本和非法版本不能清空已知版本或阻断原有在线判定，见任务 2。
- 类型重命名或删除不能造成版本类型展示失真，见任务 1、3。
- 普通用户直接调用管理接口仍必须被拒绝，见任务 1。
- 多选设备类型的长 ID 不得因 JS 数字精度丢失，见任务 1、3。

---

### Task 1: 版本表与管理员 API
**Files**
- Create autoiot_backend/autoiot-common/src/main/resources/db/migration/V5__agent_version_management.sql
- Create autoiot_backend/autoiot-server/src/main/java/com/autoiot/project/entity/AuAgentVersion.java
- Create autoiot_backend/autoiot-server/src/main/java/com/autoiot/project/domain/AgentVersionSaveDTO.java
- Create autoiot_backend/autoiot-server/src/main/java/com/autoiot/project/domain/AgentVersionQueryDTO.java
- Create autoiot_backend/autoiot-server/src/main/java/com/autoiot/project/domain/AgentVersionVO.java
- Create autoiot_backend/autoiot-server/src/main/java/com/autoiot/project/mapper/AuAgentVersionMapper.java
- Create autoiot_backend/autoiot-server/src/main/java/com/autoiot/project/service/AgentVersionService.java
- Create autoiot_backend/autoiot-server/src/main/java/com/autoiot/project/controller/AgentVersionController.java
- Modify autoiot_backend/autoiot-server/src/main/java/com/autoiot/project/mapper/AuDeviceTypeMapper.java
- Modify autoiot_backend/autoiot-server/src/main/java/com/autoiot/project/service/DeviceTypeService.java
- Test autoiot_backend/autoiot-server/src/test/java/com/autoiot/project/service/AgentVersionServiceTest.java
- Test autoiot_backend/autoiot-server/src/test/java/com/autoiot/project/service/AgentVersionDatabaseTest.java

**Interfaces**
Consumes ProjectSupport.requireAdmin() and existing device types.
Produces GET /project/agent-version/page, POST /project/agent-version, PUT /project/agent-version/{id}, DELETE /project/agent-version/{id}.
AgentVersionService.page(AgentVersionQueryDTO): IPage<AgentVersionVO>, create(AgentVersionSaveDTO): void, update(Long, AgentVersionSaveDTO): void, delete(Long): void.
Save DTO uses version:String, deviceTypeIds:List<Long>, url:String, remark:String. VO includes string-serialized id and deviceTypeIds, version, deviceTypeNames, url, remark, createdTime.

- [ ] Write tests rejectsNonAdmin, acceptsDisjointTypesForSameVersion, rejectsOverlappingTypes, validatesUrlAndVersion, clearsRemark, rejectsDeletedTypes. Test with 9007199254740993 ID.
- [ ] Run mvn -o -pl autoiot-server -am test -Dtest=AgentVersionServiceTest -Dsurefire.failIfNoSpecifiedTests=false. Expect missing service failure.
- [ ] Implement V5 and API using Result, BusinessException, existing pagination. Apply explicit row locks in ordered type-ID order and reread version row after locking. Keep changed lock order consistent with type deletion.
- [ ] Add isolated MySQL migration and concurrency tests. Two transactions writing overlapping types must yield one conflict. Repeat for concurrent update/delete and type deletion. Verify V1-V5 fresh migration and V4-to-V5 migration. Use disposable local MySQL only. If unavailable, report BLOCKED.
- [ ] Run focused tests and inspect audit-field auto-fill for explicit entity. Expect PASS.
- [ ] Review this task diff. Commit only after user authorizes commit.

### Task 2: 心跳上报与设备版本持久化
**Files**
- Create autoiot_backend/autoiot-agent/src/main/java/com/autoiot/agent/AgentVersion.java
- Modify autoiot_backend/autoiot-agent/src/main/java/com/autoiot/agent/MqttAgentClient.java
- Modify autoiot_backend/autoiot-server/src/main/java/com/autoiot/openapi/domain/DeviceStatusMessage.java
- Modify autoiot_backend/autoiot-server/src/main/java/com/autoiot/openapi/service/DeviceMessageService.java
- Modify autoiot_backend/autoiot-server/src/main/java/com/autoiot/openapi/entity/AuDevice.java
- Modify autoiot_backend/autoiot-server/src/main/java/com/autoiot/openapi/mapper/AuDeviceMapper.java
- Modify autoiot_backend/autoiot-server/src/main/java/com/autoiot/project/entity/AuDevice.java
- Modify autoiot_backend/autoiot-server/src/main/java/com/autoiot/project/domain/DeviceVO.java
- Modify autoiot_backend/autoiot-server/src/main/java/com/autoiot/project/service/DeviceService.java
- Modify device lookup/cache snapshot/support files located by rg --files -g '*DeviceCache*' -g 'DeviceLookupService.java'.
- Test autoiot_backend/autoiot-agent/src/test/java/com/autoiot/agent/AgentVersionTest.java
- Modify autoiot_backend/autoiot-server/src/test/java/com/autoiot/openapi/service/DeviceMessageServiceTest.java

**Interfaces**
Consumes V5.au_device.agent_version. Produces DeviceVO.agentVersion:String|null and DeviceCacheSnapshot.agentVersion:String|null.
ONLINE JSON adds agentVersion:String. AgentVersion.AGENT_VERSION is static final String.

- [ ] Write reportsVersionOnEveryOnline, persistsReportedVersion, missingVersionPreservesKnownValue, invalidVersionPreservesHeartbeat, offlinePreservesVersion and cacheRebuildPreservesVersion tests.
- [ ] Run focused Maven tests, expect missing field/behavior failures.
- [ ] Add constant and payload field. Persist only validated versions, retaining previous value for missing/invalid values. Update both device entity mappings, VO conversion, lookup, snapshot and cache write paths.
- [ ] Run focused tests and a loopback MQTT capture with mock Agent. Assert initial and subsequent ONLINE packets both contain 1.0.0. No shared MQTT writes.
- [ ] Document agentVersion compatibility in docs/device-bandwidth-mqtt.md and docs/project-device-api.md.
- [ ] Review this task diff. Commit only after user authorizes commit.

### Task 3: 管理页面与设备展示
**Files**
- Create autoiot_ui/src/api/agentVersion.ts
- Create autoiot_ui/src/views/AgentVersionManage.vue
- Modify autoiot_ui/src/api/device.ts
- Modify autoiot_ui/src/views/DeviceManage.vue
- Modify autoiot_ui/src/views/DeviceDetail.vue
- Modify autoiot_ui/src/router/index.ts
- Modify autoiot_ui/src/layouts/MainLayout.vue
- Modify autoiot_ui/e2e/core.spec.ts

**Interfaces**
Consumes task 1 APIs, fetchDeviceTypes() and task 2 DeviceVO.agentVersion.
Produces adminOnly /agent-version route and administrator menu 设备版本. TypeScript IDs stay string.

- [ ] Add Playwright cases adminCreatesAndEditsVersion, rejectsNonAdminRoute, displaysLongTypeIdsWithoutRounding, displaysUnknownDeviceVersion, rendersRenamedType, emptyAndFailedVersionList. Check remarks can be cleared and server conflict shows one message.
- [ ] Run new cases before implementation. Expect missing route/fields failures.
- [ ] Implement API wrappers, multi-select device types, version/url/remark form, paginated listing, delete confirmation and device version column/detail. Keep existing five-minute chart changes intact and separately attributable.
- [ ] Run npm run test:e2e. Expect all old/new cases PASS. Mock UI tests do not substitute for task 1 backend authorization tests.
- [ ] Update docs/project-device-api.md and docs/ui-regression.md for new contracts and cases.
- [ ] Review this task diff. Commit only after user authorizes commit.

### Task 4: AI Test 1 与交付
**Files**
- Update this plan with actual evidence and statuses.
**Interfaces**
Consumes tasks 1-3. Produces local acceptance report and reviewable diff.

- [ ] Review full diff against integration baseline for permissions, concurrency, Flyway, DTO/VO, cache compatibility and documentation.
- [ ] Run mvn -o test and mvn -o -DskipTests package in autoiot_backend. Expect PASS.
- [ ] Run npm audit --omit=dev --audit-level=high and npm run test:e2e in autoiot_ui. Expect zero high production vulnerabilities and PASS.
- [ ] Run Compose validation matching CI if Docker available. Run git diff --check, staged/untracked and sensitive-file checks. Mark unavailable checks BLOCKED.
- [ ] Report PASS/FAIL/BLOCKED/NOT RUN with test evidence. Do not label self-review independent.
- [ ] After explicit authorization, commit only task files, push feature branch and create draft PR against dev. Then AI Test 2 review and AI Test 3 actual current-head CI checks.
- [ ] Merge only when authorized. Warn dev merge triggers production deploy. After merge run AI Test 4 on merge revision independently of production verification.

## Execution ledger
- Ruling: 当前工作区保留五分钟刻度未提交改动，使用 codex/agent-version 分支开发；交付时单独从基线生成 DeviceDetail/core.spec 暂存内容，避免混入之前的图表调整。
- Ruling: 版本写入、更新、删除与设备类型删除，先对全部现存类型行按 ID 升序加锁，再锁版本记录。类型目录规模较小，统一锁顺序提高并发一致性，代价是版本写操作串行。
- 本地无 Docker，真实 MySQL 测试在 CI 的一次性 autoiot_test 容器运行，必须检查成功后才合并。
- 参数与权限测试先确认缺少实现而失败；页面用例在缺少路由时失败，再实施页面。心跳兼容用例补充后执行。

## Local verification evidence
- PASS Maven offline tests and package on clean staged snapshot. 84 discovered, 83 executed, 1 isolated MySQL test skipped due to missing local test environment.
- PASS npm production audit, zero vulnerabilities.
- PASS independent read-only reviewer found no actionable issues.
- PASS loopback MQTT capture, initial and periodic ONLINE report agentVersion 1.0.0, approximately 29.6 seconds apart.
- PASS clean-snapshot frontend build and 12 Playwright cases. Real MySQL/Compose CI gates pending; merge only after current-head CI passes.
