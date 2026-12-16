package cn.shu.wechat.task;

import cn.shu.wechat.api.DownloadTools;
import cn.shu.wechat.constant.DownloadStatus;
import cn.shu.wechat.constant.DownloadType;
import cn.shu.wechat.constant.ResourceExtType;
import cn.shu.wechat.entity.Message;
import cn.shu.wechat.entity.subtype.MapMessage;
import cn.shu.wechat.service.impl.LoginServiceImpl;
import cn.shu.wechat.swing.frames.MainFrame;
import cn.shu.wechat.utils.ExecutorServiceUtil;
import cn.shu.wechat.utils.IconUtil;
import cn.shu.wechat.utils.MediaUtil;
import cn.shu.wechat.utils.SpringContextHolder;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.Setter;
import lombok.extern.log4j.Log4j2;
import org.apache.commons.lang3.StringUtils;

import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.net.http.HttpResponse;
import java.util.concurrent.ArrayBlockingQueue;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.Callable;
import java.util.concurrent.CompletableFuture;
import java.util.function.Consumer;

/**
 * 下载任务类，支持多种下载类型（头像、资源、图片等）
 * 实现 Callable 接口，用于提交到线程池并返回结果
 * 泛型 R 表示任务下载结果的类型
 */
@Log4j2
public class DownloadTask<R> implements Callable<R> {

    /**
     * 下载过程进度队列（每次进度更新时追加）
     */
    @Getter(value = AccessLevel.PROTECTED)
    private final BlockingQueue<Long> processBlockingQueue = new ArrayBlockingQueue<>(100);
    /**
     * 微信资源路径（如头像路径）
     */
    @Getter
    @Setter
    protected String relativeUrl;
    /**
     * 任务唯一标识
     */
    @Setter
    private String taskId;
    /**
     * 下载资源 URL（适用于 HTTP 下载）
     */
    @Getter
    private String url;
    /**
     * 文件保存路径
     */
    @Getter
    @Setter
    private String destPath;
    /**
     * 用户名（用于下载头像等）
     */
    @Getter
    @Setter
    protected String userName;

    @Getter(value = AccessLevel.PROTECTED)
    @Setter(value = AccessLevel.PROTECTED)
    private volatile CompletableFuture<R> future;

    /**
     * 下载类型（由上层设置）
     */
    @Getter
    @Setter
    private DownloadType type;

    /**
     * 微信消息ID（适用于基于消息下载）
     */
    @Getter
    @Setter
    private String msgId;
    /**
     * 任务完成后的回调处理逻辑（可选）
     */
    @Getter(value = AccessLevel.PROTECTED)
    @Setter
    private Consumer<DownloadTask<R>> callback = null;
    /**
     * 当前下载任务的状态（默认 WAITING）
     */
    @Getter(value = AccessLevel.PROTECTED)
    private volatile DownloadStatus status = DownloadStatus.WAITING;
    /**
     * 下载结果，支持泛型返回
     */
    @Getter
    private volatile R result;

    @Setter
    private HttpResponse.BodyHandler<R> bodyHandler;

    /**
     * 消息体对象（适用于 FN 类型下载）
     */
    @Setter
    private Message msg;

    /**
     * 获取群成员
     */
    @Getter
    @Setter
    private String groupName;

    /**
     * 资源类型（如图片、视频等）
     */
    @Getter
    @Setter
    private String resourceType;

    //************视频缩略图***************
    @Getter
    @Setter
    private String videoPath;

    @Getter
    @Setter
    private String videoPicPath;

    @Getter
    @Setter
    private int maxHeight;

    @Getter
    @Setter
    private int maxWidth;
    //**********************

    private final long beginTime;
    private long endTime;

    @Getter
    @Setter
    private ResourceExtType resourceExtType;


    {
        beginTime = System.currentTimeMillis();
    }
    // 构造函数们（支持不同场景）

    public DownloadTask(Message msg, Consumer<DownloadTask<R>> callback) {
        this.msg = msg;
        this.callback = callback;
    }
    public DownloadTask(){

    }

    public DownloadTask(String taskId, String url, String destPath, Consumer<DownloadTask<R>> callback) {
        this.taskId = taskId;
        this.url = url;
        this.destPath = destPath;
        this.callback = callback;
    }

    public DownloadTask(Long msgId, String destPath, Consumer<DownloadTask<R>> callback) {
        this.msgId = String.valueOf(msgId);
        this.destPath = destPath;
        this.callback = callback;
    }

    public DownloadTask(String relativeUrl, String userName, Consumer<DownloadTask<R>> callback) {
        this.relativeUrl = relativeUrl;
        this.userName = userName;
        this.callback = callback;
    }

    public DownloadTask(String userName, Consumer<DownloadTask<R>> callback) {
        this.userName = userName;
        this.callback = callback;
    }
    /**
     * 拼接派生 taskId：类型名_标识1_标识2...（自动跳过空字段）。
     * getTaskId() 与按字符串回查 taskMap 的调用点（如 MessageAdapter 的图片懒加载）必须共用本方法，保证格式一致
     */
    public static String buildTaskId(DownloadType type, String... identities) {
        StringBuilder sb = new StringBuilder(type.name());
        for (String part : identities) {
            if (StringUtils.isNotEmpty(part)) {
                sb.append('_').append(part);
            }
        }
        return sb.toString();
    }


    public static String buildTaskId(String... identities) {
        return String.join("_", identities);
    }

    /**
     * 任务去重键。是否派生的唯一判据：该类型的 taskId 有没有被调用点按字符串回查
     * （DownloadManager.containsTask/getStatus/awaitDownload/completableFuture/getProcessLinkedBlockingDeque）。
     * 可派生（无人回查；统一各调用点拼写差异，类型前缀消除不同类型间的 key 碰撞）：
     *   GetBatchContacts / GetContacts / RESOURCE_BY_USERNAME / ByRelativeUrl / HEAD_IMAGE_BIG / ImgByMsgID / ImgByteByMsgID
     * 不可派生（taskId 身份即目标文件路径，FileUtil/MessageTools/IMsgHandlerFaceImpl/MessageAdapter 按路径做跨类型回查）：
     *   FN / RESOURCE_BY_MSGID / GenerateVideoPic / ByAbsoluteUrl
     * 标识字段缺失时回落到 taskId 字段，保证未按约定设置的调用点行为不变
     */
    public String getTaskId() {
        if (type == null) {
            return taskId;
        }
        taskId = switch (type) {
            case GetContacts->buildTaskId(type.name());
            case GetBatchContacts -> buildTaskId(type, groupName);

            case FN -> buildTaskId(destPath);
            case CROP_ICON -> buildTaskId(msg instanceof MapMessage m?m.getSlavePath():DownloadType.CROP_ICON.name());

            case HEAD_IMAGE_BIG-> buildTaskId(relativeUrl, userName);
            case HEAD_IMAGE_SMALL->{
                if (StringUtils.isNotEmpty(relativeUrl)) {
                   yield buildTaskId(type,relativeUrl);

                } else if (StringUtils.isNotEmpty(userName)) {
                    yield buildTaskId(type,userName);
                }else{
                    throw new RuntimeException("参数错误");
                }
            }

            case ImgByMsgID, ImgByteByMsgID -> buildTaskId(type,msg.getMsgId(), resourceType);

            case GenerateVideoPic-> buildTaskId(videoPicPath);
            default -> taskId;
        };
        return taskId;
    }
    /**
     * 任务执行入口，提交到线程池后自动调用
     * 根据不同类型进行下载，更新状态和进度
     *
     * @return 下载结果对象（R类型），失败返回 null
     */
    @Override
    public R call() {
        try {
            status = DownloadStatus.RUNNING;

            // 根据下载类型执行对应的工具方法
            switch (type) {
                case CROP_ICON:
                    //消息图片 视频 语音等资源下载
                    Boolean success = false;
                    try {
                        switch (msg){
                            case MapMessage m:
                                DownloadManager.awaitDownload(m.getFilePath(), 1000*60*5);
                                success = IconUtil.cropCenterToPath(m.getFilePath(),m.getSlavePath(), maxWidth, maxHeight);
                                break;
                            default:
                                throw new IllegalStateException("Unexpected value: " + msg);
                        }

                    } catch (IOException ex) {
                        throw new RuntimeException(ex);
                    }
                    this.result = (R) success;

                    break;
                case FN:
                    //消息图片 视频 语音等资源下载
                    if (bodyHandler != null) {
                        this.result = (R) DownloadTools.getDownloadFn(msg, resourceType, resourceExtType,bodyHandler);
                    } else {
                        InputStream inputStream = DownloadTools.getDownloadFn(msg, resourceType, resourceExtType,HttpResponse.BodyHandlers.ofInputStream());
                        DownloadTools.inputStreamToFile(inputStream, destPath, processBlockingQueue);
                        this.result = (R) msg;
                    }
                    break;
                case ImgByMsgID:
                    //通过byte数组获取BuuferedImage
                    DownloadTask<byte[]> downloadTask = new DownloadTask<>();
                    downloadTask.setMsg(msg);
                    downloadTask.setResourceType(resourceType);
                    downloadTask.setType(DownloadType.ImgByteByMsgID);
                    byte[] bytes = DownloadManager.submitAwait(downloadTask);
                    if (bytes == null || bytes.length == 0) {
                        throw new IOException("图片下载为空: msgId=" + msgId + ", type=" + resourceType);
                    }
                    BufferedImage image = DownloadTools.entity2Image(bytes);
                    if (image == null) {
                        throw new IOException("图片格式无法解析: msgId=" + msgId);
                    }
                    this.result = (R) image;
                    break;
                case ImgByteByMsgID:
                    if (resourceExtType == null) {
                        this.result = (R) DownloadTools.getDownloadFn(msg, resourceType,ResourceExtType.IMAGE, HttpResponse.BodyHandlers.ofByteArray());
                    }else{
                        this.result = (R) DownloadTools.getDownloadFn(msg, resourceType,resourceExtType, HttpResponse.BodyHandlers.ofByteArray());

                    }
                    break;

                case HEAD_IMAGE_BIG:
                    //url比HEAD_IMAGE_SMALL任务多个type是big
                    this.result = (R) DownloadTools.downloadBigHeadImg(relativeUrl, userName);
                    break;

                case HEAD_IMAGE_SMALL:
                    if (StringUtils.isNotEmpty(relativeUrl)) {
                        //本质都是调用downloadImgByAbsoluteUrl
                        this.result = (R) DownloadTools.downloadHeadImgByRelativeUrl(relativeUrl);

                    } else if (StringUtils.isNotEmpty(userName)) {
                        this.result = (R) DownloadTools.downloadHeadImgByUserName(userName);
                    }else{
                        throw new RuntimeException("参数错误");
                    }
                    break;

                case GetContacts:
                    LoginServiceImpl loginService = SpringContextHolder.getBean(LoginServiceImpl.class);
                     loginService.webWxGetContact();
                    break;
                case GetBatchContacts: {
                    loginService = SpringContextHolder.getBean(LoginServiceImpl.class);
                    if (StringUtils.isNotEmpty(groupName)){
                        loginService.WebWxBatchGetContact(groupName);
                    }else{
                        loginService.WebWxBatchGetContact();
                    }
                    break;
                }
                case GenerateVideoPic: {
                    this.result = (R)MediaUtil.getVideoPic(MainFrame.getContext(),new File(videoPath),new File(videoPicPath),maxWidth,maxHeight);
                    break;
                }
                default:
                    throw new IllegalArgumentException("未知下载类型: " + type);
            }
            if (callback != null) {
                ExecutorServiceUtil.getGlobalExecutorService().execute(() -> {
                    callback.accept(this);
                });

            }
            if (result == null
                    && type != DownloadType.GetContacts
                    && type != DownloadType.GetBatchContacts) {
                throw new Exception("result is null!");
            }
            endTime = System.currentTimeMillis();
            status = DownloadStatus.SUCCESS;
            log.info("资源下载完成({})({}ms)：{}", type.getDescription(), endTime - beginTime, this);
            return (R) result;

        } catch (Exception e) {
            endTime = System.currentTimeMillis();
            status = DownloadStatus.FAIL;
            log.error("下载文件失败({})({}ms)：{},{}", type.getDescription(), endTime - beginTime, this.toString(), e.getMessage(), e);
        }
        return null;
    }

    @Override
    public String toString() {
        return "DownloadTask{" +
                ", taskId='" + taskId + '\'' +
                ", status=" + status +
                ", result=" + result +
                ", relativeUrl='" + relativeUrl + '\'' +
                ", url='" + url + '\'' +
                ", destPath='" + destPath + '\'' +
                ", userName='" + userName + '\'' +
                ", type=" + type +
                ", msgId='" + msgId + '\'' +
                ", msg=" + msg +
                ", groupName='" + groupName + '\'' +
                ", resourceType='" + resourceType + '\'' +
                ", beginTime=" + beginTime +
                ", endTime=" + endTime +
                '}';
    }
}
