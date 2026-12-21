package cn.shu.wechat.swing.label;

import cn.shu.wechat.utils.HtmlTextUtil;

import javax.swing.*;

public class HtmlJLabel extends JLabel {
    @Override
    public void setText(String text) {
        super.setText(HtmlTextUtil.toDisplayText(text));
    }
}
