package cn.shu.wechat.swing.components;

import cn.shu.wechat.swing.components.message.FileEditorThumbnail;
import cn.shu.wechat.swing.frames.ImageViewerFrame;
import cn.shu.wechat.utils.ClipboardUtil;
import cn.shu.wechat.utils.IconUtil;

import javax.imageio.ImageIO;
import javax.swing.*;
import javax.swing.event.CaretListener;
import javax.swing.text.*;
import java.awt.*;
import java.awt.datatransfer.Transferable;
import java.awt.dnd.*;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.io.File;
import java.io.IOException;

/**
 * Created by 舒新胜 on 03/07/2017.
 */
public class RCTextEditor extends JTextPane implements DropTargetListener {
    private JLabel label;
    private MouseAdapter mouseAdapter;

    public RCTextEditor() {
        super();
        // 输入框里也可能出现 emoji 等微软雅黑缺字形的字符，插入时按片段换成回退字体
        Document document = getDocument();
        if (document instanceof AbstractDocument) {
            ((AbstractDocument) document).setDocumentFilter(new FallbackDocumentFilter());
        }
    }

    public void paste(Object data) {
        if (data instanceof String) {
            this.replaceSelection((String) data);
        } else if (data instanceof ImageIcon) {
            ImageIcon icon = (ImageIcon) data;
            adjustAndInsertIcon(icon);
        } else if (data instanceof java.util.List) {
            java.util.List<Object> list = (java.util.List<Object>) data;
            for (Object obj : list) {
                // 图像
                if (obj instanceof ImageIcon) {
                    adjustAndInsertIcon((ImageIcon) obj);
                }
                // 文件
                else if (obj instanceof String) {
                    FileEditorThumbnail thumbnail = new FileEditorThumbnail((String) obj);
                    this.insertComponent(thumbnail);
                }
            }
        }
    }
    @Override
    public void paste() {
        Object paste = ClipboardUtil.paste();
        paste(paste);
    }
    /**
     * 插入图片到编辑框，并自动调整图片大小
     *
     * @param icon
     */
    private void adjustAndInsertIcon(ImageIcon icon) {
        String path = icon.getDescription();
        int iconWidth = icon.getIconWidth();
        int iconHeight = icon.getIconHeight();
        float scale = iconWidth * 1.0F / iconHeight;
        boolean needToScale = false;
        int max = 50;
        if (iconWidth >= iconHeight && iconWidth > max) {
            iconWidth = max;
            iconHeight = (int) (iconWidth / scale);
            needToScale = true;
        } else if (iconHeight >= iconWidth && iconHeight > max) {
            iconHeight = max;
            iconWidth = (int) (iconHeight * scale);
            needToScale = true;
        }

         label = new JLabel();
        if (needToScale) {
            if (IconUtil.isGIFByFile(path)) {
                icon = IconUtil.preferredGifSize(path, iconWidth, iconHeight);
                icon.setDescription(path);
                label.setIcon(icon);
            }else {
                ImageIcon scaledIcon = new ImageIcon(icon.getImage().getScaledInstance(iconWidth, iconHeight, Image.SCALE_SMOOTH));
                scaledIcon.setDescription(icon.getDescription());
                //this.insertIcon(scaledIcon);
                label.setIcon(scaledIcon);
            }

        } else {
            //this.insertIcon(icon);
            label.setIcon(icon);
        }
        mouseAdapter = new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                // 双击预览选中的图片
                if (e.getClickCount() == 2) {
                    try {
                        ImageViewerFrame.topShow(path);
                    } catch (IOException ex) {
                        throw new RuntimeException(ex);
                    }

                }
                super.mouseClicked(e);
            }
        };
        label.addMouseListener(mouseAdapter);

        insertComponent(label);

    }

    @Override
    public void removeNotify() {
        DropTarget dropTarget = this.getDropTarget();
        if (dropTarget != null) {
            dropTarget.removeDropTargetListener(this);
        }

        if (mouseAdapter != null) {
            label.removeMouseListener(mouseAdapter);
        }
        for (CaretListener caretListener : getCaretListeners()) {
            removeCaretListener(caretListener);
        }
        setCaret(null);
        dropListener = null;
        super.removeNotify();
    }

    @Override
    public void dragEnter(DropTargetDragEvent dtde) {

    }

    @Override
    public void dragOver(DropTargetDragEvent dtde) {

    }

    @Override
    public void dropActionChanged(DropTargetDragEvent dtde) {

    }

    @Override
    public void dragExit(DropTargetEvent dte) {

    }

    @Override
    public void drop(DropTargetDropEvent dtde) {
        if (dropListener != null){
            dropListener.drop(dtde);
        }else{
            dtde.acceptDrop(DnDConstants.ACTION_COPY);
            Transferable transferable = dtde.getTransferable();
            Object data = ClipboardUtil.paste(transferable);
            paste(data);
        }

    }


    public interface DropListener{
        void drop(DropTargetDropEvent dtde);
    }
    private DropListener dropListener;
    public void addDropListener(DropListener dropListener){
        this.dropListener = dropListener;
        this.setDragEnabled(true);
    }

    /**
     * 插入文本时按字形覆盖情况拆成多段：缺字形的片段带上回退字体属性，其余字符保持原属性。
     * 这样输入/粘贴 emoji 不会显示成方框，中文仍用微软雅黑。
     */
    private class FallbackDocumentFilter extends DocumentFilter {

        @Override
        public void insertString(FilterBypass fb, int offset, String string, AttributeSet attr)
                throws BadLocationException {
            insertInRuns(fb, offset, string, attr);
        }

        @Override
        public void replace(FilterBypass fb, int offset, int length, String text, AttributeSet attrs)
                throws BadLocationException {
            if (length > 0) {
                fb.remove(offset, length);
            }
            insertInRuns(fb, offset, text, attrs);
        }

        private void insertInRuns(FilterBypass fb, int offset, String text, AttributeSet attr)
                throws BadLocationException {
            if (text == null || text.isEmpty()) {
                return;
            }
            Font base = getFont();
            if (base == null || !FontFallback.needsFallback(base, text)) {
                fb.insertString(offset, text, attr);
                return;
            }
            int index = 0;
            while (index < text.length()) {
                int codePoint = text.codePointAt(index);
                boolean covered = FontFallback.isCovered(base, codePoint);
                int runEnd = index + Character.charCount(codePoint);
                // 把覆盖情况相同的连续字符归为一段
                while (runEnd < text.length()) {
                    int next = text.codePointAt(runEnd);
                    if (FontFallback.isCovered(base, next) != covered) {
                        break;
                    }
                    runEnd += Character.charCount(next);
                }
                String run = text.substring(index, runEnd);
                if (covered) {
                    fb.insertString(offset + index, run, attr);
                } else {
                    fb.insertString(offset + index, run, FontFallback.fallbackAttributes(attr, base));
                }
                index = runEnd;
            }
        }
    }
}
