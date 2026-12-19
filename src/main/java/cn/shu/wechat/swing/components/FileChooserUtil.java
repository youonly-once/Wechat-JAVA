package cn.shu.wechat.swing.components;

import cn.shu.wechat.swing.theme.ThemeManager;

import javax.swing.*;
import javax.swing.plaf.basic.BasicButtonUI;
import javax.swing.plaf.basic.BasicComboBoxUI;
import javax.swing.plaf.basic.BasicToggleButtonUI;
import javax.swing.plaf.basic.BasicToolBarUI;
import java.awt.*;

/**
 * 主题感知的文件选择器。
 * 系统外观会给文件列表、目录下拉框等控件写死浅色背景，深色主题下文件名几乎看不见，
 * 这里在创建以及弹出对话框时统一按主题色刷新一遍配色。
 *
 * @author 舒新胜
 */
public final class FileChooserUtil {

    private FileChooserUtil() {
    }

    /**
     * 创建带主题配色的文件选择器
     */
    public static JFileChooser create() {
        return new ThemedFileChooser();
    }

    /**
     * 创建带主题配色、并定位到指定目录的文件选择器
     */
    public static JFileChooser create(String currentDirectoryPath) {
        return new ThemedFileChooser(currentDirectoryPath);
    }

    /**
     * 递归套用主题色
     */
    static void applyTheme(Component component) {
        if (component instanceof JList<?> list) {
            list.setBackground(Colors.CARD_BACKGROUND);
            list.setForeground(Colors.TEXT_PRIMARY);
            list.setSelectionBackground(Colors.SIDE_BAR_ITEM_ACTIVE);
            list.setSelectionForeground(Colors.TEXT_PRIMARY);
        } else if (component instanceof JTextField field) {
            field.setBackground(Colors.CARD_BACKGROUND);
            field.setForeground(Colors.TEXT_PRIMARY);
            field.setCaretColor(Colors.TEXT_PRIMARY);
        } else if (component instanceof JComboBox<?> comboBox) {
            comboBox.setBackground(Colors.CARD_BACKGROUND);
            comboBox.setForeground(Colors.TEXT_PRIMARY);
            // 系统外观的下拉框（继承自基础外观）会自行绘制浅色底，必须换成基础外观
            if (ThemeManager.isDark() && !isBasicUI(comboBox.getUI())) {
                comboBox.setUI(new BasicComboBoxUI());
            }
        } else if (component instanceof JToggleButton toggleButton) {
            // 左侧「最近/桌面/文档」快捷入口是工具栏里的切换按钮，系统外观会把它们画成白底
            toggleButton.setBackground(Colors.CARD_BACKGROUND);
            toggleButton.setForeground(Colors.TEXT_PRIMARY);
            if (ThemeManager.isDark()) {
                toggleButton.setOpaque(false);
                if (!isBasicUI(toggleButton.getUI())) {
                    toggleButton.setUI(new BasicToggleButtonUI());
                }
            }
        } else if (component instanceof JToolBar toolBar) {
            toolBar.setBackground(Colors.CARD_BACKGROUND);
            if (ThemeManager.isDark()) {
                toolBar.setOpaque(false);
                if (!isBasicUI(toolBar.getUI())) {
                    toolBar.setUI(new BasicToolBarUI());
                }
            }
        } else if (component instanceof JButton button) {
            button.setBackground(Colors.LIGHT_GRAY);
            button.setForeground(Colors.TEXT_PRIMARY);
            if (ThemeManager.isDark() && !isBasicUI(button.getUI())) {
                button.setUI(new BasicButtonUI());
            }
        } else if (component instanceof JLabel label) {
            label.setForeground(Colors.TEXT_PRIMARY);
            // 左侧快捷入口是不透明标签，背景一并替换，否则浅底配浅字看不清
            label.setBackground(Colors.CARD_BACKGROUND);
        } else if (component instanceof JComponent jComponent) {
            jComponent.setBackground(Colors.CARD_BACKGROUND);
        }

        if (component instanceof Container container) {
            for (Component child : container.getComponents()) {
                applyTheme(child);
            }
        }
    }

    /**
     * 系统外观的 UI 类继承自基础外观，这里按实现类判断是否已经换过
     */
    private static boolean isBasicUI(Object ui) {
        return ui != null && ui.getClass().getName().startsWith("javax.swing.plaf.basic.");
    }

    /**
     * 文件选择器内部控件由外观在弹出对话框时才创建完成，
     * 因此除了构造时套色，还要在弹窗创建后重新套一次。
     */
    private static class ThemedFileChooser extends JFileChooser {

        ThemedFileChooser() {
            super();
            setBackground(Colors.CARD_BACKGROUND);
            setForeground(Colors.TEXT_PRIMARY);
            applyTheme(this);
        }

        ThemedFileChooser(String currentDirectoryPath) {
            super(currentDirectoryPath);
            setBackground(Colors.CARD_BACKGROUND);
            setForeground(Colors.TEXT_PRIMARY);
            applyTheme(this);
        }

        @Override
        protected JDialog createDialog(Component parent) throws HeadlessException {
            JDialog dialog = super.createDialog(parent);
            applyTheme(dialog.getContentPane());
            applyTheme(this);
            // 部分目录快捷入口在首次显示后才创建，弹窗显示后再补一次配色
            SwingUtilities.invokeLater(() -> {
                applyTheme(this);
                applyTheme(dialog.getContentPane());
                dialog.repaint();
            });
            return dialog;
        }
    }
}