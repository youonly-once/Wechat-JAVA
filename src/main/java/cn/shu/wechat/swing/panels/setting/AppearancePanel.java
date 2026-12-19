package cn.shu.wechat.swing.panels.setting;

import cn.shu.wechat.swing.components.Colors;
import cn.shu.wechat.swing.components.GBC;
import cn.shu.wechat.swing.theme.Theme;
import cn.shu.wechat.swing.theme.ThemeManager;
import cn.shu.wechat.utils.FontUtil;

import javax.swing.*;
import java.awt.*;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;

/**
 * 外观设置。
 * 提供浅色/深色两套主题，点击即应用并写入配置文件，不需要重启。
 *
 * @author 舒新胜
 */
public class AppearancePanel extends JPanel {

    private ThemeCard lightCard;

    private ThemeCard darkCard;

    public AppearancePanel() {
        initView();
        setListeners();
        refreshSelection();
    }

    private void initView() {
        setLayout(new GridBagLayout());
        setOpaque(false);

        JLabel title = new JLabel("外观");
        title.setFont(FontUtil.getDefaultFont(15));
        title.setForeground(Colors.TEXT_PRIMARY);

        JLabel hint = new JLabel("选择界面主题，切换后立即生效");
        hint.setFont(FontUtil.getDefaultFont(12));
        hint.setForeground(Colors.TEXT_SECONDARY);

        lightCard = new ThemeCard(Theme.LIGHT);
        darkCard = new ThemeCard(Theme.DARK);

        JPanel cards = new JPanel(new FlowLayout(FlowLayout.LEFT, 16, 0));
        cards.setOpaque(false);
        cards.add(lightCard);
        cards.add(darkCard);

        add(title, new GBC(0, 0).setAnchor(GBC.WEST).setInsets(18, 22, 2, 0).setFill(GBC.HORIZONTAL).setWeight(1, 0));
        add(hint, new GBC(0, 1).setAnchor(GBC.WEST).setInsets(0, 22, 14, 0).setFill(GBC.HORIZONTAL).setWeight(1, 0));
        add(cards, new GBC(0, 2).setAnchor(GBC.NORTHWEST).setInsets(0, 20, 0, 0).setFill(GBC.HORIZONTAL).setWeight(1, 1));
    }

    private void setListeners() {
        lightCard.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                apply(Theme.LIGHT);
            }
        });
        darkCard.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                apply(Theme.DARK);
            }
        });
    }

    private void apply(Theme theme) {
        ThemeManager.setTheme(theme);
        refreshSelection();
    }

    private void refreshSelection() {
        lightCard.setSelected(ThemeManager.getTheme() == Theme.LIGHT);
        darkCard.setSelected(ThemeManager.getTheme() == Theme.DARK);
    }

    /**
     * 主题预览卡片：上半部分是缩略界面，下半部分是名称
     */
    private static class ThemeCard extends JPanel {

        private static final int CARD_WIDTH = 132;

        private static final int CARD_HEIGHT = 128;

        private static final int PREVIEW_HEIGHT = 84;

        private final Theme theme;

        private boolean selected;

        ThemeCard(Theme theme) {
            this.theme = theme;
            setOpaque(false);
            setPreferredSize(new Dimension(CARD_WIDTH, CARD_HEIGHT));
            setCursor(new Cursor(Cursor.HAND_CURSOR));
            setToolTipText(theme.getDisplayName() + "主题");
        }

        void setSelected(boolean selected) {
            if (this.selected != selected) {
                this.selected = selected;
                repaint();
            }
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

            boolean dark = theme == Theme.DARK;
            Color previewBackground = dark ? new Color(30, 30, 30) : new Color(255, 255, 255);
            Color sideBar = dark ? new Color(38, 38, 38) : new Color(236, 236, 236);
            Color listPanel = dark ? new Color(35, 35, 35) : new Color(247, 247, 247);
            Color line = dark ? new Color(58, 58, 58) : new Color(229, 229, 229);
            Color textBlock = dark ? new Color(90, 90, 90) : new Color(222, 222, 222);
            Color accent = new Color(7, 193, 96);

            int width = getWidth();
            int height = getHeight();

            // 卡片底色 + 选中描边
            g2.setColor(selected ? Colors.CARD_BACKGROUND : previewBackground);
            g2.fillRoundRect(0, 0, width - 1, height - 1, 10, 10);

            // 预览区域
            int previewX = 8;
            int previewY = 8;
            int previewWidth = width - 16;
            g2.setColor(previewBackground);
            g2.fillRoundRect(previewX, previewY, previewWidth, PREVIEW_HEIGHT, 6, 6);
            g2.setColor(line);
            g2.drawRoundRect(previewX, previewY, previewWidth, PREVIEW_HEIGHT, 6, 6);

            // 左侧导航条
            g2.setColor(sideBar);
            g2.fillRoundRect(previewX + 1, previewY + 1, 18, PREVIEW_HEIGHT - 2, 6, 6);
            g2.setColor(accent);
            g2.fillRoundRect(previewX + 5, previewY + 16, 10, 10, 3, 3);

            // 会话列表
            g2.setColor(listPanel);
            g2.fillRect(previewX + 20, previewY + 1, 34, PREVIEW_HEIGHT - 2);
            g2.setColor(textBlock);
            for (int i = 0; i < 3; i++) {
                int rowY = previewY + 12 + i * 20;
                g2.fillRoundRect(previewX + 25, rowY, 10, 10, 3, 3);
                g2.fillRoundRect(previewX + 38, rowY + 2, 12, 5, 2, 2);
            }

            // 内容区气泡
            g2.setColor(textBlock);
            g2.fillRoundRect(previewX + 60, previewY + 16, 34, 18, 8, 8);
            g2.setColor(accent);
            g2.fillRoundRect(previewX + 82, previewY + 44, 30, 18, 8, 8);

            // 名称
            g2.setFont(FontUtil.getDefaultFont(12));
            g2.setColor(selected ? Colors.MAIN_COLOR : Colors.TEXT_SECONDARY);
            String name = theme.getDisplayName();
            FontMetrics metrics = g2.getFontMetrics();
            int textX = (width - metrics.stringWidth(name)) / 2;
            g2.drawString(name, textX, height - 12);

            if (selected) {
                g2.setColor(Colors.MAIN_COLOR);
                g2.setStroke(new BasicStroke(2f));
                g2.drawRoundRect(1, 1, width - 3, height - 3, 10, 10);
            }
            g2.dispose();
        }
    }
}