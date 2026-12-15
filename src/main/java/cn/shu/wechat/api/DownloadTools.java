package cn.shu.wechat.api;

import cn.shu.wechat.configuration.WechatConfiguration;
import cn.shu.wechat.constant.DownloadType;
import cn.shu.wechat.constant.ResourceExtType;
import cn.shu.wechat.constant.WxRespConstant;
import cn.shu.wechat.constant.WxURLEnum;
import cn.shu.wechat.core.Core;
import cn.shu.wechat.dto.request.msg.url.WXMsgUrl;
import cn.shu.wechat.dto.response.sync.AddMsgList;
import cn.shu.wechat.entity.Contacts;
import cn.shu.wechat.entity.Message;
import cn.shu.wechat.entity.subtype.*;
import cn.shu.wechat.entity.subtype.app.AppMessage;
import cn.shu.wechat.task.DownloadManager;
import cn.shu.wechat.task.DownloadTask;
import cn.shu.wechat.utils.DateUtils;
import cn.shu.wechat.utils.HttpUtil;
import cn.shu.wechat.utils.SpringContextHolder;
import lombok.extern.log4j.Log4j2;
import org.apache.commons.lang3.StringUtils;
import org.apache.commons.lang3.ThreadUtils;

import javax.imageio.ImageIO;
import javax.swing.*;
import java.awt.*;
import java.awt.image.BufferedImage;
import java.io.*;
import java.net.http.HttpResponse;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardOpenOption;
import java.time.Duration;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.CompletableFuture;

import static cn.shu.wechat.utils.HttpUtil.getProgressBytesBodyHandler;

/**
 * 下载工具类
 *
 * @author SXS
 * @version 1.1
 * @date 创建时间：2017年4月21日 下午11:18:46
 */
@Log4j2
public class DownloadTools {

    /**
     * 配置文件
     */
    private final static WechatConfiguration WECHAT_CONFIGURATION = SpringContextHolder.getBean(WechatConfiguration.class);


    public static <R> R getDownloadFn(Message msg, String type, ResourceExtType resourceExtType, HttpResponse.BodyHandler<R> voidBodyHandler) throws IOException, InterruptedException {
        Map<String, String> headerMap = new HashMap<String, String>();

        String url;
        R inputStream = null;
        switch (msg){

            case EmoticonMessage m->{
                url = String.format(WxURLEnum.WEB_WX_GET_MSG_IMG.getUrl(), (String)Core.getLoginResultData().getUrl());
                inputStream = downloadEntityByMsgID(url, String.valueOf(msg.getMsgId()), WXMsgUrl.BIG_TYPE, headerMap, voidBodyHandler);
                break;
            }
            case ImageMessage m->{
                url = String.format(WxURLEnum.WEB_WX_GET_MSG_IMG.getUrl(), (String) Core.getLoginResultData().getUrl());
                inputStream = downloadEntityByMsgID(
                        url,String.valueOf(m.getMsgId())
                        ,type,headerMap, voidBodyHandler);
                break;
            }
            case VoiceMessage m->{
                url = String.format(WxURLEnum.WEB_WX_GET_VOICE.getUrl(), (String)Core.getLoginResultData().getUrl());
                inputStream = downloadEntityByMsgID(
                        url,String.valueOf(m.getMsgId())
                        ,null,headerMap, voidBodyHandler);
                break;
            }
            case VideoMessage m when ResourceExtType.IMAGE == resourceExtType ->{
                url = String.format(WxURLEnum.WEB_WX_GET_MSG_IMG.getUrl(), (String) Core.getLoginResultData().getUrl());
                inputStream = downloadEntityByMsgID(
                        url,String.valueOf(m.getMsgId())
                        ,type,headerMap, voidBodyHandler);
                break;

            }
            case VideoMessage m  ->{
                headerMap.put("Range", "bytes=0-");
                url = String.format(WxURLEnum.WEB_WX_GET_VIEDO.getUrl(), (String)Core.getLoginResultData().getUrl());
                inputStream = downloadEntityByMsgID(
                        url,String.valueOf(m.getMsgId())
                        ,null,headerMap, voidBodyHandler);
                break;
            }
            case AppMessage m when ResourceExtType.IMAGE == resourceExtType->{

                url = String.format(WxURLEnum.WEB_WX_GET_MSG_IMG.getUrl(), (String) Core.getLoginResultData().getUrl());
                inputStream = downloadEntityByMsgID(
                        url,String.valueOf(m.getMsgId())
                        ,type,headerMap, voidBodyHandler);
                break;

            }
            case AppMessage m->{

                    url = String.format(WxURLEnum.WEB_WX_GET_MEDIA.getUrl(), (String)  Core.getLoginResultData().getFileUrl());
                    Map<String,String> params = new HashMap<>();
                    params.put("sender", m.getFromUsername());
                    params.put("mediaid", m.getMediaId());
                    params.put("filename", m.getFileName());
                    inputStream = HttpUtil.doGet(url, params, headerMap, true, voidBodyHandler);


                break;

            }
            case MapMessage m->{
                inputStream = HttpUtil.doGet(m.getThumbUrl(), null, null, false, voidBodyHandler);
                break;
            }

            default -> throw new IllegalStateException("Unexpected value: " + msg);
        }

        return inputStream;

    }




    public static String inputStreamToFile(InputStream inputStream, String destPath, BlockingQueue<Long> process) throws Exception {
        Path path = Path.of(destPath);
        if (path.getParent()!=null) {
            try {
                Files.createDirectories(path.getParent());
            } catch (IOException e) {
                pushSignal(process,-1L);
                throw e;
            }
        }
        try (
                OutputStream out = Files.newOutputStream(
                        path,
                        StandardOpenOption.CREATE,
                        StandardOpenOption.TRUNCATE_EXISTING
                )
        ) {
            byte[] buffer = new byte[ 1024];
            long totalBytes = 0;
            int bytesRead;

            while ((bytesRead = inputStream.read(buffer)) != -1) {
                if (Thread.currentThread().isInterrupted()) {
                    throw new InterruptedIOException("download interrupted");
                }
                out.write(buffer, 0, bytesRead);
                out.flush();
                totalBytes += bytesRead;
                if (process != null) {
                    process.offer(totalBytes); // 推送已下载字节数
                }
            }
            pushSignal(process,-2L);

        }catch (Exception e) {
            pushSignal(process,-1L);
            throw e;
        }
        return destPath;
    }
    public static void pushSignal(BlockingQueue<Long> q, long signal) {
        if (q == null) return;
        while(!q.offer(signal)){
            // 队列满时挤掉一个最旧的进度值，保证失败、成功标志被消费者感知
            q.poll();
        }
    }
    /**
     * 下载缩略图
     *
     * @param msgId 消息id
     * @param path  保存路径
     * @return {@code true} 下载成功
     * {@code false} 下载失败
     * @author SXS
     * @date 2017年4月21日 下午11:00:25
     */
    public static void downloadFileByMsgId(String msgId, String path, BlockingQueue<Long> progress) throws Exception {
        String url = String.format(WxURLEnum.WEB_WX_GET_MSG_IMG.getUrl(), Core.getLoginResultData().getUrl());
        HttpResponse.BodyHandler<Void> voidBodyHandler = getProgressBytesBodyHandler(progress, path);
        downloadEntityByMsgID(url, msgId, WXMsgUrl.SLAVE_TYPE, null, voidBodyHandler);

    }

    /**
     * entity 2 file
     *
     * @param entity
     * @param path
     */

    /**
     * entity to image
     * @param entity entity
     * @return
     */
    public static BufferedImage entity2Image(byte[] entity) throws IOException {
        if (entity == null || entity.length == 0) {
            throw new IOException("entity is null or empty");
        }

        try (ByteArrayInputStream bais = new ByteArrayInputStream(entity)) {
            return ImageIO.read(bais);
        }
    }
    /**
     * entity to ImageIcon
     * @param bytes entity
     * @return
     */
    private static ImageIcon entity2ImageIcon(byte[] bytes){
        if (bytes == null || bytes.length == 0) {
            return null;
        }
        return new ImageIcon(bytes);
    }
    /**
     * 下载微信大头像
     *
     * @param relativeUrl 微信头像地址
     * @param userName    用户名
     * @return 下载成功头像保存路径
     * 下载失败 ""
     */
    public static String downloadBigHeadImg(String relativeUrl, String userName) throws IOException, InterruptedException {
        //获取远端对象字节数组
        String url = String.format(WxURLEnum.WEB_WX_GET_HEAD_IMAGE_BIG.getUrl(), relativeUrl);
        return downloadHeadImg(url, userName);

    }

    /**
     * 下载头像
     *
     * @param relativeUrl 微信头像地址
     * @param userName    用户名
     * @return 下载成功头像保存路径
     * 下载失败 ""
     */
    private static String downloadHeadImgThum(String relativeUrl, String userName) throws IOException, InterruptedException {

        //获取远端对象字节数组
        String url = String.format(WxURLEnum.WEB_WX_GET_HEAD_IMAGE_THUM.getUrl(), relativeUrl);
        return downloadHeadImg(url,userName);

    }

    /**
     * 根据用户名生成头像保存路径
     * @param userName
     * @return
     * @throws IOException
     */
    public static Path generateHeadDownLoadPath(String userName) throws IOException {
        //判断是群成员还是好友
        String remarkNameByUserName = userName;
        String groupName = "";

        if (Core.getMemberMap().containsKey(userName)) {
            //好友
            remarkNameByUserName = ContactsTools.getContactDisplayNameByUserName(userName);
        } else {
            Contacts groupOfMember = ContactsTools.getGroupOfMember(userName);
            if (groupOfMember != null) {
                //群成员
                groupName = ContactsTools.getContactDisplayNameByUserName(groupOfMember.getUsername());
                remarkNameByUserName = ContactsTools.getMemberDisplayNameOfGroupObj(groupOfMember, userName);
            }

        }

        if (StringUtils.isEmpty(remarkNameByUserName)) {
            remarkNameByUserName = userName;
        }
        remarkNameByUserName = DownloadTools.replace(remarkNameByUserName);


        Path saveDir = Paths.get(WECHAT_CONFIGURATION.getBasePath(), "headimg", groupName, remarkNameByUserName);
        Path savePath = saveDir.resolve(UUID.randomUUID().toString().replace("-", "") + ".jpg");
        if (Files.notExists(saveDir)) {
            Files.createDirectories(saveDir);
        }
        return savePath;
    }

    /**
     * 下载头像
     *
     * @param url      头像地址全路径
     * @param userName 用户名
     * @return 下载成功头像保存路径
     * 下载失败 ""
     */
    private static String downloadHeadImg(String url, String userName) throws IOException, InterruptedException {

        Path path = HttpUtil.doGet(url, null, null, false, HttpResponse.BodyHandlers.ofFile(generateHeadDownLoadPath(userName)));


        return path.toString();
    }

    /**
     * 下载头像缩略图
     *
     * @param relativeUrl 微信头像地址
     * @return Image对象
     */
    public static Image downloadHeadImgByRelativeUrl(String relativeUrl) throws IOException, InterruptedException {
        String url = String.format(WxURLEnum.WEB_WX_GET_HEAD_IMAGE_THUM.getUrl(), relativeUrl);
        return downloadImgByAbsoluteUrl(url);

    }

    /**
     * 下载图片
     *
     * @param url 图片地址
     * @return Image对象
     */
    private static BufferedImage downloadImgByAbsoluteUrl(String url) throws IOException, InterruptedException {
        byte[] bytes = HttpUtil.doGet(url, null, null, true, HttpResponse.BodyHandlers.ofByteArray());

        return entity2Image(bytes);
    }


    /**
     * 下载图片根据消息id
     * @param msgId 消息ID
     * @param type 类型
     * @return Image
     */
    public static BufferedImage downloadImgByMsgID(String msgId,String type) throws IOException, InterruptedException {
        return entity2Image(downloadImgEntityByMsgID(msgId, type, HttpResponse.BodyHandlers.ofByteArray()));
    }


    /**
     * 下载图片根据消息id
     * @param msgId 消息ID
     * @param type 类型
     * @return Image
     */
    public static<R> R  downloadImgEntityByMsgID(String msgId, String type,HttpResponse.BodyHandler<R> bodyHandler) throws IOException, InterruptedException {
        String url = String.format(WxURLEnum.WEB_WX_GET_MSG_IMG.getUrl(), (String)Core.getLoginResultData().getUrl());
        return downloadEntityByMsgID(
                url, String.valueOf(msgId), type
                , null, bodyHandler);
    }
    /**
     * 下载资源根据消息id
     *
     * @param msgId 消息ID
     * @param type  类型
     * @return Image
     */
    private static<R> R downloadEntityByMsgID(String url, String msgId, String type, Map<String, String> headerMap, HttpResponse.BodyHandler<R> bodyHandler) throws IOException, InterruptedException {

        Map<String,String> params = new HashMap<>();
        params.put("msgid", String.valueOf(msgId));
        if (StringUtils.isNotEmpty(type)){
            params.put("type", type);
        }
        params.put("skey", Core.getLoginResultData().getBaseRequest().getSKey());
        return HttpUtil.doGet(url, params, headerMap, bodyHandler);
    }
    /**
     * 替换字符串中不能用于创建文件或文件夹的字符
     *
     * @param string 字符串
     * @return 处理的字符串
     */
    public static String replace(String string) {
        if (string == null) {
            return null;
        }
        string = string.replace("/", "").
                replace("|", "").
                replace("\\", "").
                replace("*", "").
                replace(":", "").
                replace("\"", "").
                replace("?", "").
                replace("<", "").
                replace("<", "").
                replace(" ", "").
                replace("\n", "").
                replace("\r", "").
                replace("\t", "").
                replace(">", "");
        return string;

    }


    /**
     * 获取缩略图文件保存文章
     *
     * @param msg 接收的消息对象
     * @return {@code String} 消息资源文件保存路径
     * {@code null} 获取失败或无需下载的资源
     * @return 路径
     */
    public static String getDownloadThumImgPath(Message msg, String fileName, String ext) {

        String downloadFilePath = getDownloadFilePath(msg, fileName, ext);
        downloadFilePath = downloadFilePath + "_slave.gif";

        return downloadFilePath;
    }

    /**
     * 获取消息资源文件保存路径
     *
     * @param msg 接收的消息对象
     * @return {@code String} 消息资源文件保存路径
     * {@code null} 获取失败或无需下载的资源
     * @return 路径
     */
    public static String getDownloadFilePath(Message msg, String fileName, String ext) {
        //发消息的用户或群名称
        String username = ContactsTools.getContactDisplayNameByUserName(msg.getFromUsername());
        username = replace(username);

        //群成员名称
        String groupUsername = "";
        if (msg.isGroup() && msg.getFromMemberOfGroupUsername() != null) {
            groupUsername = ContactsTools.getMemberDisplayNameOfGroup(msg.getFromUsername(),msg.getFromMemberOfGroupUsername());
        }
        groupUsername = groupUsername == null ? "" : replace(groupUsername);
        //basePath/消息类型/用户或群名/群成员名称/日期/文件名-日期.类型
        String path = WECHAT_CONFIGURATION.getBasePath() + File.separator + msg.getMsgType()
                + File.separator + username
                + File.separator + groupUsername
                + File.separator + DateUtils.format(System.currentTimeMillis(), "yyyy-MM-dd")
                + File.separator;

        fileName = fileName.substring(0,fileName.length()-ext.length())+ "-"
                + DateUtils.format(System.currentTimeMillis(), "yyyy-MM-dd-HH-mm-ss")
                + ext;


        return path + fileName;
    }


    /**
     * 根据UserName下载头像
     * @param username 用户名
     * @return 头像
     */
    public static Image downloadHeadImgByUserName(String username) throws IOException, InterruptedException {
        //获取远端对象字节数组
        String url = String.format(WxURLEnum.WEB_WX_GET_HEAD_IMAGE.getUrl(),
                Core.getLoginResultData().getUrl(),System.currentTimeMillis(),username);
        return downloadImgByAbsoluteUrl(url);
    }

    /**
     * 下载主资源文件（图片/视频/语音等）
     * 内部会自动调用 DownloadManager 提交异步下载任务
     *
     * @param msg      原始消息（会被写入 filePath）
     * @param ext      扩展名（如 ".gif"、".mp3"、".mp4"）
     */
    public static String downloadFile(Message msg, String ext) {
        String path = DownloadTools.getDownloadFilePath(msg ,msg.getMsgId(), ext);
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
    public static String downloadThumImg(Message msg, String ext) {
        String pathSlave = DownloadTools.getDownloadThumImgPath(msg, msg.getMsgId(), ext);

        DownloadTask<String> downloadTask = new DownloadTask<>(msg, null);
        downloadTask.setType(DownloadType.FN);
        downloadTask.setDestPath(pathSlave);
        downloadTask.setResourceExtType(ResourceExtType.IMAGE);
        downloadTask.setResourceType(WXMsgUrl.SLAVE_TYPE);
        DownloadManager.submit(downloadTask);
        return pathSlave;
    }

    /**
     * 通过 MsgId 下载文件（小程序卡片等场景）
     */
    public static String downloadFileByMsg(Message msg, String ext) {
        String path = DownloadTools.getDownloadFilePath(msg, msg.getMsgId(), ext);
        Path pathP = Paths.get(path);
        DownloadTask<byte[]> downloadTask = new DownloadTask<>();
        downloadTask.setMsg(msg);
        downloadTask.setResourceExtType(ResourceExtType.IMAGE);
        downloadTask.setType(DownloadType.ImgByteByMsgID);
        downloadTask.setResourceType(WXMsgUrl.SLAVE_TYPE);

        DownloadManager.submit(downloadTask).thenCompose(bytes -> {
            if (bytes == null || bytes.length == 0) {
                downloadTask.setResourceType(WXMsgUrl.BIG_TYPE);
                downloadTask.setTaskId(msg.getMsgId() + WXMsgUrl.BIG_TYPE);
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
        return path;
    }
}
