package cn.shu.wechat.task.schedule;

import com.alibaba.fastjson.JSON;
import jakarta.annotation.PostConstruct;
import lombok.extern.log4j.Log4j2;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;

/**
 * 定时任务配置持久化。
 * 使用 SQLite 表 scheduled_task 保存任务的 Cron、启停状态与执行结果。
 *
 * @author 舒新胜
 */
@Log4j2
@Repository
public class ScheduledTaskRepository {

    private static final DateTimeFormatter TIME_FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    private static final String CREATE_TABLE_SQL = """
            CREATE TABLE IF NOT EXISTS scheduled_task (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                bean_name TEXT NOT NULL UNIQUE,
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
            log.info("定时任务配置表已就绪");
        } catch (Exception e) {
            log.error("初始化定时任务配置表失败", e);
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

    public ScheduledTask findByBeanName(String beanName) {
        List<ScheduledTask> tasks = jdbcTemplate.query(
                "SELECT * FROM scheduled_task WHERE bean_name = ?", ROW_MAPPER, beanName);
        return tasks.isEmpty() ? null : tasks.get(0);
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

    public void insert(ScheduledTask task) {
        String now = now();
        jdbcTemplate.update("""
                        INSERT INTO scheduled_task
                            (bean_name, task_name, description, cron, params, enabled, removed, created_at, updated_at)
                        VALUES (?, ?, ?, ?, ?, ?, 0, ?, ?)
                        """,
                task.getBeanName(), task.getTaskName(), task.getDescription(), task.getCron(),
                toJson(task.getParams()), task.isEnabled() ? 1 : 0, now, now);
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

    public void restore(long id, String cron, String description, boolean enabled, List<String> params) {
        jdbcTemplate.update("""
                        UPDATE scheduled_task
                        SET cron = ?, description = ?, params = ?, enabled = ?, removed = 0, updated_at = ?
                        WHERE id = ?
                        """,
                cron, description, toJson(params), enabled ? 1 : 0, now(), id);
    }

    public void updateExecution(String beanName, String runTime, String status, String message) {
        jdbcTemplate.update("""
                        UPDATE scheduled_task
                        SET last_run_time = ?, last_run_status = ?, last_run_message = ?, updated_at = ?
                        WHERE bean_name = ?
                        """,
                runTime, status, message, now(), beanName);
    }

    private String now() {
        return LocalDateTime.now().format(TIME_FORMATTER);
    }

    private String toJson(List<String> params) {
        return JSON.toJSONString(params == null ? List.of() : params);
    }
}
