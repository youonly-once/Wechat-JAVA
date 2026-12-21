package cn.shu.wechat.swing.components;

import javax.swing.*;
import javax.swing.plaf.ComponentUI;
import javax.swing.plaf.basic.BasicLabelUI;
import java.awt.*;

/**
 * 支持字形回退的标签 UI。
 * 微软雅黑等物理字体缺少 emoji 与部分符号的字形，整串绘制时会显示成方框（口）；
 * 分段回退的具体实现在 {@link FontFallback}，这里只负责取颜色并转调。
 *
 * @author 舒新胜
 */
public class FallbackLabelUI extends BasicLabelUI {

    /**
     * UIManager 通过该静态工厂实例化 UI，必须返回本类；
     * 否则会继承到 BasicLabelUI 的工厂方法，拿到的是 BasicLabelUI，回退不生效。
     */
    public static ComponentUI createUI(JComponent c) {
        return new FallbackLabelUI();
    }

    @Override
    protected void paintEnabledText(JLabel label, Graphics g, String text, int textX, int textY) {
        // 不含缺字形字符时交回父类：父类走 SwingUtilities2 的绘制路径，
        // 会带上桌面的 ClearType 抗锯齿与分数度量设置，字形才清晰
        if (!FontFallback.needsFallback(label.getFont(), text)) {
            super.paintEnabledText(label, g, text, textX, textY);
            return;
        }
        FontFallback.paintString(g, text, textX, textY, label.getFont(), label.getForeground());
    }

    @Override
    protected void paintDisabledText(JLabel label, Graphics g, String text, int textX, int textY) {
        if (!FontFallback.needsFallback(label.getFont(), text)) {
            super.paintDisabledText(label, g, text, textX, textY);
            return;
        }
        Color disabledColor = UIManager.getColor("Label.disabledForeground");
        FontFallback.paintString(g, text, textX, textY, label.getFont(),
                disabledColor != null ? disabledColor : label.getForeground());
    }
}