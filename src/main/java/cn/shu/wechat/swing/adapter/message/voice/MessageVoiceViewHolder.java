package cn.shu.wechat.swing.adapter.message.voice;

import cn.shu.wechat.swing.adapter.message.BaseMessageViewHolder;
import cn.shu.wechat.swing.components.CountDownJLabel;
import cn.shu.wechat.swing.components.GradientProgressBarUI;
import cn.shu.wechat.swing.components.RCProgressBar;
import cn.shu.wechat.swing.components.SizeAutoAdjustTextArea;
import cn.shu.wechat.swing.components.message.RCAttachmentMessageBubble;
import cn.shu.wechat.utils.FontUtil;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseListener;

/**
 * 语音消息 ViewHolder 基类
 * 支持通过右键菜单触发转文字，并在语音气泡下方实时展示识别文本
 */
public abstract class MessageVoiceViewHolder extends BaseMessageViewHolder {

    public final CountDownJLabel durationText = new CountDownJLabel();
    public final JLabel gapText = new JLabel();
    public final JLabel unitLabel = new JLabel("''");
    public final JLabel voiceImgLabel = new JLabel();

    public RCAttachmentMessageBubble messageBubble;

    /** 播放进度条 */
    public final RCProgressBar progressBar = new RCProgressBar(2) {
        @Override
        public void setVisible(boolean aFlag) {
            if (aFlag) {
                super.setVisible(aFlag);
            } else {
                setValue(0);
            }
        }
    };

    /** 转文字文本区（真实内容） */
    public final SizeAutoAdjustTextArea asrTextArea;

    /** 转文字容器面板（负责 padding + 白色背景，隔离 SizeAutoAdjustTextArea 的尺寸计算） */
    public final JPanel asrPanel;

    /** 转写状态：0=未转写, 1=转写中, 2=已完成 */
    public volatile int asrStatus = 0;

    protected MessageVoiceViewHolder() {
        asrTextArea = new SizeAutoAdjustTextArea(280);
        asrPanel = new JPanel(new BorderLayout());
        asrPanel.add(asrTextArea, BorderLayout.CENTER);
    }

    protected void setListeners() {
        MouseAdapter mouseListener = messageBubble.getMouseListener();
        durationText.addMouseListener(mouseListener);
        voiceImgLabel.addMouseListener(mouseListener);
        unitLabel.addMouseListener(mouseListener);
        gapText.addMouseListener(mouseListener);
    }

    protected void initComponents() {
        progressBar.setUI(new GradientProgressBarUI());
        progressBar.setVisible(true);
        progressBar.setMinimum(0);
        progressBar.setValue(0);
        progressBar.setMaximum(100);

        // 文本区：负责显示内容，背景透明，让外层 Panel 的白色露出来
       // asrTextArea.setFont(FontUtil.getDefaultFont(12));
       // asrTextArea.setForeground(new Color(100, 100, 100));
        asrTextArea.setOpaque(false);
        asrTextArea.setEditable(false);

        // 容器面板：负责 padding 和白色背景，与 SizeAutoAdjustTextArea 完全解耦
        asrPanel.setBackground(Color.WHITE);
        asrPanel.setOpaque(true);
        asrPanel.setBorder(new EmptyBorder(4, 6, 8, 0));
        asrPanel.setVisible(false);
    }

    protected void initView() {
        setLayout(new GridBagLayout());
        messageBubble.setCursor(new Cursor(Cursor.HAND_CURSOR));
    }

    public void removeUnreadPoint() {
    }

    @Override
    public void removeNotify() {
        for (MouseListener mouseListener : messageBubble.getMouseListeners()) {
            messageBubble.removeMouseListener(mouseListener);
        }
        super.removeNotify();
    }
}
