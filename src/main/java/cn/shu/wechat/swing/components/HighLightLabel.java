package cn.shu.wechat.swing.components;

import cn.shu.wechat.utils.HtmlTextUtil;

import javax.swing.*;
import java.awt.*;
import java.util.ArrayList;
import java.util.List;

/**
 * Created by 舒新胜 on 22/06/2017.
 */
public class HighLightLabel extends JLabel {
    private String keyWord;
    private Color highLightColor;

    @Override
    public void setText(String text) {
        super.setText(HtmlTextUtil.toDisplayText(text));
    }

    public HighLightLabel() {
        this(null, Color.ORANGE);
    }

    public HighLightLabel(String keyWord, Color highLightColor) {

        this.keyWord = keyWord;
        this.highLightColor = highLightColor;
    }

    public void setKeyWord(String keyWord) {
        this.keyWord = keyWord;
    }

    public void setHighLightColor(Color highLightColor) {
        this.highLightColor = highLightColor;
    }

    @Override
    public void paint(Graphics g) {
        Graphics2D g2d = (Graphics2D) g.create();
        g2d.setFont(getFont()); // 保证字体样式一致
        g2d.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        // 再叠加系统桌面的文本渲染提示（ClearType/分数度量），避免字形发虚有毛刺
        FontFallback.applyTextHints(g2d);

        FontMetrics fm = g2d.getFontMetrics();
        Insets insets = getInsets();

        String text = getText();
        if (text == null || text.isEmpty()) {
            g2d.dispose();
            return;
        }

        // 垂直居中计算
        int y = insets.top + (getHeight() - insets.top - insets.bottom - fm.getHeight()) / 2 + fm.getAscent();
        int x = insets.left;

        if (keyWord == null || keyWord.isEmpty()) {
            FontFallback.paintString(g2d, text, x, y, getFont(), getForeground());
        } else {
            List<Integer> posArr = keyWordPositions(text, keyWord);
            int strIndex = 0;
            int posIndex = 0;
            int keyLen = keyWord.length();

            while (strIndex < text.length()) {
                if (posIndex >= posArr.size()) {
                    String s = text.substring(strIndex);
                    FontFallback.paintString(g2d, s, x, y, getFont(), getForeground());
                    break;
                }

                int pos = posArr.get(posIndex);
                String s = text.substring(strIndex, pos);
                FontFallback.paintString(g2d, s, x, y, getFont(), getForeground());
                x += textWidth(g2d, s);
                strIndex += s.length();

                FontFallback.paintString(g2d, keyWord, x, y, getFont(), highLightColor);
                x += textWidth(g2d, keyWord);
                strIndex += keyLen;
                posIndex++;
            }
        }

        g2d.dispose();
    }

    /**
     * 计算文本实际绘制宽度：缺字形的 emoji 用回退字体度量，避免后续片段位置错位
     */
    private int textWidth(Graphics2D g2d, String s) {
        Font base = getFont();
        if (!FontFallback.needsFallback(base, s)) {
            return g2d.getFontMetrics(base).stringWidth(s);
        }
        return FontFallback.textWidth(base, s, g2d.getFontMetrics(base),
                g2d.getFontMetrics(FontFallback.fallbackFont(base)));
    }

    private List<Integer> keyWordPositions(String str, String key) {
        int keyLen = key.length();

        // 关键字是否是叠词，第一种情况匹配aa、setAvatar，第二种情况匹配如asdasd
        boolean IsReduplication = key.matches("(.)\\1+")
                || (key.length() % 2 == 0 && key.substring(0, key.length() / 2).equals(key.substring(key.length() / 2)));

        int pos = str.indexOf(key); //第一个出现的索引位置
        List<Integer> posArr = new ArrayList<>();
        while (pos != -1) {
            posArr.add(pos);
            if (IsReduplication) {
                pos = str.indexOf(key, pos + keyLen); // 如果遇到关键字是叠词的情况，则间距为一个关键字
            } else {
                pos = str.indexOf(key, pos + 1);// 从这个索引往后开始第一个出现的位置
            }
        }

        return posArr;
    }
}