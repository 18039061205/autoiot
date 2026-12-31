package com.autoiot.project.service;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.mock;
import java.util.*;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.springframework.jdbc.datasource.DriverManagerDataSource;
import org.springframework.jdbc.datasource.DataSourceTransactionManager;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.support.TransactionTemplate;
import org.mybatis.spring.SqlSessionTemplate;
import org.flywaydb.core.Flyway;
import com.baomidou.mybatisplus.extension.spring.MybatisSqlSessionFactoryBean;
import com.baomidou.mybatisplus.core.MybatisConfiguration;
import com.baomidou.mybatisplus.core.config.GlobalConfig;
import com.autoiot.common.*;
import com.autoiot.project.mapper.*;
import com.autoiot.project.domain.*;

@EnabledIfEnvironmentVariable(named = "AUTOIOT_TEST_MYSQL_URL", matches = ".+")
class AgentVersionDatabaseTest {
    @Test
    void migratesAndSerializesOverlappingTypesWithRealMysql() throws Exception {
        String url = System.getenv("AUTOIOT_TEST_MYSQL_URL");
        assertTrue(url.contains("/autoiot_test"), "Only disposable autoiot_test database is allowed");
        var ds = new DriverManagerDataSource(url, "root", System.getenv("AUTOIOT_TEST_MYSQL_PASSWORD"));
        var flyway = Flyway.configure().dataSource(ds).locations("classpath:db/migration")
                .cleanDisabled(false).target("4").load();
        flyway.clean();
        try {
            flyway.migrate();
            Flyway.configure().dataSource(ds).locations("classpath:db/migration").load().migrate();
            var jdbc = new JdbcTemplate(ds);
            assertEquals(0, jdbc.queryForObject("SELECT COUNT(*) FROM agent_version", Integer.class));
            jdbc.update("INSERT INTO au_device_type (id, device_type_name, created_time, updated_time) VALUES (1, 'Linux', NOW(3), NOW(3)), (2, 'Windows', NOW(3), NOW(3))");
            var factory = new MybatisSqlSessionFactoryBean();
            factory.setDataSource(ds);
            var config = new MybatisConfiguration();
            config.setMapUnderscoreToCamelCase(true);
            factory.setConfiguration(config);
            var plugins = new com.baomidou.mybatisplus.extension.plugins.MybatisPlusInterceptor();
            plugins.addInnerInterceptor(new com.baomidou.mybatisplus.extension.plugins.inner.PaginationInnerInterceptor(
                    com.baomidou.mybatisplus.annotation.DbType.MYSQL));
            plugins.addInnerInterceptor(new com.baomidou.mybatisplus.extension.plugins.inner.OptimisticLockerInnerInterceptor());
            factory.setPlugins(plugins);
            var global = new GlobalConfig();
            global.setDbConfig(new GlobalConfig.DbConfig());
            global.setMetaObjectHandler(new AutoMetaObjectHandler());
            com.baomidou.mybatisplus.core.toolkit.GlobalConfigUtils.setGlobalConfig(config, global);
            config.addMapper(AuAgentVersionMapper.class);
            config.addMapper(AuDeviceTypeMapper.class);
            factory.setGlobalConfig(global);
            var session = new SqlSessionTemplate(factory.getObject());
            var mapper = session.getMapper(AuAgentVersionMapper.class);
            var types = session.getMapper(AuDeviceTypeMapper.class);
            var service = new AgentVersionService(mapper, types, mock(ProjectSupport.class));
            var tx = new TransactionTemplate(new DataSourceTransactionManager(ds));
            var gate = new CountDownLatch(1);
            var successes = new AtomicInteger();
            var conflicts = new AtomicInteger();
            var workers = Executors.newFixedThreadPool(2);
            try {
                var futures = new ArrayList<Future<?>>();
                for (int i = 0; i < 2; i++) futures.add(workers.submit(() -> {
                    try {
                        gate.await();
                        tx.executeWithoutResult(status -> service.create(input(List.of("1"))));
                        successes.incrementAndGet();
                    } catch (BusinessException e) {
                        assertEquals(ResultCode.CONFLICT, e.getCode()); conflicts.incrementAndGet();
                    } catch (InterruptedException e) { throw new RuntimeException(e); }
                }));
                gate.countDown();
                for (var future : futures) future.get(30, TimeUnit.SECONDS);
                assertEquals(1, successes.get()); assertEquals(1, conflicts.get());
            } finally { workers.shutdownNow(); }
            tx.executeWithoutResult(status -> service.create(input(List.of("2"))));
            jdbc.update("UPDATE au_device_type SET device_type_name='Linux renamed' WHERE id=1");
            var page = service.page(new AgentVersionQueryDTO());
            assertEquals(2, page.getTotal());
            assertTrue(page.getRecords().stream().anyMatch(row -> row.deviceTypeNames().contains("Linux renamed")));
            assertEquals(2, jdbc.queryForObject("SELECT COUNT(*) FROM agent_version WHERE is_deleted=0", Integer.class));
            assertNotNull(jdbc.queryForObject("SELECT created_time FROM agent_version LIMIT 1", java.sql.Timestamp.class));
            var id = jdbc.queryForObject("SELECT id FROM agent_version WHERE JSON_CONTAINS(device_type, JSON_QUOTE('1'))", Long.class);
            tx.executeWithoutResult(status -> service.update(id, input(List.of("1"))));
            assertEquals(1, jdbc.queryForObject("SELECT lock_version FROM agent_version WHERE id=?", Integer.class, id));
            assertNull(jdbc.queryForObject("SELECT remark FROM agent_version WHERE id=?", String.class, id));
            tx.executeWithoutResult(status -> assertThrows(BusinessException.class, () -> service.requireTypeUnused(1L)));
            tx.executeWithoutResult(status -> service.delete(id));
            assertEquals(1, jdbc.queryForObject("SELECT is_deleted FROM agent_version WHERE id=?", Integer.class, id));
            tx.executeWithoutResult(status -> service.create(input(List.of("1"))));
        } finally { flyway.clean(); }
        // Also prove a fresh V1-to-latest install.
        Flyway.configure().dataSource(ds).locations("classpath:db/migration").load().migrate();
        flyway.clean();
    }
    private AgentVersionSaveDTO input(List<String> ids) {
        var input = new AgentVersionSaveDTO();
        input.setVersion("1.0.0"); input.setDeviceTypeIds(ids);
        input.setUrl("https://example.com/agent.jar"); input.setRemark("");
        return input;
    }
}
