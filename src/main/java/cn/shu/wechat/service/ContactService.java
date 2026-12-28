package cn.shu.wechat.service;

import cn.shu.wechat.api.ContactsTools;
import cn.shu.wechat.core.Core;
import cn.shu.wechat.entity.Contacts;
import cn.shu.wechat.mapper.ContactCacheMapper;
import cn.shu.wechat.utils.ExecutorServiceUtil;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import jakarta.annotation.PostConstruct;
import lombok.AllArgsConstructor;
import lombok.extern.log4j.Log4j2;
import org.apache.commons.lang3.StringUtils;
import org.jspecify.annotations.NonNull;
import org.springframework.beans.BeanUtils;
import org.springframework.stereotype.Service;

import javax.management.MBeanServer;
import javax.management.ObjectName;
import java.lang.management.ManagementFactory;
import java.time.DayOfWeek;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicLong;
import java.util.stream.Collectors;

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
@Service
public class ContactService {


    /** 单条 SQL 最多写入的行数，避免超过 sqlite 的参数个数上限 */
    private static final int WRITE_BATCH_SIZE = 500;

    /** update_time 以可读文本存库 */
    private static final DateTimeFormatter UPDATE_TIME_FORMATTER =
            DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    private final ContactCacheMapper contactCacheMapper;
    private final  ContactTaskQueue queue=     new ContactTaskQueue();
    /**
     * 缓存写入专用单线程：写库是阻塞 I/O，放到独立平台线程串行执行，
     * 避免阻塞联系人刷新/登录流程，也避免多个虚拟线程同时抢 SQLite 写锁。
     */
    private final ExecutorServiceUtil.MonitoredThreadPoolExecutor writeExecutor = new ExecutorServiceUtil.MonitoredThreadPoolExecutor(
            1,
            1,
            0L,
            TimeUnit.MILLISECONDS,queue
            ,
            runnable -> {
                Thread thread = new Thread(runnable, "ContactCache-Writer");
                thread.setDaemon(true);
                return thread;
                     },
            new ThreadPoolExecutor.AbortPolicy()
    );

    /** 是否已有全量刷新任务在排队或执行，避免定时同步重复堆积 */
    private final AtomicBoolean fullSavePending = new AtomicBoolean(false);

    public ContactService(ContactCacheMapper contactCacheMapper) {
        this.contactCacheMapper = contactCacheMapper;
        registerMBean();

    }
    private void registerMBean() {
        try {
            MBeanServer server =
                    ManagementFactory.getPlatformMBeanServer();

            ObjectName objectName =
                    new ObjectName("com.shu:type=ContactWriter");

            server.registerMBean(
                    new ContactWriterMonitor(writeExecutor,queue),
                    objectName
            );
        }catch (Exception e){
            log.error(e.getMessage(),e);
        }
    }
    @PostConstruct
    public void initTable() {
        try {
            //库中存在历史遗留的 contacts 表（旧版大写列名），这里用独立表名避免与之冲突
            contactCacheMapper.createTableIfNotExists();
            log.info("联系人缓存表已就绪");
        } catch (Exception e) {
            log.error("初始化联系人缓存表失败", e);
        }
        Runtime.getRuntime().addShutdownHook(new Thread(()->{doSaveAll(new ArrayList<>(Core.getMemberMap().values()));}, "login-session-flush"));
    }

    /**
     * 异步刷新当前登录账号的联系人缓存（联系人 + 各群成员），只做插入/更新，不删除已有行。
     * <p>
     * 调用方立即返回；真正展开与写库在写线程串行执行，同一 group_name 的记录合并成一条
     * 多值 INSERT，减少 SQLite 事务提交次数。
     * 需要清理旧数据时只在扫码登录后调用 {@link #clearAccount()}。
     *
     * @param contactsList 联系人集合（群联系人包含成员列表）
     */
    public void saveAll(Collection<Contacts> contactsList) {
        if (contactsList == null || contactsList.isEmpty() || !fullSavePending.compareAndSet(false, true)) {
            return;
        }
        List<Contacts> snapshot = new ArrayList<>(contactsList);
        writeExecutor.execute(new ContactsAllUpdateRunnable(snapshot));
    }

    private void doSaveAll(Collection<Contacts> contactsList) {
        String account = Core.getUserName();
        if (StringUtils.isBlank(account)) {
            return;
        }

        //同一联系人属于多个群时按群各存一行，所以用 List 收集：Contacts.equals 只比较 username，
        //用 Set 会把同一联系人在其它群的行判重丢掉
        List<Contacts> rows = new ArrayList<>(contactsList);
        //按对象身份记录已收集过的行：同一个对象第二次出现时才拷贝
        Set<Contacts> collected = Collections.newSetFromMap(new IdentityHashMap<>());
        collected.addAll(rows);
        //按下标遍历展开前的顶层联系人，避免边遍历边往 rows 追加导致并发修改
        int topLevelSize = rows.size();
        for (int i = 0; i < topLevelSize; i++) {
            Contacts contacts = rows.get(i);
            if (!saveable(contacts)) {
                continue;
            }
            contacts.setDeleted(false);
            addRows(rows, collected, contacts);
        }
        //只做插入/更新，保留未出现在本次同步里的历史行；全量清理只在扫码登录后执行
        insertRows(account, rows);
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
                contactCacheMapper.deleteByAccount(account);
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

        writeExecutor.execute(new ContactsUpdateRunnable(contacts));
    }

    private void doSave(Contacts contacts) {
        String account = Core.getUserName();
        if (StringUtils.isBlank(account) || !saveable(contacts)) {
            return;
        }
        contacts.setDeleted(false);
        List<Contacts> rows = new LinkedList<>();
        Set<Contacts> collected = Collections.newSetFromMap(new IdentityHashMap<>());
        addRows(rows, collected, contacts);
        insertRows(account, rows);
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
            List<Contacts> contactsList = contactCacheMapper.selectContacts(account);
            Map<String, List<Contacts>> group = contactsList.parallelStream()
                    .collect(Collectors.groupingBy(contact -> StringUtils.isEmpty(contact.getGroupName())?"contacts":contact.getGroupName()));

            contactsList = group.get("contacts");
            if (contactsList == null || contactsList.isEmpty()) {
                return List.of();
            }
            for (Contacts contacts : contactsList) {
                if (ContactsTools.isRoomContact(contacts)&& contacts.getMemberlist() == null) {
                    contacts.setMemberlist(new ArrayList<>());
                }
                if (group.containsKey(contacts.getUsername())) {
                    contacts.getMemberlist().addAll(group.get(contacts.getUsername()));
                }
            }
            return contactsList;
        } catch (Exception e) {
            log.error("读取联系人缓存失败", e);
            return List.of();
        }
    }

    /**
     * 把联系人本身及其群成员展开成按 group_name 分组的表记录
     * <p>
     * 同一个成员对象可能同时挂在多个群的 memberlist 上（见 ContactsTools 的补齐逻辑），
     * 所以按对象身份判断：第一次出现直接用对象本身，已经收集过才拷贝一份，
     * 避免后面的 setGroupName 把先前那一行也改掉
     */
    private void addRows(Collection<Contacts> rows, Set<Contacts> collected, Contacts contacts) {
        if (contacts == null || contacts.getMemberlist() == null) {
            return;
        }
        String groupName = contacts.getUsername();
        for (Contacts member : new ArrayList<>(contacts.getMemberlist())) {
            //手动创建的未知联系人占位（信息不完整）不入库
            if (!saveable(member)) {
                continue;
            }
            member.setDeleted(false);
            if (collected.add(member)) {
                member.setGroupName(groupName);
                rows.add(member);
            } else {
                //这个对象已经作为别的行收集过，拷贝一份，group_name 只写在拷贝上
                Contacts row = copyRow(member);
                row.setGroupName(groupName);
                rows.add(row);
            }
        }
    }

    /**
     * 浅拷贝一行，行对象与原联系人解引用，写入的 group_name 只影响这一行
     */
    private Contacts copyRow(Contacts contacts) {
        Contacts row = new Contacts();
        BeanUtils.copyProperties(contacts, row);
        return row;
    }


    /**
     * 按分组批量写库，每组超过单条 SQL 上限时拆成多次
     */
    private void insertRows(String account, Collection<Contacts> rows) {
        String now = LocalDateTime.now().format(UPDATE_TIME_FORMATTER);
        List<Contacts> list ;
        if (rows instanceof List<Contacts> l) {
            list = l;
        }else{
            list = new ArrayList<>(rows);
        }

        try {
            for (int from = 0; from < list.size(); from += WRITE_BATCH_SIZE) {
                int to = Math.min(from + WRITE_BATCH_SIZE, list.size());
                contactCacheMapper.insertOrReplaceList(account, now, list.subList(from, to));
            }
        } catch (Exception e) {
            log.error("保存联系人缓存失败：{}",e.getMessage() , e);
        }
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
    @AllArgsConstructor
    class ContactsUpdateRunnable implements Runnable {
        private Contacts contacts;
        @Override
        public void run() {
            try {
                doSave(contacts);
            }catch (Exception e) {
                log.error(e.getMessage(),e);
            }
        }
    }
    @AllArgsConstructor
    class ContactsAllUpdateRunnable implements Runnable {
        private Collection<Contacts> contactsList;
        @Override
        public void run() {
            try {
                doSaveAll(contactsList);
            } catch (Exception e) {
                log.error(e.getMessage(), e);
            }finally {
                fullSavePending.set(false);
            }
        }
    }
     class ContactTaskQueue extends LinkedBlockingQueue<Runnable> {
         private final AtomicLong replacedTaskCount = new AtomicLong();

         public long getReplacedTaskCount() {
             return replacedTaskCount.get();
         }
        @Override
        public synchronized boolean offer(@NonNull Runnable task) {
            if (task instanceof ContactsUpdateRunnable newTask) {
                // 查找相同手机号的等待任务
                for (Runnable old : this) {
                    ContactsUpdateRunnable oldTask = (ContactsUpdateRunnable) old;

                    if (oldTask.equals(newTask)) {
                        boolean remove = super.remove(old);
                        if (remove) {
                            // 记录替换次数
                            replacedTaskCount.incrementAndGet();
                        }else{
                            log.error("替换识别！");
                        }

                        break;
                    }
                }
            }

            // 添加新任务
            return super.offer(task);
        }


    }
    public void delete(String groupName,String userName){
        writeExecutor.execute(()->{
            contactCacheMapper.update(Wrappers.<Contacts>lambdaUpdate().set(Contacts::isDeleted,true)
                    .eq(Contacts::getUsername,userName)
                    .eq(Contacts::getGroupName,groupName)
                    );
        });
    }
    public void delete(String groupName,Set<String> userName){
        for (String username : userName) {
            delete(groupName,username);
        }
    }
}