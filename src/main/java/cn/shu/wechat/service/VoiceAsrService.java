package cn.shu.wechat.service;

import com.alibaba.dashscope.audio.asr.recognition.Recognition;
import com.alibaba.dashscope.audio.asr.recognition.RecognitionParam;
import com.alibaba.dashscope.audio.asr.recognition.RecognitionResult;
import com.alibaba.dashscope.common.ResultCallback;
import com.alibaba.dashscope.utils.Constants;
import lombok.extern.slf4j.Slf4j;
import org.bytedeco.javacv.FFmpegFrameGrabber;
import org.bytedeco.javacv.FrameGrabber;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.io.FileInputStream;
import java.nio.ByteBuffer;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.function.Consumer;

/**
 * 阿里云实时语音识别服务
 * 使用 paraformer-realtime-v2 模型，WebSocket 实时流识别
 */
@Slf4j
@Service
public class VoiceAsrService {

    @Value("${aliyun.bailian.apikey}")
    private String apiKey;

    @Value("${aliyun.bailian.workspace-id}")
    private String workspaceId;
    public void recognize(String filePath,
                          Consumer<String> onUpdate,
                          Consumer<String> onComplete,
                          Consumer<String> onError) {

        String format = "mp3";
        int sampleRate = 16000;
        //注释提高效率
//        try( FFmpegFrameGrabber grabber =
//                 new FFmpegFrameGrabber(filePath)){
//        grabber.start();
//            format = grabber.getFormat();
//             sampleRate = grabber.getSampleRate();
//        } catch (FrameGrabber.Exception e) {
//            log.error(e.getMessage());
//        }
        recognize(filePath,format,sampleRate,onUpdate,onComplete,onError);

    }
    /**
     * 识别本地音频文件为文本
     *
     * @param filePath  本地音频文件路径
     * @param format    音频格式（mp3/wav/pcm）
     * @param onUpdate  中间结果回调（实时增量文本）
     * @param onComplete 完整结果回调（最终文本）
     * @param onError   错误回调
     */
    public void recognize(String filePath, String format,int sampleRate,
                          Consumer<String> onUpdate,
                          Consumer<String> onComplete,
                          Consumer<String> onError) {
        new Thread(() -> {
            try {
                // 构建 WebSocket URL（参考 Main.java 样例）
                Constants.baseWebsocketApiUrl =
                        String.format("wss://%s.cn-beijing.maas.aliyuncs.com/api-ws/v1/inference", workspaceId);

                RecognitionParam param = RecognitionParam.builder()
                        .apiKey(apiKey)
                        .model("paraformer-realtime-v2")
                        .format(format)
                        .sampleRate(sampleRate)
                        .parameter("language_hints", new String[]{"zh", "en"})
                        .build();

                Recognition recognizer = new Recognition();
                StringBuilder fullText = new StringBuilder();

                ResultCallback<RecognitionResult> callback = new ResultCallback<>() {
                    @Override
                    public void onEvent(RecognitionResult message) {
                        try {
                            String text = message.getSentence().getText();
                            if (text == null || text.isEmpty()) return;

                            if (message.isSentenceEnd()) {
                                fullText.append(text);
                                // 完整句子结束，推送更新
                                if (onUpdate != null) {
                                    onUpdate.accept(fullText.toString());
                                }
                            } else {
                                // 中间结果，实时推送（当前句进行中）
                                if (onUpdate != null) {
                                    onUpdate.accept(fullText + text);
                                }
                            }
                        } catch (Exception e) {
                            log.warn("ASR onEvent 异常", e);
                        }
                    }

                    @Override
                    public void onComplete() {
                        log.info("ASR 识别完成: {}", fullText);
                        if (onComplete != null) {
                            onComplete.accept(fullText.toString());
                        }
                    }

                    @Override
                    public void onError(Exception e) {
                        log.error("ASR 识别错误", e);
                        if (onError != null) {
                            onError.accept(e.getMessage());
                        }
                    }
                };

                Path path = Paths.get(filePath);
                recognizer.call(param, callback);

                // 按块读取音频文件并发送
                try (FileInputStream fis = new FileInputStream(path.toFile())) {
                    // 3200 字节 ≈ 16kHz × 200ms（参考 Main.java）
                    byte[] buffer = new byte[3200];
                    int bytesRead;
                    while ((bytesRead = fis.read(buffer)) != -1) {
                        ByteBuffer byteBuffer;
                        if (bytesRead < buffer.length) {
                            byteBuffer = ByteBuffer.wrap(buffer, 0, bytesRead);
                        } else {
                            byteBuffer = ByteBuffer.wrap(buffer);
                        }
                        recognizer.sendAudioFrame(byteBuffer);
                        Thread.sleep(100);
                    }
                }

                recognizer.stop();

            } catch (Exception e) {
                log.error("ASR 识别失败", e);
                if (onError != null) {
                    onError.accept(e.getMessage());
                }
            } finally {
                // 关闭 WebSocket 连接
                // 注意：Recognition.complete() 可能在 call 内部已经关闭，这里做兜底
            }
        }).start();
    }

}
