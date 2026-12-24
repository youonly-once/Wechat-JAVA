package cn.shu.wechat.swing.components;

import javax.swing.Icon;
import java.awt.*;
import java.awt.geom.*;

/**
 * 线性风格矢量图标。
 * <p>
 * 所有图标都在 {@link #paintIcon} 里用 Java2D 现场绘制：造型按 20×20 画布设计，
 * 线宽统一 {@value #STROKE_WIDTH}，端点/拐角都是圆角，与侧边栏图标的线条风格保持一致。
 * 颜色在每次绘制时按当前主题现取（常态 {@link Colors#TEXT_SECONDARY}、激活 {@link Colors#MAIN_COLOR}），
 * 不固化 Color，因此切换主题后重绘即可生效；矢量绘制也天然适配任意 DPI，不会出现位图放大的毛边。
 *
 * @author 舒新胜
 */
public class LineIcons implements Icon {

    /**
     * 造型基准画布尺寸，所有坐标都按 20×20 设计
     */
    private static final int DEFAULT_SIZE = 20;
    /**
     * 不指定尺寸时图标实际占用的大小。
     * 造型仍按 20×20 画布编写，绘制时等比放大到该尺寸；线宽不随之放大
     */
    private static final int DEFAULT_ICON_SIZE = 30;
    /**
     * 线条宽度（按 20×20 画布）
     */
    private static final float STROKE_WIDTH = 1.6f;
    /**
     * 箭头两侧的边线长度
     */
    private static final double ARROW_LENGTH = 3.2;

    private final int width;
    private final int height;
    /**
     * 是否激活态（激活用主色，常态用次要文字色）
     */
    private final boolean active;
    private final Painter painter;

    /**
     * 图标绘制逻辑，坐标基于 20×20 画布
     */
    @FunctionalInterface
    public interface Painter {
        void paint(Graphics2D g2, Color color);
    }

    private LineIcons(int size, boolean active, Painter painter) {
        this.width = size;
        this.height = size;
        this.active = active;
        this.painter = painter;
    }

    @Override
    public void paintIcon(Component c, Graphics g, int x, int y) {
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_NORMALIZE);
        g2.translate(x, y);
        // 按目标尺寸等比缩放，绘制逻辑只关心 20×20 画布
        g2.scale(width / (double) DEFAULT_SIZE, height / (double) DEFAULT_SIZE);
        // 线宽按缩放比例反比换算，屏幕上恒为 1.6px，图标放大后线条不会变粗变糊
        g2.setStroke(new BasicStroke(STROKE_WIDTH * DEFAULT_SIZE / (float) width,
                BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        // 现取颜色，切主题后重绘即可刷新
        painter.paint(g2, active ? Colors.MAIN_COLOR : Colors.TEXT_SECONDARY);
        g2.dispose();
    }

    @Override
    public int getIconWidth() {
        return width;
    }

    @Override
    public int getIconHeight() {
        return height;
    }

    // ------------------------------------------------------------------
    // 工厂方法：输入框工具栏图标（提供尺寸重载）
    // ------------------------------------------------------------------

    /**
     * 发送文件：文件夹 + 文档行
     */
    public static Icon file() {
        return create(DEFAULT_ICON_SIZE, false, LineIcons::paintFile);
    }

    public static Icon fileActive() {
        return create(DEFAULT_ICON_SIZE, true, LineIcons::paintFile);
    }

    public static Icon file(int size) {
        return create(size, false, LineIcons::paintFile);
    }

    public static Icon fileActive(int size) {
        return create(size, true, LineIcons::paintFile);
    }

    /**
     * 表情：笑脸
     */
    public static Icon emotion() {
        return create(DEFAULT_ICON_SIZE, false, LineIcons::paintEmotion);
    }

    public static Icon emotionActive() {
        return create(DEFAULT_ICON_SIZE, true, LineIcons::paintEmotion);
    }

    public static Icon emotion(int size) {
        return create(size, false, LineIcons::paintEmotion);
    }

    public static Icon emotionActive(int size) {
        return create(size, true, LineIcons::paintEmotion);
    }

    /**
     * 截图：裁剪角标
     */
    public static Icon cut() {
        return create(DEFAULT_ICON_SIZE, false, LineIcons::paintCut);
    }

    public static Icon cutActive() {
        return create(DEFAULT_ICON_SIZE, true, LineIcons::paintCut);
    }

    public static Icon cut(int size) {
        return create(size, false, LineIcons::paintCut);
    }

    public static Icon cutActive(int size) {
        return create(size, true, LineIcons::paintCut);
    }

    /**
     * 防撤回：盾牌 + 对勾
     */
    public static Icon prevent() {
        return create(DEFAULT_ICON_SIZE, false, LineIcons::paintPrevent);
    }

    public static Icon preventActive() {
        return create(DEFAULT_ICON_SIZE, true, LineIcons::paintPrevent);
    }

    public static Icon prevent(int size) {
        return create(size, false, LineIcons::paintPrevent);
    }

    public static Icon preventActive(int size) {
        return create(size, true, LineIcons::paintPrevent);
    }

    /**
     * 自动回复：机器人头
     */
    public static Icon robot() {
        return create(DEFAULT_ICON_SIZE, false, LineIcons::paintRobot);
    }

    public static Icon robotActive() {
        return create(DEFAULT_ICON_SIZE, true, LineIcons::paintRobot);
    }

    public static Icon robot(int size) {
        return create(size, false, LineIcons::paintRobot);
    }

    public static Icon robotActive(int size) {
        return create(size, true, LineIcons::paintRobot);
    }

    /**
     * 图表：柱状图
     */
    public static Icon chart() {
        return create(DEFAULT_ICON_SIZE, false, LineIcons::paintChart);
    }

    public static Icon chartActive() {
        return create(DEFAULT_ICON_SIZE, true, LineIcons::paintChart);
    }

    public static Icon chart(int size) {
        return create(size, false, LineIcons::paintChart);
    }

    public static Icon chartActive(int size) {
        return create(size, true, LineIcons::paintChart);
    }

    // ------------------------------------------------------------------
    // 工厂方法：左侧竖边栏导航图标
    // ------------------------------------------------------------------

    /**
     * 聊天：对话气泡
     */
    public static Icon chat(int size) {
        return create(size, false, LineIcons::paintChat);
    }

    public static Icon chatActive(int size) {
        return create(size, true, LineIcons::paintChat);
    }

    /**
     * 联系人：人像
     */
    public static Icon contacts(int size) {
        return create(size, false, LineIcons::paintContacts);
    }

    public static Icon contactsActive(int size) {
        return create(size, true, LineIcons::paintContacts);
    }

    /**
     * 公众号：报纸
     */
    public static Icon publicAccounts(int size) {
        return create(size, false, LineIcons::paintPublicAccounts);
    }

    public static Icon publicAccountsActive(int size) {
        return create(size, true, LineIcons::paintPublicAccounts);
    }

    /**
     * 定时任务：时钟
     */
    public static Icon clock(int size) {
        return create(size, false, LineIcons::paintClock);
    }

    public static Icon clockActive(int size) {
        return create(size, true, LineIcons::paintClock);
    }

    /**
     * 菜单：三条横线
     */
    public static Icon menu(int size) {
        return create(size, false, LineIcons::paintMenu);
    }

    /**
     * 展开指示箭头：向下（收起状态）
     */
    public static Icon chevronDown(int size) {
        return create(size, false, LineIcons::paintChevronDown);
    }

    /**
     * 展开指示箭头：向上（展开状态）
     */
    public static Icon chevronUp(int size) {
        return create(size, false, LineIcons::paintChevronUp);
    }

    /**
     * 图片查看器翻页箭头：向左
     */
    public static Icon chevronLeft(int size) {
        return create(size, false, LineIcons::paintChevronLeft);
    }

    /**
     * 图片查看器翻页箭头：向右
     */
    public static Icon chevronRight(int size) {
        return create(size, false, LineIcons::paintChevronRight);
    }

    // ------------------------------------------------------------------
    // 工厂方法：设置窗口导航图标
    // ------------------------------------------------------------------

    /**
     * 关闭：两条交叉斜线
     */
    public static Icon close(int size) {
        return create(size, false, LineIcons::paintClose);
    }

    /**
     * 隐私：盾牌 + 锁孔
     */
    public static Icon shield(int size) {
        return create(size, false, LineIcons::paintShield);
    }

    public static Icon shieldActive(int size) {
        return create(size, true, LineIcons::paintShield);
    }

    /**
     * 外观：太阳
     */
    public static Icon sun(int size) {
        return create(size, false, LineIcons::paintSun);
    }

    public static Icon sunActive(int size) {
        return create(size, true, LineIcons::paintSun);
    }

    /**
     * 关于：圆圈 + 字母 i
     */
    public static Icon info(int size) {
        return create(size, false, LineIcons::paintInfo);
    }

    public static Icon infoActive(int size) {
        return create(size, true, LineIcons::paintInfo);
    }

    /**
     * 更改头像：人像 + 右下角相机
     */
    public static Icon avatar(int size) {
        return create(size, false, LineIcons::paintAvatar);
    }

    public static Icon avatarActive(int size) {
        return create(size, true, LineIcons::paintAvatar);
    }

    // ------------------------------------------------------------------
    // 工厂方法：右键菜单图标
    // ------------------------------------------------------------------

    /**
     * 启动/暂停：播放三角 + 暂停双竖条
     */
    public static Icon playPause() {
        return create(DEFAULT_ICON_SIZE, false, LineIcons::paintPlayPause);
    }

    /**
     * 复制：两张叠放的文档
     */
    public static Icon copy() {
        return create(DEFAULT_ICON_SIZE, false, LineIcons::paintCopy);
    }

    /**
     * 删除：垃圾桶
     */
    public static Icon delete() {
        return create(DEFAULT_ICON_SIZE, false, LineIcons::paintDelete);
    }

    public static Icon delete(int size) {
        return create(size, false, LineIcons::paintDelete);
    }

    public static Icon deleteActive(int size) {
        return create(size, true, LineIcons::paintDelete);
    }

    /**
     * 转发：右向弯曲箭头
     */
    public static Icon forward() {
        return create(DEFAULT_ICON_SIZE, false, LineIcons::paintForward);
    }

    /**
     * 撤回：回转箭头
     */
    public static Icon revoke() {
        return create(DEFAULT_ICON_SIZE, false, LineIcons::paintRevoke);
    }

    /**
     * 转文字：字母 A + 短横线
     */
    public static Icon text() {
        return create(DEFAULT_ICON_SIZE, false, LineIcons::paintText);
    }

    /**
     * 打开文件夹：文件夹轮廓
     */
    public static Icon folder() {
        return create(DEFAULT_ICON_SIZE, false, LineIcons::paintFolder);
    }

    /**
     * 剪切：剪刀
     */
    public static Icon scissors() {
        return create(DEFAULT_ICON_SIZE, false, LineIcons::paintScissors);
    }

    /**
     * 粘贴：剪贴板
     */
    public static Icon paste() {
        return create(DEFAULT_ICON_SIZE, false, LineIcons::paintPaste);
    }

    /**
     * 全选：虚线框 + 四角标记
     */
    public static Icon selectAll() {
        return create(DEFAULT_ICON_SIZE, false, LineIcons::paintSelectAll);
    }

    /**
     * 放大：放大镜带 +
     */
    public static Icon zoomIn() {
        return create(DEFAULT_ICON_SIZE, false, (g2, color) -> paintZoom(g2, color, true));
    }

    /**
     * 缩小：放大镜带 -
     */
    public static Icon zoomOut() {
        return create(DEFAULT_ICON_SIZE, false, (g2, color) -> paintZoom(g2, color, false));
    }

    /**
     * 另存为：向下箭头落到托盘
     */
    public static Icon saveAs() {
        return create(DEFAULT_ICON_SIZE, false, LineIcons::paintSaveAs);
    }

    // ------------------------------------------------------------------
    // 工厂方法：主操作菜单图标
    // ------------------------------------------------------------------

    /**
     * 创建群聊：两个人物剪影
     */
    public static Icon groupChat() {
        return create(DEFAULT_ICON_SIZE, false, LineIcons::paintGroupChat);
    }

    public static Icon groupChat(int size) {
        return create(size, false, LineIcons::paintGroupChat);
    }

    /**
     * 添加群成员：圆圈 + 加号
     */
    public static Icon addMember(int size) {
        return create(size, false, LineIcons::paintAddMember);
    }

    /**
     * 移除群成员：圆圈 + 减号
     */
    public static Icon removeMember(int size) {
        return create(size, false, LineIcons::paintRemoveMember);
    }

    /**
     * 好友统计：柱状图
     */
    public static Icon statistics() {
        return create(DEFAULT_ICON_SIZE, false, LineIcons::paintChart);
    }

    /**
     * 系统设置：齿轮
     */
    public static Icon setting() {
        return create(DEFAULT_ICON_SIZE, false, LineIcons::paintSetting);
    }

    /**
     * 密码锁屏：锁
     */
    public static Icon lock() {
        return create(DEFAULT_ICON_SIZE, false, LineIcons::paintLock);
    }

    public static Icon lock(int size) {
        return create(size, false, LineIcons::paintLock);
    }

    public static Icon lockActive(int size) {
        return create(size, true, LineIcons::paintLock);
    }

    /**
     * 刷新图标：环形箭头
     */
    public static Icon refreshIcon() {
        return create(DEFAULT_ICON_SIZE, false, LineIcons::paintRefreshIcon);
    }

    /**
     * 刷新头像：人像 + 小环形箭头
     */
    public static Icon refreshAvatar() {
        return create(DEFAULT_ICON_SIZE, false, LineIcons::paintRefreshAvatar);
    }

    private static Icon create(int size, boolean active, Painter painter) {
        return new LineIcons(size, active, painter);
    }

    // ------------------------------------------------------------------
    // 具体造型
    // ------------------------------------------------------------------

    /**
     * 文件夹 + 文档行
     */
    private static void paintFile(Graphics2D g2, Color color) {
        g2.setColor(color);
        Path2D.Float folder = new Path2D.Float();
        folder.moveTo(3.4f, 16.2f);
        folder.lineTo(3.4f, 6.2f);
        folder.lineTo(8.2f, 6.2f);
        folder.lineTo(10.0f, 8.2f);
        folder.lineTo(16.6f, 8.2f);
        folder.lineTo(16.6f, 16.2f);
        folder.closePath();
        g2.draw(folder);
        line(g2, 6.6f, 11.2f, 13.4f, 11.2f);
        line(g2, 6.6f, 13.8f, 11.4f, 13.8f);
    }

    /**
     * 笑脸：圆脸 + 两眼 + 微笑
     */
    private static void paintEmotion(Graphics2D g2, Color color) {
        g2.setColor(color);
        g2.draw(new Ellipse2D.Float(3.2f, 3.2f, 13.6f, 13.6f));
        line(g2, 7.4f, 7.2f, 7.4f, 8.8f);
        line(g2, 12.6f, 7.2f, 12.6f, 8.8f);
        Path2D.Float smile = new Path2D.Float();
        smile.moveTo(6.9f, 11.6f);
        smile.quadTo(10.0f, 14.6f, 13.1f, 11.6f);
        g2.draw(smile);
    }

    /**
     * 裁剪角标：左上一个、右下两段直角
     */
    private static void paintCut(Graphics2D g2, Color color) {
        g2.setColor(color);
        // 左上角
        line(g2, 4.2f, 9.0f, 4.2f, 4.2f);
        line(g2, 4.2f, 4.2f, 9.0f, 4.2f);
        // 右下角
        line(g2, 15.8f, 11.0f, 15.8f, 15.8f);
        line(g2, 15.8f, 15.8f, 11.0f, 15.8f);
    }

    /**
     * 盾牌 + 对勾，表示防撤回
     */
    private static void paintPrevent(Graphics2D g2, Color color) {
        g2.setColor(color);
        Path2D.Float shield = new Path2D.Float();
        shield.moveTo(10.0f, 3.2f);
        shield.lineTo(16.2f, 5.6f);
        shield.lineTo(16.2f, 10.4f);
        shield.curveTo(16.2f, 14.2f, 13.4f, 16.4f, 10.0f, 17.2f);
        shield.curveTo(6.6f, 16.4f, 3.8f, 14.2f, 3.8f, 10.4f);
        shield.lineTo(3.8f, 5.6f);
        shield.closePath();
        g2.draw(shield);
        Path2D.Float check = new Path2D.Float();
        check.moveTo(6.9f, 10.2f);
        check.lineTo(9.2f, 12.4f);
        check.lineTo(13.2f, 7.9f);
        g2.draw(check);
    }

    /**
     * 机器人头：天线 + 圆角方头 + 两眼 + 嘴
     */
    private static void paintRobot(Graphics2D g2, Color color) {
        g2.setColor(color);
        line(g2, 10.0f, 5.4f, 10.0f, 3.2f);
        g2.fill(new Ellipse2D.Float(8.9f, 1.9f, 2.2f, 2.2f));
        g2.draw(new RoundRectangle2D.Float(3.6f, 5.4f, 12.8f, 9.8f, 5.0f, 5.0f));
        g2.fill(new Ellipse2D.Float(6.8f, 8.8f, 1.9f, 1.9f));
        g2.fill(new Ellipse2D.Float(11.3f, 8.8f, 1.9f, 1.9f));
        line(g2, 8.2f, 12.6f, 11.8f, 12.6f);
    }

    /**
     * 柱状图：三根高度不同的柱子（描边不填充）
     */
    private static void paintChart(Graphics2D g2, Color color) {
        g2.setColor(color);
        g2.draw(new RoundRectangle2D.Float(3.4f, 10.4f, 3.4f, 6.4f, 1.2f, 1.2f));
        g2.draw(new RoundRectangle2D.Float(8.3f, 5.6f, 3.4f, 11.2f, 1.2f, 1.2f));
        g2.draw(new RoundRectangle2D.Float(13.2f, 12.6f, 3.4f, 4.2f, 1.2f, 1.2f));
    }

    /**
     * 聊天：圆角对话气泡 + 左侧小尾巴 + 三个点
     */
    private static void paintChat(Graphics2D g2, Color color) {
        g2.setColor(color);
        g2.draw(new RoundRectangle2D.Float(2.4f, 3.8f, 15.2f, 10.4f, 4.0f, 4.0f));
        Path2D.Float tail = new Path2D.Float();
        tail.moveTo(6.2f, 14.0f);
        tail.lineTo(6.2f, 17.4f);
        tail.lineTo(10.4f, 14.0f);
        g2.draw(tail);
        g2.fill(new Ellipse2D.Float(6.4f, 8.2f, 1.9f, 1.9f));
        g2.fill(new Ellipse2D.Float(9.1f, 8.2f, 1.9f, 1.9f));
        g2.fill(new Ellipse2D.Float(11.8f, 8.2f, 1.9f, 1.9f));
    }

    /**
     * 联系人：人像轮廓
     */
    private static void paintContacts(Graphics2D g2, Color color) {
        g2.setColor(color);
        g2.draw(new Ellipse2D.Float(6.7f, 3.4f, 6.6f, 6.6f));
        Path2D.Float shoulder = new Path2D.Float();
        shoulder.moveTo(3.8f, 16.8f);
        shoulder.quadTo(10.0f, 10.4f, 16.2f, 16.8f);
        g2.draw(shoulder);
    }

    /**
     * 公众号：报纸
     */
    private static void paintPublicAccounts(Graphics2D g2, Color color) {
        g2.setColor(color);
        g2.draw(new RoundRectangle2D.Float(3.2f, 4.2f, 13.6f, 11.8f, 1.8f, 1.8f));
        line(g2, 5.8f, 7.4f, 14.2f, 7.4f);
        line(g2, 5.8f, 10.6f, 11.0f, 10.6f);
        line(g2, 5.8f, 13.4f, 11.0f, 13.4f);
        line(g2, 12.8f, 10.6f, 14.2f, 10.6f);
        line(g2, 12.8f, 13.4f, 14.2f, 13.4f);
    }

    /**
     * 定时任务：时钟
     */
    private static void paintClock(Graphics2D g2, Color color) {
        g2.setColor(color);
        g2.draw(new Ellipse2D.Float(3.2f, 3.2f, 13.6f, 13.6f));
        line(g2, 10.0f, 6.0f, 10.0f, 10.4f);
        line(g2, 10.0f, 10.4f, 13.2f, 12.2f);
    }

    /**
     * 菜单：三条横线
     */
    private static void paintMenu(Graphics2D g2, Color color) {
        g2.setColor(color);
        line(g2, 3.8f, 6.0f, 16.2f, 6.0f);
        line(g2, 3.8f, 10.0f, 16.2f, 10.0f);
        line(g2, 3.8f, 14.0f, 16.2f, 14.0f);
    }

    /**
     * 向下箭头
     */
    private static void paintChevronDown(Graphics2D g2, Color color) {
        g2.setColor(color);
        line(g2, 5.6f, 8.0f, 10.0f, 12.4f);
        line(g2, 10.0f, 12.4f, 14.4f, 8.0f);
    }

    /**
     * 向上箭头
     */
    private static void paintChevronUp(Graphics2D g2, Color color) {
        g2.setColor(color);
        line(g2, 5.6f, 12.4f, 10.0f, 8.0f);
        line(g2, 10.0f, 8.0f, 14.4f, 12.4f);
    }

    /**
     * 向左箭头
     */
    private static void paintChevronLeft(Graphics2D g2, Color color) {
        g2.setColor(color);
        line(g2, 12.4f, 5.6f, 8.0f, 10.0f);
        line(g2, 8.0f, 10.0f, 12.4f, 14.4f);
    }

    /**
     * 向右箭头
     */
    private static void paintChevronRight(Graphics2D g2, Color color) {
        g2.setColor(color);
        line(g2, 7.6f, 5.6f, 12.0f, 10.0f);
        line(g2, 12.0f, 10.0f, 7.6f, 14.4f);
    }

    /**
     * 关闭：两条交叉斜线
     */
    private static void paintClose(Graphics2D g2, Color color) {
        g2.setColor(color);
        line(g2, 5.2f, 5.2f, 14.8f, 14.8f);
        line(g2, 14.8f, 5.2f, 5.2f, 14.8f);
    }

    /**
     * 盾牌（隐私保护），内部不再加符号，避免与防撤回图标的对勾混淆
     */
    private static void paintShield(Graphics2D g2, Color color) {
        g2.setColor(color);
        Path2D.Float shield = new Path2D.Float();
        shield.moveTo(10.0f, 3.2f);
        shield.lineTo(16.2f, 5.6f);
        shield.lineTo(16.2f, 10.4f);
        shield.curveTo(16.2f, 14.2f, 13.4f, 16.4f, 10.0f, 17.2f);
        shield.curveTo(6.6f, 16.4f, 3.8f, 14.2f, 3.8f, 10.4f);
        shield.lineTo(3.8f, 5.6f);
        shield.closePath();
        g2.draw(shield);
    }

    /**
     * 太阳：圆心 + 8 道光芒
     */
    private static void paintSun(Graphics2D g2, Color color) {
        g2.setColor(color);
        g2.draw(new Ellipse2D.Float(7.2f, 7.2f, 5.6f, 5.6f));
        for (int i = 0; i < 8; i++) {
            double angle = Math.PI / 4 * i;
            double cos = Math.cos(angle);
            double sin = Math.sin(angle);
            line(g2, (float) (10 + cos * 4.6f), (float) (10 + sin * 4.6f),
                    (float) (10 + cos * 6.8f), (float) (10 + sin * 6.8f));
        }
    }

    /**
     * 圆圈 + 字母 i
     */
    private static void paintInfo(Graphics2D g2, Color color) {
        g2.setColor(color);
        g2.draw(new Ellipse2D.Float(3.2f, 3.2f, 13.6f, 13.6f));
        g2.fill(new Ellipse2D.Float(9.1f, 6.2f, 1.8f, 1.8f));
        line(g2, 10.0f, 9.2f, 10.0f, 13.9f);
    }

    /**
     * 人像 + 右下角相机
     */
    private static void paintAvatar(Graphics2D g2, Color color) {
        g2.setColor(color);
        g2.draw(new Ellipse2D.Float(3.4f, 2.6f, 6.0f, 6.0f));
        Path2D.Float shoulder = new Path2D.Float();
        shoulder.moveTo(2.0f, 13.6f);
        shoulder.quadTo(6.6f, 9.0f, 10.8f, 12.4f);
        g2.draw(shoulder);
        // 相机：机身 + 镜头
        g2.draw(new RoundRectangle2D.Float(11.2f, 11.2f, 6.6f, 5.2f, 1.8f, 1.8f));
        g2.draw(new Ellipse2D.Float(12.8f, 12.3f, 3.4f, 3.4f));
    }

    /**
     * 启动/暂停：播放三角 + 暂停双竖条
     */
    private static void paintPlayPause(Graphics2D g2, Color color) {
        g2.setColor(color);
        Path2D.Float play = new Path2D.Float();
        play.moveTo(3.4f, 5.2f);
        play.lineTo(9.6f, 10.0f);
        play.lineTo(3.4f, 14.8f);
        play.closePath();
        g2.draw(play);
        line(g2, 13.3f, 5.6f, 13.3f, 14.4f);
        line(g2, 16.5f, 5.6f, 16.5f, 14.4f);
    }

    /**
     * 复制：后一张文档只画上/右两边，前一张完整
     */
    private static void paintCopy(Graphics2D g2, Color color) {
        g2.setColor(color);
        Path2D.Float back = new Path2D.Float();
        back.moveTo(6.6f, 3.4f);
        back.lineTo(15.8f, 3.4f);
        back.lineTo(15.8f, 12.6f);
        g2.draw(back);
        g2.draw(new RoundRectangle2D.Float(3.6f, 6.6f, 9.6f, 10.0f, 2.4f, 2.4f));
        line(g2, 6.2f, 10.0f, 10.6f, 10.0f);
        line(g2, 6.2f, 13.0f, 9.2f, 13.0f);
    }

    /**
     * 垃圾桶：盖子 + 提手 + 桶身 + 两道竖纹
     */
    private static void paintDelete(Graphics2D g2, Color color) {
        g2.setColor(color);
        line(g2, 3.6f, 6.2f, 16.4f, 6.2f);
        Path2D.Float handle = new Path2D.Float();
        handle.moveTo(7.8f, 6.2f);
        handle.lineTo(7.8f, 3.8f);
        handle.lineTo(12.2f, 3.8f);
        handle.lineTo(12.2f, 6.2f);
        g2.draw(handle);
        Path2D.Float body = new Path2D.Float();
        body.moveTo(5.4f, 6.2f);
        body.lineTo(6.2f, 16.6f);
        body.lineTo(13.8f, 16.6f);
        body.lineTo(14.6f, 6.2f);
        g2.draw(body);
        line(g2, 8.6f, 9.0f, 8.6f, 14.0f);
        line(g2, 11.4f, 9.0f, 11.4f, 14.0f);
    }

    /**
     * 转发：从左下弯向右上的箭头
     */
    private static void paintForward(Graphics2D g2, Color color) {
        g2.setColor(color);
        Path2D.Float curve = new Path2D.Float();
        curve.moveTo(3.4f, 15.8f);
        curve.quadTo(5.6f, 8.4f, 13.4f, 7.6f);
        g2.draw(curve);
        // 箭头方向取曲线终点切线方向
        arrowHead(g2, 15.2, 7.4, Math.atan2(-0.8, 7.8));
    }

    /**
     * 撤回：逆时针回转的箭头
     */
    private static void paintRevoke(Graphics2D g2, Color color) {
        g2.setColor(color);
        paintCircleArrow(g2, 10.0f, 10.2f, 5.8f, 5.8f, 150f, 290f);
    }

    /**
     * 转文字：字母 A + 底部短横线
     */
    private static void paintText(Graphics2D g2, Color color) {
        g2.setColor(color);
        line(g2, 6.6f, 14.2f, 10.0f, 4.6f);
        line(g2, 13.4f, 14.2f, 10.0f, 4.6f);
        line(g2, 7.7f, 10.8f, 12.3f, 10.8f);
        line(g2, 6.2f, 16.8f, 13.8f, 16.8f);
    }

    /**
     * 文件夹轮廓
     */
    private static void paintFolder(Graphics2D g2, Color color) {
        g2.setColor(color);
        Path2D.Float folder = new Path2D.Float();
        folder.moveTo(3.4f, 16.4f);
        folder.lineTo(3.4f, 4.6f);
        folder.lineTo(8.4f, 4.6f);
        folder.lineTo(10.2f, 7.0f);
        folder.lineTo(16.6f, 7.0f);
        folder.lineTo(16.6f, 16.4f);
        folder.closePath();
        g2.draw(folder);
        line(g2, 3.4f, 9.4f, 16.6f, 9.4f);
    }

    /**
     * 剪刀：两个指环 + 交叉刀刃
     */
    private static void paintScissors(Graphics2D g2, Color color) {
        g2.setColor(color);
        g2.draw(new Ellipse2D.Float(3.6f, 12.4f, 4.0f, 4.0f));
        g2.draw(new Ellipse2D.Float(12.4f, 12.4f, 4.0f, 4.0f));
        line(g2, 6.6f, 13.6f, 14.2f, 4.2f);
        line(g2, 13.4f, 13.6f, 5.8f, 4.2f);
    }

    /**
     * 剪贴板：板身 + 顶部夹子 + 内容行
     */
    private static void paintPaste(Graphics2D g2, Color color) {
        g2.setColor(color);
        g2.draw(new RoundRectangle2D.Float(4.2f, 4.6f, 11.6f, 12.6f, 3.0f, 3.0f));
        g2.draw(new RoundRectangle2D.Float(7.4f, 2.8f, 5.2f, 3.4f, 1.6f, 1.6f));
        line(g2, 7.0f, 9.6f, 13.0f, 9.6f);
        line(g2, 7.0f, 12.6f, 11.0f, 12.6f);
    }

    /**
     * 全选：中间虚线框 + 四角直角标记
     */
    private static void paintSelectAll(Graphics2D g2, Color color) {
        g2.setColor(color);
        g2.setStroke(new BasicStroke(1.4f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND,
                10f, new float[]{2.2f, 2.2f}, 0f));
        g2.draw(new RoundRectangle2D.Float(5.4f, 5.4f, 9.2f, 9.2f, 2.0f, 2.0f));
        g2.setStroke(new BasicStroke(STROKE_WIDTH, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        // 左上
        line(g2, 3.2f, 6.8f, 3.2f, 3.2f);
        line(g2, 3.2f, 3.2f, 6.8f, 3.2f);
        // 右上
        line(g2, 13.2f, 3.2f, 16.8f, 3.2f);
        line(g2, 16.8f, 3.2f, 16.8f, 6.8f);
        // 左下
        line(g2, 3.2f, 13.2f, 3.2f, 16.8f);
        line(g2, 3.2f, 16.8f, 6.8f, 16.8f);
        // 右下
        line(g2, 13.2f, 16.8f, 16.8f, 16.8f);
        line(g2, 16.8f, 16.8f, 16.8f, 13.2f);
    }

    /**
     * 放大镜，plus 为真时画加号，否则画减号
     */
    private static void paintZoom(Graphics2D g2, Color color, boolean plus) {
        g2.setColor(color);
        g2.draw(new Ellipse2D.Float(3.4f, 3.4f, 10.4f, 10.4f));
        line(g2, 12.4f, 12.4f, 16.6f, 16.6f);
        line(g2, 6.2f, 8.6f, 11.0f, 8.6f);
        if (plus) {
            line(g2, 8.6f, 6.2f, 8.6f, 11.0f);
        }
    }

    /**
     * 另存为：向下箭头 + 托盘
     */
    private static void paintSaveAs(Graphics2D g2, Color color) {
        g2.setColor(color);
        Path2D.Float tray = new Path2D.Float();
        tray.moveTo(3.4f, 14.4f);
        tray.lineTo(3.4f, 16.8f);
        tray.lineTo(16.6f, 16.8f);
        tray.lineTo(16.6f, 14.4f);
        g2.draw(tray);
        line(g2, 10.0f, 3.2f, 10.0f, 12.2f);
        line(g2, 6.8f, 9.2f, 10.0f, 12.4f);
        line(g2, 13.2f, 9.2f, 10.0f, 12.4f);
    }

    /**
     * 创建群聊：两个人物剪影
     */
    private static void paintGroupChat(Graphics2D g2, Color color) {
        g2.setColor(color);
        // 后面的人：头 + 半圈肩部
        g2.draw(new Ellipse2D.Float(11.6f, 4.4f, 4.8f, 4.8f));
        g2.draw(new Arc2D.Float(10.8f, 11.0f, 8.0f, 8.0f, 0, 90, Arc2D.OPEN));
        // 前面的人：头 + 肩膀
        g2.draw(new Ellipse2D.Float(3.8f, 4.0f, 6.0f, 6.0f));
        g2.draw(new Arc2D.Float(2.2f, 11.4f, 11.2f, 10.0f, 0, 180, Arc2D.OPEN));
    }

    /**
     * 添加群成员：圆圈 + 居中加号
     */
    private static void paintAddMember(Graphics2D g2, Color color) {
        g2.setColor(color);
        g2.draw(new Ellipse2D.Float(3.2f, 3.2f, 13.6f, 13.6f));
        line(g2, 10.0f, 6.6f, 10.0f, 13.4f);
        line(g2, 6.6f, 10.0f, 13.4f, 10.0f);
    }

    /**
     * 移除群成员：圆圈 + 居中减号
     */
    private static void paintRemoveMember(Graphics2D g2, Color color) {
        g2.setColor(color);
        g2.draw(new Ellipse2D.Float(3.2f, 3.2f, 13.6f, 13.6f));
        line(g2, 6.6f, 10.0f, 13.4f, 10.0f);
    }

    /**
     * 齿轮：外圈 + 8 个齿 + 中心孔
     */
    private static void paintSetting(Graphics2D g2, Color color) {
        g2.setColor(color);
        g2.draw(new Ellipse2D.Float(4.8f, 4.8f, 10.4f, 10.4f));
        for (int i = 0; i < 8; i++) {
            double angle = Math.PI / 4 * i;
            double cos = Math.cos(angle);
            double sin = Math.sin(angle);
            line(g2, (float) (10 + cos * 5.2f), (float) (10 + sin * 5.2f),
                    (float) (10 + cos * 7.4f), (float) (10 + sin * 7.4f));
        }
        g2.draw(new Ellipse2D.Float(7.6f, 7.6f, 4.8f, 4.8f));
    }

    /**
     * 锁：锁梁 + 锁体 + 锁孔
     */
    private static void paintLock(Graphics2D g2, Color color) {
        g2.setColor(color);
        g2.draw(new Arc2D.Float(6.4f, 3.2f, 7.2f, 7.6f, 0, 180, Arc2D.OPEN));
        line(g2, 6.4f, 6.9f, 6.4f, 9.2f);
        line(g2, 13.6f, 6.9f, 13.6f, 9.2f);
        g2.draw(new RoundRectangle2D.Float(4.2f, 9.0f, 11.6f, 8.0f, 2.6f, 2.6f));
        g2.fill(new Ellipse2D.Float(9.1f, 11.8f, 1.8f, 1.8f));
    }

    /**
     * 刷新图标：环形箭头
     */
    private static void paintRefreshIcon(Graphics2D g2, Color color) {
        g2.setColor(color);
        paintCircleArrow(g2, 10.0f, 10.0f, 5.8f, 5.8f, 330f, 300f);
    }

    /**
     * 刷新头像：人像 + 右下角小环形箭头
     */
    private static void paintRefreshAvatar(Graphics2D g2, Color color) {
        g2.setColor(color);
        g2.draw(new Ellipse2D.Float(3.2f, 2.8f, 5.6f, 5.6f));
        g2.draw(new Arc2D.Float(1.8f, 10.2f, 10.4f, 9.6f, 0, 180, Arc2D.OPEN));
        paintCircleArrow(g2, 14.2f, 13.6f, 3.0f, 3.0f, 340f, 280f);
    }

    // ------------------------------------------------------------------
    // 绘制辅助
    // ------------------------------------------------------------------

    private static void line(Graphics2D g2, float x1, float y1, float x2, float y2) {
        g2.draw(new Line2D.Float(x1, y1, x2, y2));
    }

    /**
     * 在 tip 处画箭头，angle 为箭头前进方向（屏幕坐标，弧度）
     */
    private static void arrowHead(Graphics2D g2, double tipX, double tipY, double angle) {
        double back = angle + Math.PI;
        for (double offset : new double[]{-0.55, 0.55}) {
            double a = back + offset;
            g2.draw(new Line2D.Double(tipX, tipY,
                    tipX + Math.cos(a) * ARROW_LENGTH, tipY + Math.sin(a) * ARROW_LENGTH));
        }
    }

    /**
     * 画环形箭头：中心 (cx,cy)，半径 rx/ry，从 startDeg 逆时针扫 extentDeg，箭头画在终点
     */
    private static void paintCircleArrow(Graphics2D g2, float cx, float cy, float rx, float ry,
                                         float startDeg, float extentDeg) {
        g2.draw(new Arc2D.Float(cx - rx, cy - ry, rx * 2, ry * 2, startDeg, extentDeg, Arc2D.OPEN));
        double end = Math.toRadians(startDeg + extentDeg);
        double tipX = cx + rx * Math.cos(end);
        double tipY = cy - ry * Math.sin(end);
        // 逆时针方向的切线
        double angle = Math.atan2(-ry * Math.cos(end), -rx * Math.sin(end));
        arrowHead(g2, tipX, tipY, angle);
    }
}