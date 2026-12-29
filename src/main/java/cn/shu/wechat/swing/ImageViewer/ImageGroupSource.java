package cn.shu.wechat.swing.ImageViewer;

import cn.shu.wechat.api.ContactsTools;
import cn.shu.wechat.core.Core;
import cn.shu.wechat.entity.Contacts;
import cn.shu.wechat.entity.Message;
import cn.shu.wechat.entity.subtype.EmoticonMessage;
import cn.shu.wechat.entity.subtype.ImageMessage;
import cn.shu.wechat.mapper.MessageMapper;
import cn.shu.wechat.utils.SpringContextHolder;
import lombok.Getter;
import lombok.Setter;
import lombok.extern.log4j.Log4j2;
import org.apache.commons.lang3.StringUtils;

import java.awt.Image;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 图片查看器的图片来源。
 * <p>
 * 内部维护一组按消息顺序（旧 → 新）排列的图片，并记录当前查看位置。
 * 聊天图片组在翻到头部时，可以继续从数据库按消息时间向前加载更早的图片，
 * 因此不依赖聊天面板当前已加载的消息条数。
 * <p>
 * 图片不去重：同一张图片被多次发送时，按消息顺序依次展示。
 *
 * @author 舒新胜
 */
@Log4j2
public class ImageGroupSource {

    /**
     * 每次从数据库加载的历史图片数量
     */
    private static final int PAGE_SIZE = 20;

    private final List<ImageItem> items = new ArrayList<>();

    /**
     * 已经加入组的消息 id，用于历史加载时按消息去重。
     * <p>
     * 数据库里 message_time 的时间文本格式并不统一（带毫秒 / 不带毫秒），
     * 按时间文本比较时同一秒内的消息会被重复查询出来，靠 id 去重才能保证不重复翻页。
     */
    private final Set<String> loadedMessageIds = Collections.newSetFromMap(new ConcurrentHashMap<>());

    /**
     * 会话 id，非聊天来源（图表、头像、输入框图片）为 null，不做历史加载
     */
    private final String roomId;

    /**
     * 当前查看的图片下标
     */
    private int index;

    /**
     * 当前最旧一张图片的消息时间，作为继续向前翻页的游标
     */
    private LocalDateTime oldestTime;

    private boolean hasMoreOlder = true;

    /**
     * 是否正在从数据库加载更早的图片
     */
    @Getter
    @Setter
    private boolean loadingOlder;

    private ImageGroupSource(String roomId) {
        this.roomId = roomId;
    }

    /**
     * 单张图片（本地路径）
     */
    public static ImageGroupSource single(String path) {
        ImageGroupSource source = new ImageGroupSource(null);
        source.items.add(new ImageItem(null, path, null));
        source.hasMoreOlder = false;
        return source;
    }

    /**
     * 单张内存图片（图表、大头像等）
     */
    public static ImageGroupSource single(Image image) {
        ImageGroupSource source = new ImageGroupSource(null);
        source.items.add(new ImageItem(null, null, image));
        source.hasMoreOlder = false;
        return source;
    }

    /**
     * 从当前会话已加载的消息中构建图片组，浏览顺序与消息顺序一致。
     *
     * @param roomId   会话 id
     * @param messages 当前会话已加载的消息（按时间正序）
     * @param clicked  被点击的图片消息
     */
    public static ImageGroupSource fromChat(String roomId, List<Message> messages, Message clicked) {
        ImageGroupSource source = new ImageGroupSource(roomId);
        boolean clickedIncluded = false;
        for (Message message : messages) {
            if (!(message instanceof ImageMessage imageMessage)) {
                continue;
            }
            // 表情默认不进入图片组；但被点击的那张必须加入，否则定位不到当前位置，会显示成组内第一张
            if (message instanceof EmoticonMessage && !isClicked(message, clicked)) {
                continue;
            }
            String path = imageMessage.getFilePath();
            if (StringUtils.isEmpty(path)) {
                continue;
            }
            if (source.items.isEmpty()) {
                source.oldestTime = message.getMessageTime();
            }
            if (isClicked(message, clicked)) {
                source.index = source.items.size();
                clickedIncluded = true;
            }
            source.items.add(new ImageItem(message.getId(), path, null));
            if (message.getId() != null) {
                source.loadedMessageIds.add(message.getId());
            }
        }
        // 被点击的图片不在已加载消息里（例如路径为空）时，单独预览它，避免错误地显示别的图片
        if (!clickedIncluded && clicked instanceof ImageMessage clickedImage) {
            String path = StringUtils.isNotEmpty(clickedImage.getFilePath())
                    ? clickedImage.getFilePath() : clickedImage.getSlavePath();
            if (StringUtils.isNotEmpty(path)) {
                return single(path);
            }
        }
        if (source.items.isEmpty()) {
            source.hasMoreOlder = false;
        }
        return source;
    }

    private static boolean isClicked(Message message, Message clicked) {
        if (clicked == null) {
            return false;
        }
        if (message == clicked) {
            return true;
        }
        return clicked.getId() != null && clicked.getId().equals(message.getId());
    }

    public ImageItem getCurrent() {
        if (index < 0 || index >= items.size()) {
            return null;
        }
        return items.get(index);
    }

    public String getCurrentPath() {
        ImageItem item = getCurrent();
        return item == null ? null : item.getPath();
    }

    public int size() {
        return items.size();
    }

    public int getIndex() {
        return index;
    }

    public boolean hasPrev() {
        return index > 0;
    }

    public boolean hasNext() {
        return index < items.size() - 1;
    }

    public void movePrev() {
        if (hasPrev()) {
            index--;
        }
    }

    public void moveNext() {
        if (hasNext()) {
            index++;
        }
    }

    /**
     * 是否还有更早的图片可加载（不看当前是否正在加载）
     */
    public boolean hasOlderAvailable() {
        return roomId != null && hasMoreOlder && oldestTime != null;
    }

    /**
     * 当前是否可以触发一次向前加载
     */
    public boolean canLoadOlder() {
        return hasOlderAvailable() && !loadingOlder;
    }

    /**
     * 从数据库查询更早的一批图片，按消息时间正序返回。
     * <p>
     * 该方法会在后台线程执行，只读取数据，不修改组内状态。
     */
    public OlderResult queryOlder() {
        if (roomId == null || !hasMoreOlder || oldestTime == null) {
            return OlderResult.EMPTY;
        }
        Contacts contacts = Core.getMemberMap().get(roomId);
        if (contacts == null) {
            log.warn("图片查看器加载历史失败，未找到会话：{}", roomId);
            return OlderResult.EMPTY;
        }
        String remarkName = ContactsTools.getContactRemarkNameByUserName(contacts);
        String nickName = ContactsTools.getContactNickNameByUserName(contacts);
        MessageMapper messageMapper = SpringContextHolder.getBean(MessageMapper.class);

        List<ImageItem> olderItems = new ArrayList<>();
        LocalDateTime cursor = oldestTime;
        boolean hasMore = true;
        // 时间文本格式不一致时，同一秒内的消息会被重复查询出来；
        // 整页都是已加载过的消息时继续把游标往前推，避免翻页卡在原地反复返回同一批图片。
        while (hasMore) {
            List<Message> olderMessages = messageMapper.selectImageBefore(roomId, remarkName, nickName, cursor, PAGE_SIZE);
            if (olderMessages == null || olderMessages.isEmpty()) {
                hasMore = false;
                break;
            }

            List<ImageItem> pageItems = new ArrayList<>();
            LocalDateTime oldestInPage = null;
            // SQL 按 message_time 倒序，插入到组头部需要反转成时间正序
            for (int i = olderMessages.size() - 1; i >= 0; i--) {
                Message message = olderMessages.get(i);
                if (oldestInPage == null) {
                    oldestInPage = message.getMessageTime();
                }
                if (!(message instanceof ImageMessage imageMessage) || StringUtils.isEmpty(imageMessage.getFilePath())) {
                    continue;
                }
                String messageId = message.getId();
                if (messageId != null && loadedMessageIds.contains(messageId)) {
                    continue;
                }
                pageItems.add(new ImageItem(messageId, imageMessage.getFilePath(), null));
            }

            hasMore = olderMessages.size() >= PAGE_SIZE;
            if (oldestInPage == null || !oldestInPage.isBefore(cursor)) {
                // 游标无法继续向前推进，直接结束，防止死循环
                hasMore = false;
            } else {
                cursor = oldestInPage;
            }

            if (!pageItems.isEmpty()) {
                olderItems = pageItems;
                break;
            }
        }
        if (olderItems.isEmpty()) {
            return new OlderResult(Collections.emptyList(), cursor, false);
        }
        return new OlderResult(olderItems, cursor, hasMore);
    }

    /**
     * 把后台查询到的历史图片插入到组头部，并保持当前查看位置不变。
     *
     * @return 实际新增的图片数量
     */
    public int applyOlder(OlderResult result) {
        if (result == null) {
            hasMoreOlder = false;
            return 0;
        }
        hasMoreOlder = result.hasMore;
        oldestTime = result.oldestTime;
        if (result.items.isEmpty()) {
            return 0;
        }
        items.addAll(0, result.items);
        index += result.items.size();
        for (ImageItem item : result.items) {
            if (item.getMsgId() != null) {
                loadedMessageIds.add(item.getMsgId());
            }
        }
        return result.items.size();
    }

    /**
     * 组内的一张图片：要么是本地路径，要么是内存图片
     */
    public static final class ImageItem {
        /**
         * 来源消息 id，内存图片 / 单张本地图片为 null
         */
        private final String msgId;
        private final String path;
        private final Image image;

        private ImageItem(String msgId, String path, Image image) {
            this.msgId = msgId;
            this.path = path;
            this.image = image;
        }

        public String getMsgId() {
            return msgId;
        }

        public String getPath() {
            return path;
        }

        public Image getImage() {
            return image;
        }
    }

    /**
     * 一次向前加载的结果
     */
    public static final class OlderResult {
        static final OlderResult EMPTY = new OlderResult(Collections.emptyList(), null, false);

        private final List<ImageItem> items;
        private final LocalDateTime oldestTime;
        private final boolean hasMore;

        private OlderResult(List<ImageItem> items, LocalDateTime oldestTime, boolean hasMore) {
            this.items = items;
            this.oldestTime = oldestTime;
            this.hasMore = hasMore;
        }
    }
}