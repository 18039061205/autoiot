# 设备带宽与 MQTT 接入

## 模块

| 模块 | 端口 | 职责 |
|---|---:|---|
| `autoiot-agent` | 无 | Java 17，Linux 实采或跨平台本地模拟 |
| `autoiot-server` | 8080 | 设备管理、Redis 设备缓存与布隆过滤器、MQTT 消费、在线状态、带宽入库、告警、ACK、清理 |

## MQTT Topic

```text
autoiot/v1/devices/{sn}/register
autoiot/v1/devices/{sn}/bandwidth
autoiot/v1/devices/{sn}/status
autoiot/v1/devices/{sn}/ack
```

- Agent 使用 QoS 1 发布注册、带宽和状态消息，并订阅自己的 ACK Topic。
- OpenAPI 使用 `$share/autoiot-openapi/` 共享订阅。
- 当前使用统一 MQTT 用户名和密码；后续可切换设备独立凭据，Topic 和消息格式不变。
- 时间使用 `Asia/Shanghai`，格式为 `yyyy-MM-dd HH:mm:ss.SSS`。

## 消息格式

注册：

```json
{
  "schemaVersion": 1,
  "messageId": "register:SN12345678901234:1797771600000",
  "sn": "SN12345678901234",
  "mac": "00:11:22:33:44:55",
  "privateIp": "192.168.1.20"
}
```

带宽：

```json
{
  "schemaVersion": 1,
  "messageId": "SN12345678901234:1797771900000",
  "sn": "SN12345678901234",
  "mac": "00:11:22:33:44:55",
  "uploadSpeed": 12.345,
  "collectTime": "2026-12-21 10:05:00.000",
  "receiveTime": "2026-12-21 10:05:00.023"
}
```

- `collectTime`：计划采样整点，必须落在 5 分钟整点。
- `receiveTime`：设备实际完成采样时间。
- `upload_time`：服务器接收时间，由服务端生成。
- `uploadSpeed`：平均上传速度，单位 Mbps，最多 3 位小数。
- `messageId = {sn}:{collectTimeEpochMillis}`。

ACK：

```json
{
  "messageId": "SN12345678901234:1797771900000",
  "success": true,
  "code": "OK",
  "message": "success",
  "serverTime": "2026-12-21 10:05:01.120"
}
```

## Agent

### Windows 本地模拟

在 autoiot_backend/autoiot-agent 下将 agent.local.properties.example 复制成 agent.local.properties（Git 已忽略）。配置测试 Broker、凭据和专用测试设备的 SN、MAC。示例只连接本机，需自行提供 MQTT Broker。不要复用运行中设备的 SN，相同客户端 ID 会导致原连接断开。

在 IDEA 运行 AgentApplication，工作目录选 Agent 模块目录，Program arguments 填 `--config agent.local.properties`。也可以在该目录打包后运行：

```powershell
java -jar target/autoiot-agent-1.0.0-SNAPSHOT.jar --config agent.local.properties
```

- 默认或显式 `agent.mode=linux` 使用原网卡采集。仅 `agent.mode=mock` 模拟网卡，SN 为 SN 加 14 位数字，MAC 支持冒号或短横线，注册 IP 固定为 127.0.0.1。
- 模拟数据通过真实 MQTT 上报，可更新设备状态和历史记录。Linux 与模拟模式连接后都发 ONLINE 和 register，此后每 heartbeat.interval.seconds 秒发 ONLINE（默认 30，允许 1 到 119），断线期间不缓存心跳。状态消息无应用 ACK。
- 每 5 分钟整点模拟 1 到 100 Mbps，沿用带宽应用 ACK 和重试。默认队列在用户目录 .autoiot-agent/mock 下按 Broker、MAC 和 SN 分隔。手动配置 queue.path 时请给每个模拟设备分配独立文件，勿与实采共用。

### 设备端采集

- 普通 Java 17，不使用 Spring Boot。
- 配置通过只读卷挂载到 `/etc/autoiot/agent.properties`。
- JVM：`-Xms32m -Xmx64m -XX:MaxMetaspaceSize=64m`。
- 容器建议内存上限 192 MiB。
- SQLite 队列：`/var/lib/autoiot-agent/queue.db`。
- 每设备最多 576 条、最多 2 天；满时删除最旧数据。
- 启动时立即建立计数器基线，第一次整点按实际时间差计算平均速度。
- 计数器回退、网卡变化或读取失败时仍记录该整点，速度为 0，并重建下一轮基线。
- 积压 1～20 条每 3 分钟发送一条；21～100 条每 2 分钟；101 条以上每分钟。
- QoS 1 + 应用 ACK；只有收到应用 ACK 才删除本地消息。
- 首次 MQTT 连接失败时每 5 秒重试，不影响本地准点采集；连接恢复或重连后发送注册消息。
- Last Will 发送离线消息；发送失败后的重试继续服从积压发送间隔。

## 缓存与在线状态

- 正常设备缓存 TTL：3600～4200 秒随机值。
- 空值缓存 TTL：5 分钟。
- 布隆过滤器：预期 100 万设备，误判率 1%。
- 项目启动时向现有布隆过滤器批量追加当前设备 SN，不删除原过滤器，避免 OpenAPI 并发查询时出现临时误判。
- Redis 设备 Key：`autoiot:device:sn:{sn}`。
- `device_status` 是生命周期状态，`online_status` 是在线状态。
- 弃用设备仍允许上线和上报。
- 服务端默认每 30 秒扫描，超过 2 分钟无有效注册、带宽或 ONLINE 消息时标记离线。收到 OFFLINE 立即标记离线。自定义心跳应短于超时且预留网络延迟。配置项为 autoiot.device-online.timeout-minutes 和 autoiot.device-online.check-interval-ms。
- dev 发布流程单独提供 autoiot-agent 构件。设备需替换 JAR 并重启，旧版仅靠 5 分钟带宽上报会误离线。升级期间可临时将服务端超时恢复为 15 分钟。
- 设备存在带宽历史时禁止删除，只能修改为弃用状态。

## 幂等

- Redis 分布式锁：`autoiot:bandwidth:lock:{messageId}`。
- 数据库唯一索引：`(device_id, collect_time)`。
- 重复消息返回成功 ACK，不重复入库。

## 告警

字典类型：`device_warning_type`。

```text
1 未知设备
2 SN/MAC不一致
```

- 告警表：`au_device_warning`。
- Redis 去重 Key：`autoiot:device:warning:dedup:{type}:{sn}`，TTL 24 小时且不刷新。
- Redis 最新告警 Key：`autoiot:device:warning:latest:{type}:{sn}`，TTL 24 小时。
- 滚动 24 小时内同一告警只插入数据库一次。
- 写库前同时查询数据库最近 24 小时记录，防止 Redis 重启后重复。
- 未知设备不 ACK。
- SN/MAC 不一致仍上线、写带宽、记录告警并 ACK。

## 数据保留

- 每天 `Asia/Shanghai 02:30` 清理超过 30 天的带宽数据。
- 每批删除 1,000 条，循环到没有过期数据。
- 使用 Redis 分布式锁防止多实例重复清理。
- 告警页面暂不实现。

## Agent 版本上报
AgentVersion.AGENT_VERSION 初始为 1.0.0。连接成功和每次 ONLINE 心跳都携带 agentVersion 字符串。
服务端保存合法三段版本并同步 Redis 快照。旧 Agent 缺字段、格式非法及 OFFLINE 消息均不清空已知版本；格式非法不影响在线判定。
版本显示为未知表示尚未收到合法版本。版本管理登记安装包 URL，本阶段不下载、上传或自动升级。
