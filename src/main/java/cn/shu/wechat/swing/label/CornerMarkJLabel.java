package cn.shu.wechat.swing.label;

import cn.shu.wechat.utils.FontUtil;
import cn.shu.wechat.utils.IconUtil;
import org.apache.commons.lang3.StringUtils;

import javax.swing.*;
import java.awt.*;

/**
 * @Description
 * @Author SXS
 * @Date 2021/11/12 11:20
 */
public class CornerMarkJLabel extends JLabel {
    public void setCornerText(String cornerText) {
        this.cornerText = cornerText;
    }

    public String getCornerText() {
        return cornerText;
    }

    private String cornerText;
    @Override
    public void paint(Graphics g) {
        super.paint(g);
        if (StringUtils.isEmpty(cornerText)){
            return;
        }
        ImageIcon chatIcon = IconUtil.getIcon(this, "/image/chat_active.png");
        // 以当前实际显示的图标尺寸定位，图标被缩放后角标仍落在右上角
        Icon icon0 = getIcon();
        int iconWidth = icon0 == null ? chatIcon.getIconWidth() : icon0.getIconWidth();
        int iconHeight = icon0 == null ? chatIcon.getIconHeight() : icon0.getIconHeight();
        int x = (this.getWidth() - iconWidth) / 2;
        int y = (this.getHeight() - iconHeight) / 2;
        // 角标按图标宽度比例定位，图标放大后仍贴在右上角，不会压到图形中间
        int markX = x + Math.round(iconWidth * 0.65f);
        int markY = y - 2;
        ImageIcon icon = null;
        g.setColor(Color.WHITE);
        g.setFont(FontUtil.getDefaultFont(14));
        if (cornerText.length()>2){
            cornerText = "99";
        }
        if (cornerText.length()==2){
            icon  = IconUtil.getIcon(this, "/image/count_bg.png");
            g.drawImage(icon.getImage()
                    ,markX,markY,null);
            g.drawString(cornerText,markX+4,markY+13);

        }else {
            icon  = IconUtil.getIcon(this, "/image/red_point16.png");
            g.drawImage(icon.getImage()
                    ,markX,markY,null);
            g.drawString(cornerText,markX+4,markY+13);
        }




    }
}
