package cn.shu.wechat.utils;

import cn.shu.wechat.api.DownloadTools;
import cn.shu.wechat.configuration.WechatConfiguration;
import com.alibaba.fastjson.JSON;
import lombok.extern.log4j.Log4j2;

import javax.net.ssl.SSLParameters;
import java.io.IOException;
import java.io.OutputStream;
import java.net.*;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.net.http.HttpTimeoutException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.time.Duration;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.atomic.AtomicLong;

import static cn.shu.wechat.api.DownloadTools.pushSignal;


/**
 * HTTP访问类，对Apache HttpClient进行简单封装，适配器模式
 *
 * @author ShuXinSheng
 * @version 1.1
 * @date 创建时间：2017年4月9日 下午7:05:04
 */
@Log4j2
public class HttpUtil {

    private static final SSLParameters sslParameters = new SSLParameters();

    static {
        //复用失效连接导致的 HTTP/1.1 header parser received no bytes 将连接活跃时间缩小
        System.setProperty("jdk.httpclient.keepalive.timeout", "10");
        // 防止SSL错误
        //System.setProperty("jsse.enableSNIExtension", "false");
        sslParameters.setServerNames(Collections.emptyList());
    }

    private static final CookieManager cookieManager = new CookieManager(null, CookiePolicy.ACCEPT_ALL);



    private static final HttpClient clientWithRedirect = HttpClient.newBuilder()
                    .cookieHandler(cookieManager)
                    .followRedirects(HttpClient.Redirect.NORMAL)
                    .sslParameters(sslParameters)
                    .build();

    private static final HttpClient clientNoRedirect = HttpClient.newBuilder()
            .cookieHandler(cookieManager)
            .followRedirects(HttpClient.Redirect.NEVER)
            .sslParameters(sslParameters)
            .build();

    private HttpUtil() {

    }


    public static HttpResponse.BodyHandler<Void> getProgressBytesBodyHandler(BlockingQueue<Long> process, Path path) throws IOException {
        if (path.getParent()!=null) {
            try {
                Files.createDirectories(path.getParent());
            } catch (IOException e) {
                pushSignal(process,-1L);
                throw e;
            }
        }
        // 追加写入文件
        return HttpResponse.BodyHandlers.ofByteArrayConsumer(bytesOptional -> {
            long len =0;
            if (bytesOptional.isPresent()) {
                byte[] bytes = bytesOptional.get();
                try (OutputStream out = Files.newOutputStream(path, StandardOpenOption.CREATE, StandardOpenOption.APPEND)) {
                    out.write(bytes);
                    len+=bytes.length;
                    if (process!=null){
                        process.offer(len);
                    }
                } catch (Exception e) {
                    log.error(e.getMessage());
                    DownloadTools.pushSignal(process,-1L);
                }
            } else {
                DownloadTools.pushSignal(process,-2L);
            }
        });
    }

    public static HttpResponse.BodyHandler<Void> getProgressBytesBodyHandler(BlockingQueue<Long> process, String path) throws IOException {
        return getProgressBytesBodyHandler(process, Path.of(path));
    }

    public static <R> HttpResponse.BodyHandler<R> getJsonEntityBodyHandler(Class<R> clazz){
        return responseInfo -> HttpResponse.BodySubscribers.mapping(
                HttpResponse.BodySubscribers.ofString(StandardCharsets.UTF_8),
                s -> {
                    return JSON.parseObject(s,clazz);
                });
    }

    private final static WechatConfiguration config = SpringContextHolder.getBean(WechatConfiguration.class);

    /** 最大重试次数（针对 content-length 不匹配等网络抖动类 IOException） */
    private static final int MAX_RETRY = 3;

    public static<R> R doPost(String url, String jsonBody, HttpResponse.BodyHandler<R> bodyHandler) throws IOException, InterruptedException {
        HttpRequest request = HttpRequest.newBuilder()
                .timeout(Duration.ofMinutes(5))
                .uri(URI.create(url))
                .header("Content-Type", "application/json; charset=utf-8")
                .header("User-Agent", config.getUserAgent())
                .header("client-version", "2.0.0")
                .header("extspam", "Gp8ICJkIEpkICggwMDAwMDAwMRAGGoAI1GiJSIpeO1RZTq9QBKsRbPJdi84ropi16EYI10WB6g74sGmRwSNXjPQnYUKYotKkvLGpshucCaeWZMOylnc6o2AgDX9grhQQx7fm2DJRTyuNhUlwmEoWhjoG3F0ySAWUsEbH3bJMsEBwoB//0qmFJob74ffdaslqL+IrSy7LJ76/G5TkvNC+J0VQkpH1u3iJJs0uUYyLDzdBIQ6Ogd8LDQ3VKnJLm4g/uDLe+G7zzzkOPzCjXL+70naaQ9medzqmh+/SmaQ6uFWLDQLcRln++wBwoEibNpG4uOJvqXy+ql50DjlNchSuqLmeadFoo9/mDT0q3G7o/80P15ostktjb7h9bfNc+nZVSnUEJXbCjTeqS5UYuxn+HTS5nZsPVxJA2O5GdKCYK4x8lTTKShRstqPfbQpplfllx2fwXcSljuYi3YipPyS3GCAqf5A7aYYwJ7AvGqUiR2SsVQ9Nbp8MGHET1GxhifC692APj6SJxZD3i1drSYZPMMsS9rKAJTGz2FEupohtpf2tgXm6c16nDk/cw+C7K7me5j5PLHv55DFCS84b06AytZPdkFZLj7FHOkcFGJXitHkX5cgww7vuf6F3p0yM/W73SoXTx6GX4G6Hg2rYx3O/9VU2Uq8lvURB4qIbD9XQpzmyiFMaytMnqxcZJcoXCtfkTJ6pI7a92JpRUvdSitg967VUDUAQnCXCM/m0snRkR9LtoXAO1FUGpwlp1EfIdCZFPKNnXMeqev0j9W9ZrkEs9ZWcUEexSj5z+dKYQBhIICviYUQHVqBTZSNy22PlUIeDeIs11j7q4t8rD8LPvzAKWVqXE+5lS1JPZkjg4y5hfX1Dod3t96clFfwsvDP6xBSe1NBcoKbkyGxYK0UvPGtKQEE0Se2zAymYDv41klYE9s+rxp8e94/H8XhrL9oGm8KWb2RmYnAE7ry9gd6e8ZuBRIsISlJAE/e8y8xFmP031S6Lnaet6YXPsFpuFsdQs535IjcFd75hh6DNMBYhSfjv456cvhsb99+fRw/KVZLC3yzNSCbLSyo9d9BI45Plma6V8akURQA/qsaAzU0VyTIqZJkPDTzhuCl92vD2AD/QOhx6iwRSVPAxcRFZcWjgc2wCKh+uCYkTVbNQpB9B90YlNmI3fWTuUOUjwOzQRxJZj11NsimjOJ50qQwTTFj6qQvQ1a/I+MkTx5UO+yNHl718JWcR3AXGmv/aa9rD1eNP8ioTGlOZwPgmr2sor2iBpKTOrB83QgZXP+xRYkb4zVC+LoAXEoIa1+zArywlgREer7DLePukkU6wHTkuSaF+ge5Of1bXuU4i938WJHj0t3D8uQxkJvoFi/EYN/7u2P1zGRLV4dHVUsZMGCCtnO6BBigFMAA=")
                .header("referer", "https://wx.qq.com/?&lang=zh_CN&target=t")
                .POST(HttpRequest.BodyPublishers.ofString(jsonBody))
                .build();

        IOException lastException = null;
        for (int attempt = 1; attempt <= MAX_RETRY; attempt++) {
            try {
                HttpResponse<R> response = clientWithRedirect.send(request, bodyHandler);
                return response.body();
            } catch (HttpTimeoutException e) {
                // 超时不重试，直接抛出
                log.error("请求超时: {}", url, e);
                throw e;
            } catch (IOException e) {
                lastException = e;
                // content-length 不匹配、连接被重置等网络抖动类异常才重试
                if (isRetryableIoException(e) && attempt < MAX_RETRY) {
                    long backoff = 500L * attempt; // 1s, 2s, 3s
                    log.warn("请求失败（第 {}/{} 次），{}ms 后重试: {} - {}", attempt, MAX_RETRY, backoff, url, e.getMessage());
                    Thread.sleep(backoff);
                } else {
                    log.error("请求失败，已达最大重试次数或不可重试: {}", url, e);
                    throw e;
                }
            }
        }
        throw lastException;
    }

    /**
     * 判断 IOException 是否属于可重试的网络抖动类异常。
     * 微信服务器偶尔会在 HTTP/1.1 下提前关闭连接，导致
     * "fixed content-length: X, bytes received: Y" 或 SSL BUFFER_UNDERFLOW。
     */
    private static boolean isRetryableIoException(IOException e) {
        String msg = e.getMessage();
        if (msg == null) {
            // 检查 cause
            Throwable cause = e.getCause();
            if (cause != null) msg = cause.getMessage();
        }
        if (msg == null) return false;
        return msg.contains("fixed content-length")
                || msg.contains("BUFFER_UNDERFLOW")
                || msg.contains("Connection reset")
                || msg.contains("no bytes")
                || msg.contains("broken pipe")
                || msg.contains("recv failure");
    }


    /**
     * 上传文件到服务器
     *
     * @param url
     * @param
     * @return
     * @author SXS
     * @date 2017年5月7日 下午9:19:23
     */
    public static<R> R doPostFile(String url, MultipartBodyPublisher multipart, HttpResponse.BodyHandler<R> handler) throws IOException, InterruptedException {

        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(url))
                .timeout(Duration.ofMinutes(5))
                .header("User-Agent", config.getUserAgent())
                .header("client-version", "2.0.0")
                .header("extspam", "Gp8ICJkIEpkICggwMDAwMDAwMRAGGoAI1GiJSIpeO1RZTq9QBKsRbPJdi84ropi16EYI10WB6g74sGmRwSNXjPQnYUKYotKkvLGpshucCaeWZMOylnc6o2AgDX9grhQQx7fm2DJRTyuNhUlwmEoWhjoG3F0ySAWUsEbH3bJMsEBwoB//0qmFJob74ffdaslqL+IrSy7LJ76/G5TkvNC+J0VQkpH1u3iJJs0uUYyLDzdBIQ6Ogd8LDQ3VKnJLm4g/uDLe+G7zzzkOPzCjXL+70naaQ9medzqmh+/SmaQ6uFWLDQLcRln++wBwoEibNpG4uOJvqXy+ql50DjlNchSuqLmeadFoo9/mDT0q3G7o/80P15ostktjb7h9bfNc+nZVSnUEJXbCjTeqS5UYuxn+HTS5nZsPVxJA2O5GdKCYK4x8lTTKShRstqPfbQpplfllx2fwXcSljuYi3YipPyS3GCAqf5A7aYYwJ7AvGqUiR2SsVQ9Nbp8MGHET1GxhifC692APj6SJxZD3i1drSYZPMMsS9rKAJTGz2FEupohtpf2tgXm6c16nDk/cw+C7K7me5j5PLHv55DFCS84b06AytZPdkFZLj7FHOkcFGJXitHkX5cgww7vuf6F3p0yM/W73SoXTx6GX4G6Hg2rYx3O/9VU2Uq8lvURB4qIbD9XQpzmyiFMaytMnqxcZJcoXCtfkTJ6pI7a92JpRUvdSitg967VUDUAQnCXCM/m0snRkR9LtoXAO1FUGpwlp1EfIdCZFPKNnXMeqev0j9W9ZrkEs9ZWcUEexSj5z+dKYQBhIICviYUQHVqBTZSNy22PlUIeDeIs11j7q4t8rD8LPvzAKWVqXE+5lS1JPZkjg4y5hfX1Dod3t96clFfwsvDP6xBSe1NBcoKbkyGxYK0UvPGtKQEE0Se2zAymYDv41klYE9s+rxp8e94/H8XhrL9oGm8KWb2RmYnAE7ry9gd6e8ZuBRIsISlJAE/e8y8xFmP031S6Lnaet6YXPsFpuFsdQs535IjcFd75hh6DNMBYhSfjv456cvhsb99+fRw/KVZLC3yzNSCbLSyo9d9BI45Plma6V8akURQA/qsaAzU0VyTIqZJkPDTzhuCl92vD2AD/QOhx6iwRSVPAxcRFZcWjgc2wCKh+uCYkTVbNQpB9B90YlNmI3fWTuUOUjwOzQRxJZj11NsimjOJ50qQwTTFj6qQvQ1a/I+MkTx5UO+yNHl718JWcR3AXGmv/aa9rD1eNP8ioTGlOZwPgmr2sor2iBpKTOrB83QgZXP+xRYkb4zVC+LoAXEoIa1+zArywlgREer7DLePukkU6wHTkuSaF+ge5Of1bXuU4i938WJHj0t3D8uQxkJvoFi/EYN/7u2P1zGRLV4dHVUsZMGCCtnO6BBigFMAA=")
                .header("referer", "https://wx.qq.com/?&lang=zh_CN&target=t")
                .header("Content-Type","multipart/form-data; boundary="+multipart.getBoundary())
                .POST(multipart.build())
                .build();
        try {
            HttpResponse<R> response = clientWithRedirect.send(request, handler);
            return response.body();
        } catch (HttpTimeoutException e) {
            log.error("请求超时: {}", url, e);
            throw e;
        }

    }






    /**
     * 执行 GET 请求
     */
    public static<R> R doGet(String url, Map<String, String> params, Map<String, String> headers, HttpResponse.BodyHandler<R> bodyHandler) throws IOException, InterruptedException {
        return doGet(url, params, headers, true,bodyHandler);
    }

    public static <R> R doGet(String url, Map<String, String> params, HttpResponse.BodyHandler<R> bodyHandler) throws IOException, InterruptedException {
        return doGet(url, params, null, true, bodyHandler);
    }

    public static <R> R doGet(String url, Map<String, String> params, Map<String, String> headers, boolean allowRedirect, HttpResponse.BodyHandler<R> bodyHandler) throws IOException, InterruptedException {
        return doGet(url, params, headers, allowRedirect, bodyHandler, null);
    }

    public static <R> R doGet(String url, Map<String, String> params, boolean allowRedirect, HttpResponse.BodyHandler<R> bodyHandler) throws IOException, InterruptedException {
        return doGet(url, params, null, allowRedirect, bodyHandler, null);
    }

    public static <R> R doGet(String url, Map<String, String> params, boolean allowRedirect, HttpResponse.BodyHandler<R> bodyHandler, Long timeOut) throws IOException, InterruptedException {
        return doGet(url, params, null, allowRedirect, bodyHandler, timeOut);
    }

    /**
     * 执行 GET 请求（支持重定向控制）
     */
    public static <R> R doGet(String url, Map<String, String> params, Map<String, String> headers, boolean allowRedirect, HttpResponse.BodyHandler<R> bodyHandler, Long timeOut) throws IOException, InterruptedException {

        StringBuilder sb = new StringBuilder();
        if (params != null && !params.isEmpty()) {
            for (Map.Entry<String, String> entry : params.entrySet()) {
                if (!sb.isEmpty()) {
                    sb.append('&');
                }
                sb.append(URLEncoder.encode(entry.getKey(), StandardCharsets.UTF_8));
                sb.append('=');
                sb.append(URLEncoder.encode(entry.getValue(), StandardCharsets.UTF_8));
            }
        }

        String paramStr = sb.toString();

        if (!paramStr.isEmpty()) {
            url += url.contains("?") ? "&" + paramStr : "?" + paramStr;
        }

            HttpRequest.Builder builder = HttpRequest.newBuilder()
                    .uri(URI.create(url))
                    .GET();
        if (timeOut != null) {
            builder.timeout(Duration.ofMillis(timeOut));
        }

            if (headers != null) {
                headers.forEach(builder::header);
            }

            HttpRequest request = builder.build();
            HttpClient client = allowRedirect ? clientWithRedirect : clientNoRedirect;
        try {
            HttpResponse<R> response = client.send(request, bodyHandler);
            return response.body();
        } catch (HttpTimeoutException e) {
            log.error("请求超时: {}", url, e);
            throw e;
        }

    }

    /**
     * 执行 POST 请求（JSON 提交）
     */
    public static<R> R doPost(String url, String jsonBody, Map<String, String> headers, HttpResponse.BodyHandler<R> bodyHandler) {
        return doPost(url, jsonBody, headers, true,bodyHandler);
    }

    /**
     * 执行 POST 请求（支持重定向控制）
     */
    public static<R> R doPost(String url, String jsonBody, Map<String, String> headers, boolean allowRedirect,HttpResponse.BodyHandler<R> bodyHandler) {
        try {
            HttpRequest.Builder builder = HttpRequest.newBuilder()
                    .uri(URI.create(url))
                    .header("Content-Type", "application/json;charset=UTF-8")
                    .POST(HttpRequest.BodyPublishers.ofString(jsonBody));

            if (headers != null) {
                headers.forEach(builder::header);
            }

            HttpClient client = allowRedirect ? clientWithRedirect : clientNoRedirect;
            HttpResponse<R> send = client.send(builder.build(), bodyHandler);
            return send.body();
        } catch (IOException | InterruptedException e) {
            log.error("POST 请求失败: {}", e.getMessage());
            return null;
        }
    }


    /**
     * 获取 Cookie 值
     */
    public static String getCookie(String name) {
        return cookieManager.getCookieStore().getCookies().stream()
                .filter(c -> c.getName().equalsIgnoreCase(name))
                .map(HttpCookie::getValue)
                .findFirst().orElse(null);
    }

    /**
     * 导出当前全部 Cookie（含 domain/path），用于登录会话持久化
     */
    public static List<Map<String, String>> getCookieList() {
        List<Map<String, String>> cookies = new ArrayList<>();
        for (HttpCookie cookie : cookieManager.getCookieStore().getCookies()) {
            Map<String, String> item = new LinkedHashMap<>(4);
            item.put("name", cookie.getName());
            item.put("value", cookie.getValue());
            item.put("domain", cookie.getDomain());
            item.put("path", cookie.getPath());
            cookies.add(item);
        }
        return cookies;
    }

    /**
     * 恢复持久化的 Cookie，重启后免扫码继续访问微信接口
     *
     * @param cookies {@link #getCookieList()} 导出的列表
     */
    public static void restoreCookies(List<Map<String, String>> cookies) {
        if (cookies == null || cookies.isEmpty()) {
            return;
        }
        for (Map<String, String> item : cookies) {
            String name = item.get("name");
            String value = item.get("value");
            if (name == null || value == null) {
                continue;
            }
            try {
                HttpCookie cookie = new HttpCookie(name, value);
                // JDK21 的 HttpCookie 默认版本为1，会输出带属性的非法Cookie头，这里强制按 netscape 格式发送
                cookie.setVersion(0);
                String domain = item.get("domain");
                cookie.setDomain(domain == null || domain.isBlank() ? ".qq.com" : domain);
                String path = item.get("path");
                cookie.setPath(path == null || path.isBlank() ? "/" : path);
                cookieManager.getCookieStore().add(null, cookie);
            } catch (Exception e) {
                log.warn("恢复Cookie失败：{}", name, e);
            }
        }
    }

    /**
     * 清空全部 Cookie，自动登录失败时避免污染后续扫码登录
     */
    public static void clearCookies() {
        cookieManager.getCookieStore().removeAll();
    }

}
