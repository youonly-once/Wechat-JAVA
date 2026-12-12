package cn.shu.wechat.swing.panels.chat;

import javax.swing.*;

public interface SendMsgListener {
    void sendEmojiMessage(ImageIcon imageIcon);

    public void sendFileMessage(String uploadFilename);

    public void sendTextMessage(String content);
}