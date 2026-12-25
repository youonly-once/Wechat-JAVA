package cn.shu.wechat.repository;

import cn.shu.wechat.api.ContactsTools;
import cn.shu.wechat.core.Core;
import cn.shu.wechat.entity.Contacts;
import jakarta.annotation.PostConstruct;
import lombok.extern.log4j.Log4j2;
import org.apache.commons.lang3.StringUtils;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicBoolean;

/**
 * 联系人本地缓存：Contacts 的每个字段对应表中的一列，按登录账号保存到本地 sqlite。
 * <p>
 * 群成员以 group_name 区分：group_name 为空表示联系人/群本身，等于群用户名表示该群的成员；
 * 同一联系人属于多个群时按群各存一行，保证群内昵称（displayname）互不覆盖。
 * <p>
 * 自动登录时直接读取缓存，省去启动时全量拉取联系人接口。
 *
 * @author 舒新胜
 */
@Log4j2
@Repository
public class ContactRepository {

    /** 联系人本人/群本身所在行的 group_name 取值 */
    private static final String NO_GROUP = "";

    /** update_time 以可读文本存库 */
    private static final DateTimeFormatter UPDATE_TIME_FORMATTER =
            DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    private static final String CREATE_TABLE_SQL = """
            CREATE TABLE IF NOT EXISTS contact_cache (
                account TEXT NOT NULL,
                group_name TEXT NOT NULL DEFAULT '',
                username TEXT NOT NULL,
                nickname TEXT,
                signature TEXT,
                sex INTEGER,
                remarkname TEXT,
                province TEXT,
                city TEXT,
                chatroomid INTEGER,
                attrstatus INTEGER,
                status INTEGER,
                pyquanpin TEXT,
                encrychatroomid TEXT,
                displayname TEXT,
                verifyflag INTEGER,
                unifriend INTEGER,
                contactflag INTEGER,
                starfriend INTEGER,
                headimgurl TEXT,
                appaccountflag INTEGER,
                membercount INTEGER,
                remarkpyinitial TEXT,
                snsflag INTEGER,
                alias TEXT,
                keyword TEXT,
                hideinputbarflag INTEGER,
                remarkpyquanpin TEXT,
                uin INTEGER,
                owneruin INTEGER,
                isowner INTEGER,
                pyinitial TEXT,
                ticket TEXT,
                type TEXT,
                manual_create INTEGER,
                update_time TEXT,
                PRIMARY KEY (account, username)
            )
            """;

    private static final String SAVE_SQL = """
            INSERT OR REPLACE INTO contact_cache (
                account, group_name, username, nickname, signature, sex, remarkname, province, city,
                chatroomid, attrstatus, status, pyquanpin, encrychatroomid, displayname, verifyflag,
                unifriend, contactflag, starfriend, headimgurl, appaccountflag, membercount,
                remarkpyinitial, snsflag, alias, keyword, hideinputbarflag, remarkpyquanpin, uin,
                owneruin, isowner, pyinitial, ticket, type, manual_create, update_time
            ) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
                   
            """;

    private static final String SELECT_CONTACTS_SQL =
            "SELECT * FROM contact_cache WHERE account = ? AND group_name = ''";

    private static final String SELECT_MEMBERS_SQL =
            "SELECT * FROM contact_cache WHERE account = ? AND group_name <> '' AND group_name is not null";

    private static final String DELETE_ACCOUNT_SQL = "DELETE FROM contact_cache WHERE account = ?";

    private static final String DELETE_GROUP_MEMBERS_SQL =
            "DELETE FROM contact_cache WHERE account = ? AND group_name = ?";

    private static final RowMapper<Contacts> ROW_MAPPER = (rs, rowNum) -> {
        Contacts contacts = new Contacts();
        contacts.setUsername(rs.getString("username"));
        contacts.setNickname(rs.getString("nickname"));
        contacts.setSignature(rs.getString("signature"));
        contacts.setSex(getByte(rs, "sex"));
        contacts.setRemarkname(rs.getString("remarkname"));
        contacts.setProvince(rs.getString("province"));
        contacts.setCity(rs.getString("city"));
        contacts.setChatroomid(getInteger(rs, "chatroomid"));
        contacts.setAttrstatus(getLong(rs, "attrstatus"));
        contacts.setStatus(getInteger(rs, "status"));
        contacts.setPyquanpin(rs.getString("pyquanpin"));
        contacts.setEncrychatroomid(rs.getString("encrychatroomid"));
        contacts.setDisplayname(rs.getString("displayname"));
        contacts.setVerifyflag(getInteger(rs, "verifyflag"));
        contacts.setUnifriend(getInteger(rs, "unifriend"));
        contacts.setContactflag(getInteger(rs, "contactflag"));
        contacts.setStarfriend(getInteger(rs, "starfriend"));
        contacts.setHeadimgurl(rs.getString("headimgurl"));
        contacts.setAppaccountflag(getInteger(rs, "appaccountflag"));
        contacts.setMembercount(getInteger(rs, "membercount"));
        contacts.setRemarkpyinitial(rs.getString("remarkpyinitial"));
        contacts.setSnsflag(getInteger(rs, "snsflag"));
        contacts.setAlias(rs.getString("alias"));
        contacts.setKeyword(rs.getString("keyword"));
        contacts.setHideinputbarflag(getInteger(rs, "hideinputbarflag"));
        contacts.setRemarkpyquanpin(rs.getString("remarkpyquanpin"));
        contacts.setUin(getLong(rs, "uin"));
        contacts.setOwneruin(getInteger(rs, "owneruin"));
        contacts.setIsowner(getInteger(rs, "isowner"));
        contacts.setPyinitial(rs.getString("pyinitial"));
        contacts.setTicket(rs.getString("ticket"));
        contacts.setType(getType(rs.getString("type")));
        Integer manualCreate = getInteger(rs, "manual_create");
        contacts.setManualCreate(manualCreate != null && manualCreate == 1);
        String groupName = rs.getString("group_name");
        contacts.setGroupName(StringUtils.isEmpty(groupName) ? null : groupName);
        return contacts;
    };

    private final JdbcTemplate jdbcTemplate;

    private final TransactionTemplate transactionTemplate;

    /**
     * 缓存写入专用单线程：写库是阻塞 I/O，放到独立平台线程串行执行，
     * 避免阻塞联系人刷新/登录流程，也避免多个虚拟线程同时抢 SQLite 写锁。
     */
    private final ExecutorService writeExecutor = Executors.newSingleThreadExecutor(runnable -> {
        Thread thread = new Thread(runnable, "ContactCache-Writer");
        thread.setDaemon(true);
        return thread;
    });

    /** 是否已有全量刷新任务在排队或执行，避免定时同步重复堆积 */
    private final AtomicBoolean fullSavePending = new AtomicBoolean(false);

    public ContactRepository(JdbcTemplate jdbcTemplate, PlatformTransactionManager transactionManager) {
        this.jdbcTemplate = jdbcTemplate;
        this.transactionTemplate = new TransactionTemplate(transactionManager);
    }

    @PostConstruct
    public void initTable() {
        try {
            //库中存在历史遗留的 contacts 表（旧版大写列名），这里用独立表名避免与之冲突
            jdbcTemplate.execute(CREATE_TABLE_SQL);
            log.info("联系人缓存表已就绪");
        } catch (Exception e) {
            log.error("初始化联系人缓存表失败", e);
        }
    }

    /**
     * 异步刷新当前登录账号的联系人缓存（联系人 + 各群成员），只做插入/更新，不删除已有行。
     * <p>
     * 调用方立即返回；真正展开与写库在写线程串行执行，批量插入在同一个事务里，
     * SQLite 只提交一次，避免逐条自动提交导致的长时间阻塞。
     * 需要清理旧数据时只在扫码登录后调用 {@link #clearAccount()}。
     *
     * @param contactsList 联系人集合（群联系人包含成员列表）
     */
    public void saveAll(Collection<Contacts> contactsList) {
        if (contactsList == null || contactsList.isEmpty() || !fullSavePending.compareAndSet(false, true)) {
            return;
        }
        List<Contacts> snapshot = new ArrayList<>(contactsList);
        writeExecutor.execute(() -> {
            try {
                doSaveAll(snapshot);
            } catch (Exception e) {
                log.error(e.getMessage(), e);
            }finally {
                fullSavePending.set(false);
            }
        });
    }

    private void doSaveAll(List<Contacts> contactsList) {
        String account = Core.getUserName();
        if (StringUtils.isBlank(account)) {
            return;
        }
        String now = LocalDateTime.now().format(UPDATE_TIME_FORMATTER);
        List<Object[]> rows = new ArrayList<>(contactsList.size());
        for (Contacts contacts : contactsList) {
            if (!saveable(contacts)) {
                continue;
            }
            addRows(rows, contacts, account, NO_GROUP, now);
        }
        if (rows.isEmpty()) {
            return;
        }
        try {
            //只做插入/更新，保留未出现在本次同步里的历史行；全量清理只在扫码登录后执行
            transactionTemplate.executeWithoutResult(status -> jdbcTemplate.batchUpdate(SAVE_SQL, rows));
        } catch (Exception e) {
            log.error("保存联系人缓存失败", e);
        }
    }

    /**
     * 异步清空当前登录账号的联系人缓存，只在扫码登录后调用，用于丢弃上一个账号/上一次登录的残留数据
     */
    public void clearAccount() {
        String account = Core.getUserName();
        if (StringUtils.isBlank(account)) {
            return;
        }
        writeExecutor.execute(() -> {
            try {
                jdbcTemplate.update(DELETE_ACCOUNT_SQL, account);
            } catch (Exception e) {
                log.error("清空联系人缓存失败", e);
            }
        });
    }

    /**
     * 异步保存单个联系人/群（群会连同成员列表一起保存）
     */
    public void save(Contacts contacts) {
        if (contacts == null) {
            return;
        }
        writeExecutor.execute(() -> doSave(contacts));
    }

    private void doSave(Contacts contacts) {
        String account = Core.getUserName();
        if (StringUtils.isBlank(account) || !saveable(contacts)) {
            return;
        }
        String now = LocalDateTime.now().format(UPDATE_TIME_FORMATTER);
        List<Object[]> rows = new ArrayList<>();
        addRows(rows, contacts, account, NO_GROUP, now);
        if (rows.isEmpty()) {
            return;
        }
        try {
            transactionTemplate.executeWithoutResult(status -> {
                //先清掉该群旧的成员缓存，再整体写入，避免退群成员残留
               // jdbcTemplate.update(DELETE_GROUP_MEMBERS_SQL, account, contacts.getUsername());
                jdbcTemplate.batchUpdate(SAVE_SQL, rows);
            });
        } catch (Exception e) {
            log.error("保存联系人缓存失败：{}", contacts.getUsername(), e);
        }
    }

    /**
     * 读取当前登录账号的联系人缓存，群成员按 group_name 挂回所属群
     *
     * @return 缓存为空或读取失败时返回空集合
     */
    public List<Contacts> loadAll() {
        String account = Core.getUserName();
        if (StringUtils.isBlank(account)) {
            return List.of();
        }
        try {
            List<Contacts> contactsList = jdbcTemplate.query(SELECT_CONTACTS_SQL, ROW_MAPPER, account);
            List<Contacts> memberList = jdbcTemplate.query(SELECT_MEMBERS_SQL, ROW_MAPPER, account);
            Map<String, Contacts> contactMap = new HashMap<>(contactsList.size());
            for (Contacts contacts : contactsList) {
                if (ContactsTools.isRoomContact(contacts)&& contacts.getMemberlist() == null) {
                    contacts.setMemberlist(new ArrayList<>());
                }
                contactMap.put(contacts.getUsername(), contacts);
            }
            for (Contacts member : memberList) {
                Contacts group = contactMap.get(member.getGroupName());
                if (group == null) {
                    continue;
                }
                group.getMemberlist().add(member);
            }
            return contactsList;
        } catch (Exception e) {
            log.error("读取联系人缓存失败", e);
            return List.of();
        }
    }

    /**
     * 把联系人本身及其群成员展开成表记录
     */
    private void addRows(List<Object[]> rows, Contacts contacts, String account, String groupName, String now) {
        rows.add(toArgs(contacts, account, groupName, now));
        if (contacts.getMemberlist() == null) {
            return;
        }
        for (Contacts member : contacts.getMemberlist()) {
            //手动创建的未知联系人占位（信息不完整）不入库
            if (member == null || StringUtils.isBlank(member.getUsername()) || member.isManualCreate()) {
                continue;
            }
            rows.add(toArgs(member, account, contacts.getUsername(), now));
        }
    }

    /**
     * 按 SAVE_SQL 的列顺序组装参数，Contacts 的每个字段一一对应一列
     */
    private Object[] toArgs(Contacts contacts, String account, String groupName, String now) {
        return new Object[]{
                account,
                groupName,
                contacts.getUsername(),
                contacts.getNickname(),
                contacts.getSignature(),
                contacts.getSex(),
                contacts.getRemarkname(),
                contacts.getProvince(),
                contacts.getCity(),
                contacts.getChatroomid(),
                contacts.getAttrstatus(),
                contacts.getStatus(),
                contacts.getPyquanpin(),
                contacts.getEncrychatroomid(),
                contacts.getDisplayname(),
                contacts.getVerifyflag(),
                contacts.getUnifriend(),
                contacts.getContactflag(),
                contacts.getStarfriend(),
                contacts.getHeadimgurl(),
                contacts.getAppaccountflag(),
                contacts.getMembercount(),
                contacts.getRemarkpyinitial(),
                contacts.getSnsflag(),
                contacts.getAlias(),
                contacts.getKeyword(),
                contacts.getHideinputbarflag(),
                contacts.getRemarkpyquanpin(),
                contacts.getUin(),
                contacts.getOwneruin(),
                contacts.getIsowner(),
                contacts.getPyinitial(),
                contacts.getTicket(),
                contacts.getType() == null ? null : contacts.getType().name(),
                contacts.isManualCreate() ? 1 : 0,
                now
        };
    }

    /**
     * 自己与手动创建的未知联系人占位不写入缓存
     */
    private boolean saveable(Contacts contacts) {
        return contacts != null
                && StringUtils.isNotBlank(contacts.getUsername())
                && !contacts.isManualCreate()
                && !Objects.equals(contacts.getUsername(), Core.getUserName());
    }

    private static Integer getInteger(ResultSet rs, String column) throws SQLException {
        Object value = rs.getObject(column);
        return value == null ? null : ((Number) value).intValue();
    }

    private static Long getLong(ResultSet rs, String column) throws SQLException {
        Object value = rs.getObject(column);
        return value == null ? null : ((Number) value).longValue();
    }

    private static Byte getByte(ResultSet rs, String column) throws SQLException {
        Object value = rs.getObject(column);
        return value == null ? null : ((Number) value).byteValue();
    }

    /**
     * 枚举以名称存库，便于直接看懂含义
     */
    private static Contacts.ContactsType getType(String name) {
        if (StringUtils.isEmpty(name)) {
            return null;
        }
        try {
            return Contacts.ContactsType.valueOf(name);
        } catch (IllegalArgumentException e) {
            return null;
        }
    }
}