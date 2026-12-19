package cn.shu.wechat.task.schedule;

import lombok.extern.log4j.Log4j2;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Repository;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.List;
import java.util.UUID;

/**
 * 定时任务执行日志持久化，对应表 QUARTZ_JOB_LOG（表结构见 sql/quartz_tables_sqlite.sql）。
 *
 * @author 舒新胜
 */
@Log4j2
@Repository
public class ScheduledTaskLogRepository {

    /**
     * RESULT_MSG 字段长度
     */
    private static final int RESULT_MSG_MAX_LENGTH = 2000;

    /**
     * 异常堆栈最大保留长度
     */
    private static final int EXCEPTION_MSG_MAX_LENGTH = 8000;

    private static final RowMapper<ScheduledTaskLog> ROW_MAPPER = (rs, rowNum) -> {
        ScheduledTaskLog item = new ScheduledTaskLog();
        item.setId(rs.getString("ID"));
        item.setSchedName(rs.getString("SCHED_NAME"));
        item.setJobName(rs.getString("JOB_NAME"));
        item.setJobGroup(rs.getString("JOB_GROUP"));
        item.setTriggerName(rs.getString("TRIGGER_NAME"));
        item.setTriggerGroup(rs.getString("TRIGGER_GROUP"));
        item.setFireInstanceId(rs.getString("FIRE_INSTANCE_ID"));
        item.setFireTime(getLong(rs, "FIRE_TIME"));
        item.setStartTime(getLong(rs, "START_TIME"));
        item.setEndTime(getLong(rs, "END_TIME"));
        item.setDuration(getLong(rs, "DURATION"));
        item.setExecuteStatus(rs.getString("EXECUTE_STATUS"));
        item.setResultMsg(rs.getString("RESULT_MSG"));
        item.setExceptionMsg(rs.getString("EXCEPTION_MSG"));
        item.setCreateTime(getLong(rs, "CREATE_TIME"));
        return item;
    };

    private final JdbcTemplate jdbcTemplate;

    public ScheduledTaskLogRepository(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    /**
     * 写入一条运行中的日志
     *
     * @return 日志 ID
     */
    public String insertRunning(String schedName, String jobName, String jobGroup,
                                String triggerName, String triggerGroup,
                                String fireInstanceId, Long fireTime, long startTime) {
        String id = UUID.randomUUID().toString();
        jdbcTemplate.update("""
                        INSERT INTO QUARTZ_JOB_LOG
                            (ID, SCHED_NAME, JOB_NAME, JOB_GROUP, TRIGGER_NAME, TRIGGER_GROUP,
                             FIRE_INSTANCE_ID, FIRE_TIME, START_TIME, EXECUTE_STATUS, CREATE_TIME)
                        VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, 'RUNNING', ?)
                        """,
                id, schedName, jobName, jobGroup, triggerName, triggerGroup,
                fireInstanceId, fireTime, startTime, startTime);
        return id;
    }

    /**
     * 更新执行结束状态
     */
    public void finish(String id, String status, String resultMsg, String exceptionMsg, long endTime) {
        jdbcTemplate.update("""
                        UPDATE QUARTZ_JOB_LOG
                        SET EXECUTE_STATUS = ?, RESULT_MSG = ?, EXCEPTION_MSG = ?, END_TIME = ?,
                            DURATION = CASE WHEN START_TIME IS NULL THEN NULL ELSE ? - START_TIME END
                        WHERE ID = ?
                        """,
                status, truncate(resultMsg, RESULT_MSG_MAX_LENGTH),
                truncate(exceptionMsg, EXCEPTION_MSG_MAX_LENGTH), endTime, endTime, id);
    }

    /**
     * 应用启动时把上次残留的 RUNNING 日志标记为失败
     */
    public void markInterrupted(long endTime) {
        int count = jdbcTemplate.update("""
                        UPDATE QUARTZ_JOB_LOG
                        SET EXECUTE_STATUS = 'FAIL', RESULT_MSG = '应用重启，执行状态未知',
                            END_TIME = ?, DURATION = CASE WHEN START_TIME IS NULL THEN NULL ELSE ? - START_TIME END
                        WHERE EXECUTE_STATUS = 'RUNNING'
                        """,
                endTime, endTime);
        if (count > 0) {
            log.info("已将 {} 条残留的定时任务执行日志标记为失败", count);
        }
    }

    /**
     * 老库升级：早期执行日志的 JOB_NAME 存的是 Bean 名称，现在按任务配置 ID 记录。
     * 这里把历史日志映射到该任务的第一份配置上，避免升级后日志消失。
     */
    public void migrateLegacyJobNames() {
        try {
            int count = jdbcTemplate.update("""
                    UPDATE QUARTZ_JOB_LOG
                    SET JOB_NAME = 'task-' || (
                        SELECT MIN(s.id) FROM scheduled_task s WHERE s.bean_name = QUARTZ_JOB_LOG.JOB_NAME
                    )
                    WHERE EXISTS (
                        SELECT 1 FROM scheduled_task s WHERE s.bean_name = QUARTZ_JOB_LOG.JOB_NAME
                    )
                    """);
            if (count > 0) {
                log.info("已将 {} 条历史执行日志归属到对应任务配置", count);
            }
        } catch (Exception e) {
            log.warn("迁移历史执行日志失败", e);
        }
    }

    public long countByJobName(String jobName) {
        Long total = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM QUARTZ_JOB_LOG WHERE JOB_NAME = ?", Long.class, jobName);
        return total == null ? 0 : total;
    }

    /**
     * 按任务名称分页查询执行日志，最近的在前
     */
    public List<ScheduledTaskLog> findPageByJobName(String jobName, int limit, int offset) {
        return jdbcTemplate.query("""
                        SELECT * FROM QUARTZ_JOB_LOG
                        WHERE JOB_NAME = ?
                        ORDER BY START_TIME DESC
                        LIMIT ? OFFSET ?
                        """,
                ROW_MAPPER, jobName, limit, offset);
    }

    private static Long getLong(ResultSet rs, String column) throws SQLException {
        long value = rs.getLong(column);
        return rs.wasNull() ? null : value;
    }

    private static String truncate(String value, int maxLength) {
        if (value == null || value.length() <= maxLength) {
            return value;
        }
        return value.substring(0, maxLength);
    }
}