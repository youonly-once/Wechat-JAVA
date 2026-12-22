package cn.shu.wechat.swing.label;

import cn.shu.wechat.swing.components.Colors;
import cn.shu.wechat.swing.components.FontFallback;
import cn.shu.wechat.utils.FontUtil;
import org.apache.commons.lang3.StringUtils;

import javax.swing.*;
import java.awt.*;
import java.util.Objects;

/**
 * 带未读角标的标签。
 * 角标使用矢量圆角背景现场绘制，替代原来的红点图片，并按图标位置自适应宽高与文字居中。
 *
 * @author 舒新胜
 * @Description
 * @Author SXS
 * @Date 2021/11/12 11:20
 */
public class CornerMarkJLabel extends JLabel {

    /**
     * 角标高度
     */
    private static final int BADGE_HEIGHT = 16;

    /**
     * 角标最小宽度，单个数字时呈圆形
     */
    private static final int BADGE_MIN_WIDTH = 16;

    /**
     * 数字与角标左右边缘的间距
     */
    private static final int BADGE_PADDING = 4;

    /**
     * 角标字体，字号经 FontUtil 按设备像素取整，避免缩放下笔画落在半像素上发虚
     */
    private static final Font BADGE_FONT = FontUtil.getDefaultFont(11, Font.BOLD);

    private String cornerText;

    public void setCornerText(String cornerText) {
        if (Objects.equals(this.cornerText, cornerText)) {
            return;
        }
        this.cornerText = cornerText;
        repaint();
    }

    public String getCornerText() {
        return cornerText;
    }

    @Override
    public void paint(Graphics g) {
        super.paint(g);
        if (StringUtils.isEmpty(cornerText)) {
            return;
        }
        Icon icon = getIcon();
        if (icon == null) {
            return;
        }
        // 只做显示截断，不修改内部状态，避免重绘时状态被永久改写
        String text = cornerText.length() > 2 ? "99" : cornerText;

        // 以当前实际显示的图标尺寸定位，图标被缩放后角标仍贴在右上角
        int iconWidth = icon.getIconWidth();
        int iconHeight = icon.getIconHeight();
        int iconX = (getWidth() - iconWidth) / 2;
        int iconY = (getHeight() - iconHeight) / 2;

        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        // 自绘文字必须带上系统文本渲染提示，否则文字会发虚、边缘有毛刺
        FontFallback.applyTextHints(g2);
        g2.setFont(BADGE_FONT);
        FontMetrics fm = g2.getFontMetrics();

        int badgeWidth = Math.max(BADGE_MIN_WIDTH, fm.stringWidth(text) + BADGE_PADDING * 2);
        // 角标一半压在图标右上角，与微信一致；并限制在组件范围内，避免被裁切
        int badgeX = Math.min(iconX + iconWidth - badgeWidth / 2, getWidth() - badgeWidth);
        int badgeY = Math.max(iconY - BADGE_HEIGHT / 2, 0);

        g2.setColor(Colors.BADGE_BACKGROUND);
        g2.fillRoundRect(badgeX, badgeY, badgeWidth, BADGE_HEIGHT, BADGE_HEIGHT, BADGE_HEIGHT);

        // 文本坐标按整数像素计算，笔画才能对齐像素网格
        int textX = badgeX + (badgeWidth - fm.stringWidth(text)) / 2;
        int textY = badgeY + (BADGE_HEIGHT + fm.getAscent() - fm.getDescent()) / 2;
        g2.setColor(Color.WHITE);
        g2.drawString(text, textX, textY);
        g2.dispose();
    }
}