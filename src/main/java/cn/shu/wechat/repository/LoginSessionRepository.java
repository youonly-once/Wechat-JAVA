package cn.shu.wechat.repository;

import cn.shu.wechat.core.Core;
import cn.shu.wechat.core.LoginResultData;
import cn.shu.wechat.dto.request.BaseRequest;
import cn.shu.wechat.entity.LoginSession;
import cn.shu.wechat.utils.HttpUtil;
import com.alibaba.fastjson.JSON;
import jakarta.annotation.PostConstruct;
import lombok.extern.log4j.Log4j2;
import org.apache.commons.lang3.StringUtils;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Repository;

import java.util.List;

/**
 * 登录会话持久化：把 skey/wxsid/wxuin/pass_ticket/deviceId/接口域名/synckey/Cookie 保存到本地 sqlite，
 * 供下次启动时免扫码恢复登录态。
 * <p>
 * 会话失效由微信服务端决定，表中 status 为 EXPIRED 时不再尝试自动登录。
 *
 * @author 舒新胜
 */
@Log4j2
@Repository
public class LoginSessionRepository {

    /** 会话表固定只保留一行，主键恒为 1 */
    private static final int SESSION_ID = 1;

    /** 同步键变化后最多每 60 秒落库一次，避免心跳循环里频繁写库 */
    private static final long MIN_PERSIST_INTERVAL_MS = 60_000L;

    private static final String CREATE_TABLE_SQL = """
            CREATE TABLE IF NOT EXISTS login_session (
                id INTEGER PRIMARY KEY,
                uin TEXT,
                uuid TEXT,
                skey TEXT,
                wxsid TEXT,
                wxuin TEXT,
                pass_ticket TEXT,
                device_id TEXT,
                base_url TEXT,
                file_url TEXT,
                sync_url TEXT,
                sync_key TEXT,
                sync_check_key TEXT,
                cookies TEXT,
                login_time INTEGER,
                update_time INTEGER,
                status TEXT
            )
            """;

    private static final String INSERT_SQL = """
            INSERT OR REPLACE INTO login_session
                (id, uin, uuid, skey, wxsid, wxuin, pass_ticket, device_id, base_url, file_url,
                 sync_url, sync_key, sync_check_key, cookies, login_time, update_time, status)
            VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
            """;

    private static final RowMapper<LoginSession> ROW_MAPPER = (rs, rowNum) -> {
        LoginSession session = new LoginSession();
        session.setUin(rs.getString("uin"));
        session.setUuid(rs.getString("uuid"));
        session.setSkey(rs.getString("skey"));
        session.setWxsid(rs.getString("wxsid"));
        session.setWxuin(rs.getString("wxuin"));
        session.setPassTicket(rs.getString("pass_ticket"));
        session.setDeviceId(rs.getString("device_id"));
        session.setBaseUrl(rs.getString("base_url"));
        session.setFileUrl(rs.getString("file_url"));
        session.setSyncUrl(rs.getString("sync_url"));
        session.setSyncKey(rs.getString("sync_key"));
        session.setSyncCheckKey(rs.getString("sync_check_key"));
        session.setCookies(rs.getString("cookies"));
        session.setLoginTime(rs.getLong("login_time"));
        session.setUpdateTime(rs.getLong("update_time"));
        session.setStatus(rs.getString("status"));
        return session;
    };

    private final JdbcTemplate jdbcTemplate;

    /** 本次登录成功的时间，恢复会话时沿用库里的原值 */
    private volatile long currentLoginTime;

    /** 同步键/Cookie 是否有未落库的变化 */
    private volatile boolean dirty;

    private volatile long lastPersistTime;

    public LoginSessionRepository(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    @PostConstruct
    public void initTable() {
        try {
            jdbcTemplate.execute(CREATE_TABLE_SQL);
            log.info("登录会话表已就绪");
        } catch (Exception e) {
            log.error("初始化登录会话表失败", e);
        }
        Runtime.getRuntime().addShutdownHook(new Thread(this::flushOnShutdown, "login-session-flush"));
    }

    /**
     * 读取有效会话，供启动时尝试自动登录
     *
     * @return 无记录或已失效时返回 null
     */
    public LoginSession loadActiveSession() {
        try {
            List<LoginSession> sessions = jdbcTemplate.query(
                    "SELECT * FROM login_session WHERE id = ?", ROW_MAPPER, SESSION_ID);
            if (sessions.isEmpty()) {
                return null;
            }
            LoginSession session = sessions.get(0);
            if (!LoginSession.STATUS_ACTIVE.equals(session.getStatus())) {
                log.info("上次登录会话状态为{}，跳过自动登录", session.getStatus());
                return null;
            }
            currentLoginTime = session.getLoginTime() == null ? 0L : session.getLoginTime();
            return session;
        } catch (Exception e) {
            log.error("读取登录会话失败", e);
            return null;
        }
    }

    /**
     * 新登录成功后保存整份会话（登录时间重置为当前时间）
     */
    public synchronized void saveNewSession() {
        currentLoginTime = System.currentTimeMillis();
        if (persist(currentLoginTime)) {
            dirty = false;
            lastPersistTime = System.currentTimeMillis();
        }
    }

    /**
     * 标记会话数据已变化；到达落库间隔才真正写库，由心跳循环调用
     */
    public void markDirty() {
        dirty = true;
        if (System.currentTimeMillis() - lastPersistTime < MIN_PERSIST_INTERVAL_MS) {
            return;
        }
        if (persist(currentLoginTime)) {
            dirty = false;
            lastPersistTime = System.currentTimeMillis();
        }
    }

    /**
     * 会话被服务端判定失效（退出/异地登录/ticket 错误），后续不再尝试自动登录
     */
    public synchronized void markExpired() {
        try {
            jdbcTemplate.update("UPDATE login_session SET status = ?, update_time = ? WHERE id = ?",
                    LoginSession.STATUS_EXPIRED, System.currentTimeMillis(), SESSION_ID);
            log.info("登录会话已标记为失效，下次启动需重新扫码");
        } catch (Exception e) {
            log.error("标记登录会话失效失败", e);
        }
    }

    private void flushOnShutdown() {
        if (!dirty) {
            return;
        }
        persist(currentLoginTime);
    }

    /**
     * 把 Core 与 Cookie 的当前状态写入会话表
     *
     * @param loginTime 本次会话的登录时间
     * @return 是否写入成功
     */
    private synchronized boolean persist(long loginTime) {
        LoginResultData data = Core.getLoginResultData();
        BaseRequest baseRequest = data == null ? null : data.getBaseRequest();
        if (data == null || baseRequest == null
                || StringUtils.isBlank(data.getUrl()) || StringUtils.isBlank(data.getPassTicket())) {
            return false;
        }
        try {
            long now = System.currentTimeMillis();
            jdbcTemplate.update(INSERT_SQL,
                    SESSION_ID,
                    baseRequest.getWxUin(),
                    Core.getUuid(),
                    baseRequest.getSKey(),
                    baseRequest.getWxSid(),
                    baseRequest.getWxUin(),
                    data.getPassTicket(),
                    data.getDeviceId(),
                    data.getUrl(),
                    data.getFileUrl(),
                    data.getSyncUrl(),
                    data.getSyncKeyObject() == null ? null : JSON.toJSONString(data.getSyncKeyObject()),
                    data.getSyncCheckKey() == null ? null : JSON.toJSONString(data.getSyncCheckKey()),
                    JSON.toJSONString(HttpUtil.getCookieList()),
                    loginTime,
                    now,
                    LoginSession.STATUS_ACTIVE);
            return true;
        } catch (Exception e) {
            log.error("保存登录会话失败", e);
            return false;
        }
    }
}