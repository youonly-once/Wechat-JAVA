package cn.shu.wechat.swing.components;

import javax.swing.*;
import java.awt.*;

/**
 * 开关组件，用于任务启用/停用等二态切换。
 * 选中为绿色胶囊样式，未选中为灰色，风格与微信一致。
 *
 * @author 舒新胜
 */
public class RCSwitch extends JCheckBox {

    private static final int SWITCH_WIDTH = 38;
    private static final int SWITCH_HEIGHT = 20;

    private static final Color TRACK_ON = Colors.MAIN_COLOR;
    private static final Color TRACK_OFF = new Color(206, 206, 206);
    private static final Color TRACK_DISABLED = new Color(226, 226, 226);

    public RCSwitch() {
        setOpaque(false);
        setContentAreaFilled(false);
        setBorderPainted(false);
        setFocusPainted(false);
        setCursor(new Cursor(Cursor.HAND_CURSOR));
        setPreferredSize(new Dimension(SWITCH_WIDTH, SWITCH_HEIGHT));
        setMinimumSize(new Dimension(SWITCH_WIDTH, SWITCH_HEIGHT));
        setMaximumSize(new Dimension(SWITCH_WIDTH, SWITCH_HEIGHT));
    }

    @Override
    protected void paintComponent(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

        int width = getWidth();
        int height = getHeight();
        Color track = isEnabled() ? (isSelected() ? TRACK_ON : TRACK_OFF) : TRACK_DISABLED;

        g2.setColor(track);
        g2.fillRoundRect(0, 0, width, height, height, height);

        int knobSize = height - 4;
        int knobX = isSelected() ? width - knobSize - 2 : 2;
        g2.setColor(Color.WHITE);
        g2.fillOval(knobX, 2, knobSize, knobSize);

        g2.dispose();
    }
}
