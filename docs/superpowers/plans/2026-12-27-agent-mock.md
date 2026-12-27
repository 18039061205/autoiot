# Agent 本地模拟实施计划
1. AgentConfigTest 先验证默认 Linux、错误配置拒绝、模拟身份和队列隔离。运行 mvn -o -pl autoiot-agent test，确认新增断言先失败。
2. 在 AgentConfig 和 AgentRuntime 实现配置、模拟采样及定时状态上报。更新示例与 MQTT 文档。
3. 运行 mvn -o test 和 mvn -o -DskipTests package，使用回环 MQTT 测试端验证注册、心跳和采样，完成仓库验收。
4. 验证两种模式 30 秒心跳与 DeviceMaintenanceScheduler 的 2 分钟超时、30 秒扫描。部署工作流单独上传 Agent JAR，确认服务端发布与设备更新相互独立。
