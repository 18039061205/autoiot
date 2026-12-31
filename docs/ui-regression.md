# AutoIOT 浏览器回归

在 autoiot_ui 目录首次执行 npm ci。Windows 有默认路径的 Edge 时直接使用，否则先执行 npx playwright install chromium。运行 npm run test:e2e 将重新构建前端并执行 Playwright。失败后在 test-results 中查看截图或用 npx playwright show-trace 打开对应 trace.zip。

测试使用独立的 127.0.0.1:4179 静态预览，端口冲突时拒绝复用。每条用例都有新浏览器上下文和内存接口，禁止外部 HTTP 请求，不使用开发代理。账号 admin、leader、editor、reader 分别代表管理员、负责人、编辑和只读。每条用例随机生成密码及令牌，不能用于真实登录。测试数据在用例结束时丢弃。

覆盖匿名访问、错误密码、管理员会话恢复与退出、项目权限、设备查询及解绑、管理页面拦截。测试不启动 Java 和中间件，不验证真实 JWT、SQL 或 MQTT。后端测试在 autoiot_backend 使用 mvn -o test。

PR 的 Frontend build 和发布的 build 都会用 Chromium 跑浏览器测试。失败阻止对应工作流继续。是否强制 PR 通过才能合并取决于 GitHub 分支保护。Superpowers 用于本地开发，CI 无需 AI 凭据。

## Agent 版本管理回归
agent-version.spec.ts 隔离模拟 API 验证管理员新增、设备类型多选、长 ID 保真、备注清空和删除，普通用户路由拒绝。后端权限及唯一性单独由 AgentVersionServiceTest 验证。
AgentVersionDatabaseTest 仅在 AUTOIOT_TEST_MYSQL_URL 指向专用 autoiot_test 数据库时运行，清理该隔离库，验证 V4 升级和全新安装、并发冲突、实际 Mapper 写入和逻辑删除。CI 提供一次性 MySQL 8.4 容器，不允许改指生产。
