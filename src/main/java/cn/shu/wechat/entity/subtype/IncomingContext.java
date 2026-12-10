package cn.shu.wechat.entity.subtype;



import cn.shu.wechat.api.DownloadTools;
import cn.shu.wechat.constant.DownloadType;
import cn.shu.wechat.dto.request.msg.url.WXMsgUrl;
import cn.shu.wechat.dto.response.sync.AddMsgList;
import cn.shu.wechat.task.DownloadManager;
import cn.shu.wechat.task.DownloadTask;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.concurrent.CompletableFuture;

/**
 * 消息入站处理上下文
 * <p>
 * 封装 MsgCenter 中下载资源、格式化等能力，供 {@link MessageFactory#prepareIncoming} 的各子类实现调用。
 * <p>
 * 目的：让各类型消息的专属处理逻辑可以下沉到子类，而子类不需要直接依赖 MsgCenter 实例。
 */
public class IncomingContext {

    /**
     * 下载主资源文件（图片/视频/语音等）
     * 内部会自动调用 DownloadManager 提交异步下载任务
     *
     * @param msg      原始消息（会被写入 filePath）
     * @param filename 文件名（不含扩展名）
     * @param ext      扩展名（如 ".gif"、".mp3"、".mp4"）
     */
    public String downloadFile(AddMsgList msg, String filename, String ext) {
        String path = DownloadTools.getDownloadFilePath(msg, filename, ext);
        msg.setFilePath(path);
        DownloadTask<AddMsgList> downloadTask = new DownloadTask<>(msg, null);
        downloadTask.setType(DownloadType.FN);
        downloadTask.setDestPath(path);
        DownloadManager.submit(downloadTask);
        return path;
    }

    /**
     * 下载缩略图（图片/视频的小图）
     * 内部自动写入 msg.slavePath
     */
    public void downloadThumImg(AddMsgList msg, String filename, String ext) {
        String pathSlave = DownloadTools.getDownloadThumImgPath(msg, filename, ext);
        msg.setSlavePath(pathSlave);
        AddMsgList addMsgList = new AddMsgList();
        addMsgList.setMsgId(msg.getMsgId());
        addMsgList.setNewMsgId(msg.getNewMsgId());
        addMsgList.setSlavePath(pathSlave);
        addMsgList.setMsgType(cn.shu.wechat.constant.WxRespConstant.WXReceiveMsgCodeEnum.MSGTYPE_IMAGE.getCode());
        DownloadTask<String> downloadTask = new DownloadTask<>(addMsgList, null);
        downloadTask.setType(DownloadType.FN);
        downloadTask.setDestPath(pathSlave);
        downloadTask.setResourceType(WXMsgUrl.SLAVE_TYPE);
        DownloadManager.submit(downloadTask);
    }

    /**
     * 通过 MsgId 下载文件（小程序卡片等场景）
     */
    public void downloadFileByMsg(AddMsgList msg, String filename, String ext) {
        String path = DownloadTools.getDownloadFilePath(msg, filename, ext);
        msg.setFilePath(path);
        Path pathP = Paths.get(path);
        DownloadTask<byte[]> downloadTask = new DownloadTask<>();
        downloadTask.setMsgId(msg.getMsgId());
        downloadTask.setTaskId(msg.getMsgId() + WXMsgUrl.SLAVE_TYPE);
        downloadTask.setType(DownloadType.ImgByteByMsgID);
        downloadTask.setResourceType(WXMsgUrl.SLAVE_TYPE);

        DownloadManager.submit(downloadTask).thenCompose(bytes -> {
            if (bytes == null || bytes.length == 0) {
                downloadTask.setResourceType(WXMsgUrl.SLAVE_TYPE);
                downloadTask.setTaskId(msg.getMsgId() + WXMsgUrl.SLAVE_TYPE);
                return DownloadManager.submit(downloadTask);
            } else {
                return CompletableFuture.completedFuture(bytes);
            }
        }).thenAccept(bytes -> {
            if (bytes != null && bytes.length > 0) {
                try {
                    Files.createDirectories(pathP.getParent());
                    Files.write(Paths.get(path), bytes);
                } catch (IOException e) {
                    throw new RuntimeException(e);
                }
            }
        });
    }
}
