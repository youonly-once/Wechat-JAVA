package cn.shu.wechat.swing.components;

import javax.swing.*;
import javax.swing.border.LineBorder;
import javax.swing.plaf.basic.BasicPopupMenuUI;

/**
 * 主题感知的弹出菜单。
 * <p>
 * Windows 外观会用自身配色绘制弹出菜单背景，深色主题下菜单仍是浅色、文字几乎看不见，
 * 因此这里统一改用基础弹出菜单 UI，背景由主题色绘制，并跟随主题切换。
 *
 * @author 舒新胜
 */
public class RCPopupMenu extends JPopupMenu {

    public RCPopupMenu() {
        setBackground(Colors.CARD_BACKGROUND);
        setBorder(new LineBorder(Colors.SCROLL_BAR_TRACK_LIGHT));
        setOpaque(true);
    }

    /**
     * 固定使用基础 UI，避免被当前外观替换回自带配色的实现
     */
    @Override
    public void updateUI() {
        setUI(new BasicPopupMenuUI());
    }
}