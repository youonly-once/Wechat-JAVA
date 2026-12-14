package cn.shu.wechat.utils;

import lombok.extern.log4j.Log4j2;
import org.bytedeco.javacv.FFmpegFrameGrabber;
import org.bytedeco.javacv.FrameGrabber;
import org.bytedeco.javacv.Java2DFrameConverter;
import ws.schild.jave.EncoderException;
import ws.schild.jave.MultimediaObject;
import ws.schild.jave.info.MultimediaInfo;

import javax.imageio.ImageIO;
import java.awt.*;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;
import java.nio.file.Files;

/**
 * @作者 舒新胜
 * @项目 weixin
 * @创建时间 2/2/2021 5:02 PM
 */
@Log4j2
public class MediaUtil {

    /**
     * 获取视频时长 JDK自带的较快一点
     * @param source
     * @return
     */
    public static VideoInfo getVideoInfoFast(File source) {
        MultimediaObject object = new MultimediaObject(source);
        try {
            MultimediaInfo info = object.getInfo();
            long duration = info.getDuration() / 1_000;
            Integer height = info.getVideo().getSize().getHeight();
            Integer width = info.getVideo().getSize().getWidth();
            return new VideoInfo(
                    width,
                    height,
                    duration, null, null
            );
        } catch (EncoderException e) {
            log.error(e.getMessage(),e);
        }
        return new VideoInfo(
                100,
                50,
                0, null, null
        );
    }

    public static VideoInfo getVideoInfoSlow(File video) {
        try (FFmpegFrameGrabber grabber = new FFmpegFrameGrabber(video)) {
            grabber.start();
            int width = grabber.getImageWidth();
            int height = grabber.getImageHeight();
            long durationSeconds = grabber.getLengthInTime() / 1_000_000;

            grabber.stop();
            return new VideoInfo(
                    width,
                    height,
                    durationSeconds,null,null
            );

        } catch (Exception e) {
            log.error(e.getMessage(),e);
        }
        return new VideoInfo(
               100,
               50,
               0,null,null
        );
    }


    /**
     * 获取 视频预览图
     *
     * @param video 视频文件
     * @return
     */
    public static VideoInfo getVideoPic(Object context, File video,int maxWidth,int maxHeight) {
        try (FFmpegFrameGrabber grabber = new FFmpegFrameGrabber(video);
             Java2DFrameConverter converter = new Java2DFrameConverter();) {
            grabber.start();
            int width = grabber.getImageWidth();
            int height = grabber.getImageHeight();
            long durationSeconds = grabber.getLengthInTime() / 1_000_000;

            BufferedImage frame = converter.convert(grabber.grabImage());
            Image scaledImage = IconUtil.getScaledImageByMax(frame, maxWidth,maxHeight);
            grabber.stop();
            return new VideoInfo(width, height, durationSeconds, (BufferedImage)scaledImage,null);
        } catch (Exception e) {
            log.error(e.getMessage(), e);
        }
        return new VideoInfo(0, 0, 0,IconUtil.getBufferedImage(context, "/image/video.png"),null);
    }

    /**
     * 获取 视频预览图
     *
     * @param video 视频文件
     * @return
     */
    public static VideoInfo getVideoPic(Object context, File video,File outPutFile,int maxWidth,int maxHeight) {
        if (video.length()<=0){
            return new VideoInfo(0,0,0,null,null);
        }
        VideoInfo videoInfo = getVideoPic(context, video,maxWidth,maxHeight);
        try {
            Files.createDirectories(outPutFile.getParentFile().toPath());
            ImageIO.write(videoInfo.frame(),"png",outPutFile);
            return new VideoInfo(videoInfo.width, videoInfo.height, videoInfo.durationSeconds, null, outPutFile.getAbsolutePath());
        } catch (IOException e) {
            throw new RuntimeException(e);
        }
    }

    public record VideoInfo(
            int width,
            int height,
            long durationSeconds,
            BufferedImage frame,
            String picPath
    ) {}

    /**
     * 返回时间格式化后的表示
     *
     * @param totalSeconds 秒
     * @return 格式化后的时长，形如 mm:ss，超过一小时则为 h:mm:ss
     */
    public static String getSecString(long totalSeconds) {
        long hours = totalSeconds / 3600;
        long minutes = (totalSeconds % 3600) / 60;
        long seconds = totalSeconds % 60;

        if (hours > 0) {
            return String.format("%d:%02d:%02d", hours, minutes, seconds);
        } else {
            return String.format("%d:%02d", minutes, seconds);
        }
    }
}
