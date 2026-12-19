package cn.shu.wechat.swing.theme;

import java.awt.*;

/**
 * 主题感知颜色。
 * 本身不保存具体 RGB，而是在每次被绘制/读取时向 {@link ThemeManager} 查询当前主题对应槽位的颜色，
 * 这样已经在界面中使用的颜色对象无需替换即可跟随主题切换。
 *
 * @author 舒新胜
 */
public class ThemeColor extends Color {

    private static final long serialVersionUID = 1L;

    private final ThemeToken token;

    private ThemeColor(ThemeToken token) {
        // 传入占位值，真实取值在每次读取时动态解析
        super(0, 0, 0);
        this.token = token;
    }

    /**
     * 创建指定槽位的动态颜色
     */
    public static ThemeColor of(ThemeToken token) {
        return new ThemeColor(token);
    }

    public ThemeToken getToken() {
        return token;
    }

    private Color current() {
        return ThemeManager.color(token);
    }

    @Override
    public int getRGB() {
        return current().getRGB();
    }

    @Override
    public int getRed() {
        return current().getRed();
    }

    @Override
    public int getGreen() {
        return current().getGreen();
    }

    @Override
    public int getBlue() {
        return current().getBlue();
    }

    @Override
    public int getAlpha() {
        return current().getAlpha();
    }

    @Override
    public int hashCode() {
        return current().hashCode();
    }

    @Override
    public boolean equals(Object obj) {
        if (obj instanceof ThemeColor other) {
            return token == other.token;
        }
        return current().equals(obj);
    }

    @Override
    public String toString() {
        return current().toString();
    }
}