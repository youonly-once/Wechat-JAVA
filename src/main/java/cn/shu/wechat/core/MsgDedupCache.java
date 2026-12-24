package cn.shu.wechat.core;

import cn.shu.wechat.dto.response.sync.AddMsgList;
import jakarta.annotation.Resource;
import lombok.extern.log4j.Log4j2;
import org.apache.commons.lang3.StringUtils;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicBoolean;

/**
 * 消息去重缓存
 * <p>
 * 微信服务端会重复推送同一 msgId 的消息（实测最长跨度约 24 小时），
 * 这里在消息进入处理链路之前做一次 O(1) 的原子判重，命中重复直接丢弃，
 * 避免重复消息再走一遍解析、媒体下载、落库和界面刷新。
 * <p>
 * 启动时从库里预加载最近 {@link #PRELOAD_WINDOW_HOURS} 小时的 msgId，
 * 保证重启后服务端重推的旧消息同样能被识别。
 *
 * @author ShuXinSheng
 */
@Log4j2
@Component
public class MsgDedupCache {

    /**
     * 启动预加载的时间窗口（小时）
     * <p>
     * 重复消息最长跨度约 24 小时，取两倍冗余；message_time 上已有索引，窗口查询只走索引区间扫描。
     */
    private static final int PRELOAD_WINDOW_HOURS = 48;

    /**
     * 内存中保留的最大 key 数量
     * <p>
     * 按每天 2000 条消息估算，2 万条约覆盖 10 天，远超 24 小时的重推跨度，内存占用约几 MB。
     */
    private static final int MAX_ENTRIES = 20_000;

    /** message_time 列以字符串存储，预加载下界必须使用同样的文本格式 */
    private static final DateTimeFormatter MESSAGE_TIME_FORMATTER =
            DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss.SSS");

    /** 系统通知等消息的 msgId 为 "0"，不承载唯一性，不参与判重 */
    private static final String INVALID_MSG_ID = "0";

    /**
     * 已处理消息 key 集合
     * <p>
     * 用 LinkedHashMap 的 removeEldestEntry 做容量上限，避免长时间运行后无界增长；
     * 所有读写都在 synchronized 内完成，保证「判断 + 登记」是一次原子操作。
     */
    private final Map<String, Boolean> seen = new LinkedHashMap<>(1024, 0.75f, false) {
        @Override
        protected boolean removeEldestEntry(Map.Entry<String, Boolean> eldest) {
            return size() > MAX_ENTRIES;
        }
    };

    /** 预加载只执行一次，避免重复调用时把运行期已登记的 key 清空 */
    private final AtomicBoolean preloaded = new AtomicBoolean(false);

    @Resource
    private JdbcTemplate jdbcTemplate;

    /**
     * 尝试把消息标记为已处理
     *
     * @param msg 原始入站消息
     * @return {@code true} 首次出现，可以继续处理；{@code false} 重复消息，应当丢弃
     */
    public boolean tryMark(AddMsgList msg) {
        String key = buildKey(msg.getFromUserName(), msg.getMsgId());
        if (key == null) {
            //没有可用的 msgId，无法判重，按新消息放行：宁可重复也不能丢消息
            return true;
        }
        synchronized (seen) {
            return seen.put(key, Boolean.TRUE) == null;
        }
    }

    /**
     * 启动预加载：把窗口内的历史 msgId 灌入内存
     * <p>
     * 必须在 {@code startReceiving()} 之前调用，否则重启后第一批同步到的重推消息会撞上空集合。
     * 判重失败时退化为「不判重」，不能影响消息接收本身。
     */
    public void preload() {
        if (!preloaded.compareAndSet(false, true)) {
            return;
        }
        long begin = System.currentTimeMillis();
        try {
            //message_time 上有索引，窗口查询只扫索引区间，不会全表扫描
            String since = LocalDateTime.now().minusHours(PRELOAD_WINDOW_HOURS).format(MESSAGE_TIME_FORMATTER);
            List<Map<String, Object>> rows = jdbcTemplate.queryForList(
                    "select from_username, msg_id from message where message_time >= ?", since);
            int loaded = 0;
            synchronized (seen) {
                seen.clear();
                for (Map<String, Object> row : rows) {
                    String key = buildKey((String) row.get("from_username"), (String) row.get("msg_id"));
                    if (key != null) {
                        seen.put(key, Boolean.TRUE);
                        loaded++;
                    }
                }
            }
            log.info("消息去重缓存预加载完成：{} 条，耗时 {}ms", loaded, System.currentTimeMillis() - begin);
        } catch (Exception e) {
            log.warn("消息去重缓存预加载失败，重启后重推的消息可能重复处理：{}", e.getMessage(), e);
        }
    }

    /**
     * 入库前兜底判重：内存未命中时查一次库，命中则登记到内存并返回 {@code true}
     * <p>
     * 用于覆盖内存预加载窗口之外的重推（如 48 小时以前的旧消息被重新下发）。
     * 命中后补登记，后续同一条消息的重推在接收入口就会被拦掉，不再查库。
     *
     * @param msg 原始入站消息
     * @return {@code true} 数据库中已存在同 msgId 的消息
     */
    public boolean markIfInDb(AddMsgList msg) {
        String key = buildKey(msg.getFromUserName(), msg.getMsgId());
        if (key == null) {
            return false;
        }
        synchronized (seen) {
            if (seen.containsKey(key)) {
                return true;
            }
        }
        //msg_id 上有普通索引，这里是索引点查
        Integer count;
        try {
            count = jdbcTemplate.queryForObject(
                    "select count(1) from message where msg_id = ?", Integer.class, msg.getMsgId());
        } catch (Exception e) {
            //查库失败按新消息放行，宁可重复也不能丢消息
            log.warn("入库前判重查询失败，按新消息处理：msgId={}, {}", msg.getMsgId(), e.getMessage());
            return false;
        }
        if (count == null || count == 0) {
            return false;
        }
        synchronized (seen) {
            seen.put(key, Boolean.TRUE);
        }
        return true;
    }

    /**
     * 组装去重 key：发送者 + 微信消息ID
     * <p>
     * 群消息的 fromUserName 是群 id、自己发送的消息是本人 id，两种情况下同一条消息的重推都保持稳定；
     * msgId 为空或 "0" 的消息（系统通知、部分系统消息）不承载唯一性，返回 {@code null} 表示不参与判重。
     *
     * @param fromUserName 发送者 id
     * @param msgId        微信消息ID
     * @return 去重 key；无法判重时返回 {@code null}
     */
    private String buildKey(String fromUserName, String msgId) {
        if (StringUtils.isBlank(msgId) || INVALID_MSG_ID.equals(msgId.trim())) {
            return null;
        }
        return StringUtils.defaultString(fromUserName) + "|" + msgId.trim();
    }
}