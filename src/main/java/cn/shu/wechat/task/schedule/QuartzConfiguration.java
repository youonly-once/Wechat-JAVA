package cn.shu.wechat.task.schedule;

import lombok.extern.log4j.Log4j2;
import org.quartz.Scheduler;
import org.quartz.impl.StdSchedulerFactory;
import org.quartz.utils.ConnectionProvider;
import org.quartz.utils.DBConnectionManager;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.io.ClassPathResource;
import org.springframework.core.io.support.EncodedResource;
import org.springframework.jdbc.datasource.init.ScriptUtils;

import javax.sql.DataSource;
import java.nio.charset.StandardCharsets;
import java.sql.Connection;
import java.sql.SQLException;
import java.util.Properties;

/**
 * Quartz 调度器配置。
 * 使用 JDBCJobStore，把任务、触发器与调度状态持久化到 SQLite 的 QRTZ_* 表，
 * 表结构取自 Quartz 官方仓库的 SQLite 版本（resources/sql/quartz_tables_sqlite.sql）。
 * 业务配置与执行结果仍保存在 scheduled_task 表中。
 *
 * @author 舒新胜
 */
@Log4j2
@Configuration
public class QuartzConfiguration {

    /**
     * 调度器实例名，同时作为 QRTZ_* 表与执行日志表的 SCHED_NAME
     */
    public static final String SCHEDULER_NAME = "wechat-task-scheduler";

    /**
     * 注册到 Quartz 的数据源名称，连接实际由 Spring 数据源提供
     */
    private static final String DATA_SOURCE_NAME = "wechatTaskDataSource";

    private static final String TABLE_PREFIX = "QRTZ_";

    private static final String SCHEMA_SCRIPT = "sql/quartz_tables_sqlite.sql";

    @Bean(name = "wechatTaskScheduler", destroyMethod = "shutdown")
    public Scheduler wechatTaskScheduler(DataSource dataSource) throws Exception {
        initSchema(dataSource);
        registerDataSource(dataSource);

        Properties properties = new Properties();
        properties.setProperty("org.quartz.scheduler.instanceName", SCHEDULER_NAME);
        properties.setProperty("org.quartz.threadPool.threadCount", "4");
        properties.setProperty("org.quartz.threadPool.threadNamePrefix", "Wechat-Task-");

        properties.setProperty("org.quartz.jobStore.class", "org.quartz.impl.jdbcjobstore.JobStoreTX");
        properties.setProperty("org.quartz.jobStore.driverDelegateClass",
                SqliteDelegate.class.getName());
        properties.setProperty("org.quartz.jobStore.tablePrefix", TABLE_PREFIX);
        properties.setProperty("org.quartz.jobStore.dataSource", DATA_SOURCE_NAME);
        // JobDataMap 只存字符串（Bean 名称），以属性方式存储便于查看
        properties.setProperty("org.quartz.jobStore.useProperties", "true");
        // SQLite 不支持 SELECT ... FOR UPDATE，且并发事务写锁升级会失败，
        // 应用为单实例运行，使用 JVM 级锁串行化调度事务
        properties.setProperty("org.quartz.jobStore.lockHandler.class",
                "org.quartz.impl.jdbcjobstore.SimpleSemaphore");

        // 调度器由 ScheduledTaskManager 在任务装载完成后启动
        return new StdSchedulerFactory(properties).getScheduler();
    }

    /**
     * 初始化 Quartz 官方表结构，脚本内均为 IF NOT EXISTS，可重复执行
     */
    private void initSchema(DataSource dataSource) {
        try (Connection connection = dataSource.getConnection()) {
            ScriptUtils.executeSqlScript(connection,
                    new EncodedResource(new ClassPathResource(SCHEMA_SCRIPT), StandardCharsets.UTF_8));
            log.info("Quartz 持久化表已就绪");
        } catch (Exception e) {
            log.error("初始化 Quartz 持久化表失败，定时任务暂不可用", e);
        }
    }

    /**
     * 把 Spring 数据源注册给 Quartz，避免为同一个 SQLite 文件再建连接池
     */
    private void registerDataSource(DataSource dataSource) {
        DBConnectionManager.getInstance().addConnectionProvider(DATA_SOURCE_NAME, new ConnectionProvider() {
            @Override
            public Connection getConnection() throws SQLException {
                return dataSource.getConnection();
            }

            @Override
            public void shutdown() {
                // 连接由 Spring 数据源统一管理，此处不关闭
            }

            @Override
            public void initialize() {
                // 无需初始化
            }
        });
    }
}