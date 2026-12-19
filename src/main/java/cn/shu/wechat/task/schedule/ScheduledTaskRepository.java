package cn.shu.wechat.task.schedule;

import com.alibaba.fastjson.JSON;
import jakarta.annotation.PostConstruct;
import lombok.extern.log4j.Log4j2;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.jdbc.support.KeyHolder;
import org.springframework.stereotype.Repository;

import java.sql.PreparedStatement;
import java.sql.Statement;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Locale;

/**
 * 定时任务配置持久化。
 * 使用 SQLite 表 scheduled_task 保存任务的 Cron、参数、启停状态与执行结果。
 * 同一个注解任务可以创建多份配置（参数不同），因此 bean_name 不唯一，任务之间以主键 id 区分。
 *
 * @author 舒新胜
 */
@Log4j2
@Repository
public class ScheduledTaskRepository {

    private static final DateTimeFormatter TIME_FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    private static final String TABLE_DEFINITION = """
            (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                bean_name TEXT NOT NULL,
                task_name TEXT NOT NULL,
                description TEXT,
                cron TEXT NOT NULL,
                params TEXT,
                enabled INTEGER NOT NULL DEFAULT 1,
                removed INTEGER NOT NULL DEFAULT 0,
                last_run_time TEXT,
                last_run_status TEXT,
                last_run_message TEXT,
                created_at TEXT,
                updated_at TEXT
            )
            """;

    private static final String CREATE_TABLE_SQL = "CREATE TABLE IF NOT EXISTS scheduled_task " + TABLE_DEFINITION;

    private static final RowMapper<ScheduledTask> ROW_MAPPER = (rs, rowNum) -> {
        ScheduledTask task = new ScheduledTask();
        task.setId(rs.getLong("id"));
        task.setBeanName(rs.getString("bean_name"));
        task.setTaskName(rs.getString("task_name"));
        task.setDescription(rs.getString("description"));
        task.setCron(rs.getString("cron"));
        String params = rs.getString("params");
        task.setParams(params == null || params.isBlank() ? List.of() : JSON.parseArray(params, String.class));
        task.setEnabled(rs.getInt("enabled") == 1);
        task.setRemoved(rs.getInt("removed") == 1);
        task.setLastRunTime(rs.getString("last_run_time"));
        task.setLastRunStatus(rs.getString("last_run_status"));
        task.setLastRunMessage(rs.getString("last_run_message"));
        task.setCreatedAt(rs.getString("created_at"));
        task.setUpdatedAt(rs.getString("updated_at"));
        return task;
    };

    private final JdbcTemplate jdbcTemplate;

    public ScheduledTaskRepository(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    @PostConstruct
    public void initTable() {
        try {
            jdbcTemplate.execute(CREATE_TABLE_SQL);
            addParamsColumnIfAbsent();
            removeBeanNameUniqueIfAbsent();
            log.info("定时任务配置表已就绪");
        } catch (Exception e) {
            log.error("初始化定时任务配置表失败", e);
        }
    }

    /**
     * 老库升级：早期版本 bean_name 带唯一约束，导致同一个任务只能创建一份配置。
     * SQLite 不支持直接删除约束，这里重建表并搬迁数据。
     */
    private void removeBeanNameUniqueIfAbsent() {
        try {
            String sql = jdbcTemplate.queryForObject(
                    "SELECT sql FROM sqlite_master WHERE type = 'table' AND name = 'scheduled_task'", String.class);
            if (sql == null || !sql.toUpperCase(Locale.ROOT).contains("UNIQUE")) {
                return;
            }
            // 先建新表并搬迁数据，确认条数一致后再替换旧表，避免迁移中断丢配置
            jdbcTemplate.execute("DROP TABLE IF EXISTS scheduled_task_new");
            jdbcTemplate.execute("CREATE TABLE scheduled_task_new " + TABLE_DEFINITION);
            jdbcTemplate.execute("""
                    INSERT INTO scheduled_task_new
                        (id, bean_name, task_name, description, cron, params, enabled, removed,
                         last_run_time, last_run_status, last_run_message, created_at, updated_at)
                    SELECT id, bean_name, task_name, description, cron, params, enabled, removed,
                           last_run_time, last_run_status, last_run_message, created_at, updated_at
                    FROM scheduled_task
                    """);
            Long originCount = jdbcTemplate.queryForObject("SELECT COUNT(*) FROM scheduled_task", Long.class);
            Long copiedCount = jdbcTemplate.queryForObject("SELECT COUNT(*) FROM scheduled_task_new", Long.class);
            if (originCount == null || !originCount.equals(copiedCount)) {
                throw new IllegalStateException("定时任务配置搬迁条数不一致，已保留原表");
            }
            jdbcTemplate.execute("DROP TABLE scheduled_task");
            jdbcTemplate.execute("ALTER TABLE scheduled_task_new RENAME TO scheduled_task");
            log.info("定时任务配置表已升级：同一任务允许创建多份配置");
        } catch (Exception e) {
            log.error("升级定时任务配置表失败", e);
        }
    }

    /**
     * 老库升级：scheduled_task 早期版本没有 params 列，SQLite 不支持 ADD COLUMN IF NOT EXISTS，
     * 这里用一次空查询探测列是否存在
     */
    private void addParamsColumnIfAbsent() {
        try {
            jdbcTemplate.query("SELECT params FROM scheduled_task WHERE 1 = 0", ROW_MAPPER);
        } catch (Exception e) {
            jdbcTemplate.execute("ALTER TABLE scheduled_task ADD COLUMN params TEXT");
            log.info("定时任务配置表已新增 params 列");
        }
    }

    public List<ScheduledTask> findAllByBeanName(String beanName) {
        return jdbcTemplate.query(
                "SELECT * FROM scheduled_task WHERE bean_name = ? ORDER BY id", ROW_MAPPER, beanName);
    }

    public ScheduledTask findById(long id) {
        List<ScheduledTask> tasks = jdbcTemplate.query(
                "SELECT * FROM scheduled_task WHERE id = ?", ROW_MAPPER, id);
        return tasks.isEmpty() ? null : tasks.get(0);
    }

    /**
     * 查询任务配置
     *
     * @param includeRemoved 是否包含已被移除的任务
     */
    public List<ScheduledTask> findAll(boolean includeRemoved) {
        String sql = includeRemoved
                ? "SELECT * FROM scheduled_task ORDER BY id"
                : "SELECT * FROM scheduled_task WHERE removed = 0 ORDER BY id";
        return jdbcTemplate.query(sql, ROW_MAPPER);
    }

    /**
     * 新增任务配置
     *
     * @return 新配置的主键 ID
     */
    public long insert(ScheduledTask task) {
        String now = now();
        KeyHolder keyHolder = new GeneratedKeyHolder();
        jdbcTemplate.update(connection -> {
            PreparedStatement statement = connection.prepareStatement("""
                    INSERT INTO scheduled_task
                        (bean_name, task_name, description, cron, params, enabled, removed, created_at, updated_at)
                    VALUES (?, ?, ?, ?, ?, ?, 0, ?, ?)
                    """, Statement.RETURN_GENERATED_KEYS);
            statement.setString(1, task.getBeanName());
            statement.setString(2, task.getTaskName());
            statement.setString(3, task.getDescription());
            statement.setString(4, task.getCron());
            statement.setString(5, toJson(task.getParams()));
            statement.setInt(6, task.isEnabled() ? 1 : 0);
            statement.setString(7, now);
            statement.setString(8, now);
            return statement;
        }, keyHolder);
        Number key = keyHolder.getKey();
        if (key == null) {
            throw new IllegalStateException("创建定时任务配置失败：未获取到任务 ID");
        }
        return key.longValue();
    }

    /**
     * 同步代码中注解声明的名称与描述，不覆盖用户配置的 Cron 与启停状态
     */
    public void updateMeta(long id, String taskName, String description) {
        jdbcTemplate.update("UPDATE scheduled_task SET task_name = ?, description = ?, updated_at = ? WHERE id = ?",
                taskName, description, now(), id);
    }

    public void updateConfig(long id, String cron, String description, boolean enabled, List<String> params) {
        jdbcTemplate.update("""
                        UPDATE scheduled_task
                        SET cron = ?, description = ?, params = ?, enabled = ?, updated_at = ?
                        WHERE id = ?
                        """,
                cron, description, toJson(params), enabled ? 1 : 0, now(), id);
    }

    public void markRemoved(long id) {
        jdbcTemplate.update("UPDATE scheduled_task SET removed = 1, updated_at = ? WHERE id = ?", now(), id);
    }

    public void updateExecution(long id, String runTime, String status, String message) {
        jdbcTemplate.update("""
                        UPDATE scheduled_task
                        SET last_run_time = ?, last_run_status = ?, last_run_message = ?, updated_at = ?
                        WHERE id = ?
                        """,
                runTime, status, message, now(), id);
    }

    private String now() {
        return LocalDateTime.now().format(TIME_FORMATTER);
    }

    private String toJson(List<String> params) {
        return JSON.toJSONString(params == null ? List.of() : params);
    }
}
