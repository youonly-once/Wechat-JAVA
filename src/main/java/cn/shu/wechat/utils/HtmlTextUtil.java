package cn.shu.wechat.utils;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * HTML 文本净化工具。
 * 微信接口/数据库里的消息内容、昵称等偶尔会残留 HTML 片段（如表情 span），
 * 直接显示会把标签原样画到界面上，这里统一转成可显示的纯文本。
 * 只在“展示外部数据”的地方使用，不要用于用户输入/发送路径。
 *
 * @author 舒新胜
 */
public final class HtmlTextUtil {

    /**
     * 微信表情 span，class 形如 "emoji emoji1f600"。
     * 属性顺序、引号、span 内的其它属性都可能有差异，因此不依赖固定写法：
     * span 起始标签内任意位置出现 class 属性，值里含 "emoji emoji<十六进制>" 即算表情。
     * 捕获组 1 是十六进制码点串，可能是多个码点直接拼接（如 1f1e81f1f3 为两个码点）
     */
    private static final Pattern EMOJI_SPAN = Pattern.compile(
            "<span[^>]*\\bclass\\s*=\\s*[\"'][^\"']*\\bemoji\\s+emoji([0-9a-fA-F]+)[^\"']*[\"'][^>]*>\\s*</span>",
            Pattern.CASE_INSENSITIVE);

    /**
     * 换行类标签：<br> <br/> </p> <p ...>
     */
    private static final Pattern LINE_BREAK_TAG = Pattern.compile("</?(?:br|p)\\b[^>]*>", Pattern.CASE_INSENSITIVE);

    /**
     * 其余标签
     */
    private static final Pattern ANY_TAG = Pattern.compile("<[^>]*>");

    /**
     * 常见实体
     */
    private static final Pattern ENTITY = Pattern.compile("&(amp|lt|gt|quot|#39|nbsp);", Pattern.CASE_INSENSITIVE);

    /**
     * emoji 区段下界，用于判断 5 位十六进制是否为一个完整 emoji 码点
     */
    private static final int EMOJI_MIN = 0x1F000;
    /**
     * emoji 区段上界
     */
    private static final int EMOJI_MAX = 0x1FAFF;

    private HtmlTextUtil() {
    }

    /**
     * 把可能含 HTML 的外部文本转成界面可显示的纯文本。
     * 对已经是纯文本的输入原样返回（幂等），null/空串原样返回。
     *
     * @param raw 原始文本
     * @return 可显示文本
     */
    public static String toDisplayText(String raw) {
        if (raw == null || raw.isEmpty()) {
            return raw;
        }
        // 高频路径：既没有标签也没有实体，直接返回，避免消息列表上的正则开销
        if (raw.indexOf('<') < 0 && raw.indexOf('&') < 0) {
            return raw;
        }
        // 顺序不能变：先解析表情、再去标签、最后解实体，否则 &lt; 会先变成 < 被当成标签吃掉
        String text = replaceEmojiSpan(raw);
        text = LINE_BREAK_TAG.matcher(text).replaceAll("\n");
        text = ANY_TAG.matcher(text).replaceAll("");
        return unescapeEntity(text);
    }

    /**
     * 把表情 span 替换为对应字符
     */
    private static String replaceEmojiSpan(String raw) {
        Matcher matcher = EMOJI_SPAN.matcher(raw);
        if (!matcher.find()) {
            return raw;
        }
        StringBuilder sb = new StringBuilder(raw.length());
        int last = 0;
        do {
            sb.append(raw, last, matcher.start());
            sb.append(hexToChars(matcher.group(1)));
            last = matcher.end();
        } while (matcher.find());
        sb.append(raw, last, raw.length());
        return sb.toString();
    }

    /**
     * 十六进制码点串转字符。类名里的码点是直接拼接的，需要自行切分：
     * 优先取 5 位（emoji 区段 U+1F000-U+1FAFF 都是 5 位十六进制），
     * 剩余不足 5 位、或 5 位结果不在 emoji 区段时取 4 位，直到解析完整个串。
     *
     * @param hex 十六进制码点串，如 1f1e81f1f3
     * @return 拼接后的字符，无法解析时返回空串
     */
    private static String hexToChars(String hex) {
        StringBuilder sb = new StringBuilder(hex.length() / 2);
        int index = 0;
        while (index < hex.length()) {
            int remain = hex.length() - index;
            int len = 0;
            if (remain >= 5) {
                int cp = Integer.parseInt(hex.substring(index, index + 5), 16);
                if (cp >= EMOJI_MIN && cp <= EMOJI_MAX) {
                    len = 5;
                }
            }
            if (len == 0) {
                if (remain < 4) {
                    // 剩余位数不足一个码点，丢弃
                    break;
                }
                len = 4;
            }
            sb.append(new String(Character.toChars(Integer.parseInt(hex.substring(index, index + len), 16))));
            index += len;
        }
        return sb.toString();
    }

    /**
     * 解码常见 HTML 实体，&nbsp; 转普通空格
     */
    private static String unescapeEntity(String text) {
        Matcher matcher = ENTITY.matcher(text);
        if (!matcher.find()) {
            return text;
        }
        StringBuilder sb = new StringBuilder(text.length());
        int last = 0;
        do {
            sb.append(text, last, matcher.start());
            switch (matcher.group(1).toLowerCase()) {
                case "amp" -> sb.append('&');
                case "lt" -> sb.append('<');
                case "gt" -> sb.append('>');
                case "quot" -> sb.append('"');
                case "nbsp" -> sb.append(' ');
                default -> sb.append('\'');
            }
            last = matcher.end();
        } while (matcher.find());
        sb.append(text, last, text.length());
        return sb.toString();
    }
}