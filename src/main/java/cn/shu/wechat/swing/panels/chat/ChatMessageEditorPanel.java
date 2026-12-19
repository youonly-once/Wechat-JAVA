package cn.shu.wechat.swing.panels.chat;

import cn.shu.wechat.api.ContactsTools;
import cn.shu.wechat.entity.Status;
import cn.shu.wechat.mapper.StatusMapper;
import cn.shu.wechat.service.impl.IMsgHandlerFaceImpl;
import cn.shu.wechat.swing.components.*;
import cn.shu.wechat.swing.components.message.ChatEditorPopupMenu;
import cn.shu.wechat.swing.frames.BombFrame;
import cn.shu.wechat.swing.frames.ScreenShotFrame;
import cn.shu.wechat.swing.listener.ExpressionListener;
import cn.shu.wechat.swing.panels.ChartPopupMenu;
import cn.shu.wechat.swing.panels.ParentAvailablePanel;
import cn.shu.wechat.utils.*;

import javax.swing.*;
import javax.swing.border.CompoundBorder;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.awt.dnd.DropTarget;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;

/**
 * Created by 舒新胜 on 17-5-30.
 */
public class ChatMessageEditorPanel extends ParentAvailablePanel {
    /**
     * 工具栏图标统一尺寸
     */
    private static final int ICON_SIZE = 20;

    private JPanel controlLabel;
    private JLabel fileLabel;
    private JLabel expressionLabel;
    private JLabel cutLabel;
    private JLabel preventUndoLabel;
    private JLabel autoReplyLabel;
    private JLabel bombMsgLabel;
    private JLabel chartMsgLabel;

    public static final MessageEditorExpressionPopup messageEditorExpressionPopup = new MessageEditorExpressionPopup();
    private RCTextEditor textEditor;
    private final String roomId;
    private static final ChatEditorPopupMenu chatEditorPopupMenu = new ChatEditorPopupMenu();
    private static String shareRoomId;
    private static RCTextEditor shareTextEditor;

    static {
        setStaticListeners();
    }

    /**
     * 3个非共享变量
     */
    private JScrollPane textScrollPane;
    private JPanel sendPanel;
    private RCButton sendButton;
    private ImageIcon fileNormalIcon;
    private ImageIcon fileActiveIcon;
    private ImageIcon emotionNormalIcon;
    private ImageIcon emotionActiveIcon;
    private ImageIcon cutNormalIcon;
    private ImageIcon cutActiveIcon;
    private ImageIcon preventUndoNormalIcon;
    private ImageIcon preventUndoActiveIcon;
    private ImageIcon autoReplyNormalIcon;
    private ImageIcon autoReplyActiveIcon;
    private ImageIcon bombMsgNormalIcon;
    ;
    private ImageIcon bombMsgActiveIcon;
    private ImageIcon chartNormalIcon;

    public ChatMessageEditorPanel(JPanel parent, String roomId) {
        super(parent);
        this.roomId = roomId;
        shareRoomId = roomId;
        initComponents();
        initView();
        setListeners();


    }
    private ImageIcon chartActiveIcon;

    private static void setStaticListeners() {
        messageEditorExpressionPopup.setExpressionListener(new ExpressionListener() {
            @Override
            public void onSelected(String code) {

                shareTextEditor.replaceSelection(code);
            }

            @Override
            public void onSelected(Icon icon) {
                shareTextEditor.insertIcon(icon);
            }
        });

    }

    private void initComponents() {
        Cursor handCursor = new Cursor(Cursor.HAND_CURSOR);
        controlLabel = new JPanel();
        controlLabel.setLayout(new FlowLayout(FlowLayout.LEFT, 16, 0));
        controlLabel.setOpaque(false);

        fileLabel = new JLabel();
        fileNormalIcon = IconUtil.getIcon(this, "/image/file.png", ICON_SIZE, ICON_SIZE);
        fileActiveIcon = IconUtil.getIcon(this, "/image/file_active.png", ICON_SIZE, ICON_SIZE);
        fileLabel.setIcon(fileNormalIcon);
        fileLabel.setCursor(handCursor);
        fileLabel.setToolTipText("发送文件/图片");

        expressionLabel = new JLabel();
        emotionNormalIcon = IconUtil.getIcon(this, "/image/emotion.png", ICON_SIZE, ICON_SIZE);
        emotionActiveIcon = IconUtil.getIcon(this, "/image/emotion_active.png", ICON_SIZE, ICON_SIZE);
        expressionLabel.setIcon(emotionNormalIcon);
        expressionLabel.setCursor(handCursor);
        expressionLabel.setToolTipText("表情");

        cutLabel = new JLabel();
        cutNormalIcon = IconUtil.getIcon(this, "/image/cut.png", ICON_SIZE, ICON_SIZE);
        cutActiveIcon = IconUtil.getIcon(this, "/image/cut_active.png", ICON_SIZE, ICON_SIZE);
        cutLabel.setIcon(cutNormalIcon);
        cutLabel.setCursor(handCursor);
        if (OSUtil.getOsType() == OSUtil.Windows) {
            cutLabel.setToolTipText("截图(Alt + S)");
        } else {
            cutLabel.setToolTipText("截图(当前系统下不支持全局热键)");
        }


        preventUndoLabel = new JLabel();
        preventUndoNormalIcon = IconUtil.getIcon(this, "/image/prevent.png", ICON_SIZE, ICON_SIZE);
        preventUndoActiveIcon = IconUtil.getIcon(this, "/image/prevent_active.png", ICON_SIZE, ICON_SIZE);
        preventUndoLabel.setIcon(preventUndoNormalIcon);
        preventUndoLabel.setCursor(handCursor);

        autoReplyLabel = new JLabel();
        autoReplyNormalIcon = IconUtil.getIcon(this, "/image/robot.png", ICON_SIZE, ICON_SIZE);
        autoReplyActiveIcon = IconUtil.getIcon(this, "/image/robot_active.png", ICON_SIZE, ICON_SIZE);
        autoReplyLabel.setIcon(autoReplyNormalIcon);
        autoReplyLabel.setCursor(handCursor);
        setUndoAndAutoLabel();

        bombMsgLabel = new JLabel();
        bombMsgNormalIcon = IconUtil.getIcon(this, "/image/bomb.png", ICON_SIZE, ICON_SIZE);
        bombMsgActiveIcon = IconUtil.getIcon(this, "/image/bomb_active.png", ICON_SIZE, ICON_SIZE);
        bombMsgLabel.setIcon(bombMsgNormalIcon);
        bombMsgLabel.setCursor(handCursor);


        chartMsgLabel = new JLabel();
        chartNormalIcon = IconUtil.getIcon(this, "/image/chart.png", ICON_SIZE, ICON_SIZE);
        chartActiveIcon = IconUtil.getIcon(this, "/image/chart_active.png", ICON_SIZE, ICON_SIZE);
        chartMsgLabel.setIcon(chartNormalIcon);
        chartMsgLabel.setCursor(handCursor);

        textEditor = new RCTextEditor();
        new DropTarget(textEditor, textEditor);
        textEditor.setDragEnabled(true);
        textEditor.setBackground(Colors.CARD_BACKGROUND);
        textEditor.setFont(FontUtil.getDefaultFont(14));
        textEditor.setMargin(new Insets(4, 6, 4, 6));
        textScrollPane = new JScrollPane(textEditor);
        textScrollPane.getVerticalScrollBar().setUI(new ScrollUI(Colors.SCROLL_BAR_THUMB, Colors.CARD_BACKGROUND));
        textScrollPane.getViewport().setBackground(Colors.CARD_BACKGROUND);
        textScrollPane.setHorizontalScrollBarPolicy(JScrollPane.HORIZONTAL_SCROLLBAR_NEVER);
        textScrollPane.setVerticalScrollBarPolicy(JScrollPane.VERTICAL_SCROLLBAR_AS_NEEDED);
        textScrollPane.setBorder(null);
        textScrollPane.setOpaque(false);

        sendPanel = new JPanel(new BorderLayout());
        sendPanel.setOpaque(false);

        sendButton = new RCButton("发 送", Colors.MAIN_COLOR, Colors.MAIN_COLOR_DARKER, Colors.MAIN_COLOR_DARKER);
        sendPanel.add(sendButton, BorderLayout.EAST);
        sendButton.setForeground(Colors.FONT_WHITE);
        sendButton.setFont(FontUtil.getDefaultFont(13));
        sendButton.setPreferredSize(new Dimension(78, 30));
        sendButton.setToolTipText("Enter发送消息，Ctrl+Enter换行");
    }

    private void initView() {
        this.setLayout(new BorderLayout());
        this.setBackground(Colors.CHAT_BACKGROUND_WHITE);
        // 输入区上下留白，让白色卡片与聊天区背景分离
        this.setBorder(new EmptyBorder(6, 14, 12, 14));

        controlLabel.add(expressionLabel);
        controlLabel.add(preventUndoLabel);

        controlLabel.add(fileLabel);
        controlLabel.add(cutLabel);
        controlLabel.add(bombMsgLabel);
        controlLabel.add(autoReplyLabel);
        controlLabel.add(chartMsgLabel);

        // 工具栏与发送按钮同一行，包裹在白色圆角卡片中
        JPanel bottomBar = new JPanel(new BorderLayout());
        bottomBar.setOpaque(false);
        bottomBar.setBorder(new EmptyBorder(6, 0, 0, 0));
        bottomBar.add(controlLabel, BorderLayout.WEST);
        bottomBar.add(sendPanel, BorderLayout.EAST);

        JPanel composer = new JPanel(new BorderLayout());
        composer.setBackground(Colors.CARD_BACKGROUND);
        composer.setBorder(new CompoundBorder(
                new RoundedBorder(8, Colors.LIGHT_GRAY),
                new EmptyBorder(8, 8, 6, 8)));
        composer.add(textScrollPane, BorderLayout.CENTER);
        composer.add(bottomBar, BorderLayout.SOUTH);

        add(composer, BorderLayout.CENTER);
    }

    public void addShareComponent() {
        shareRoomId = roomId;
        if (shareTextEditor != null) {
            ChatPanelContainer.getContext().removeAllListenersRecursively(shareTextEditor);
        }
        shareTextEditor = textEditor;
        //切换聊天时刷新防撤回/自动回复图标状态，避免显示上一个聊天的状态
        setUndoAndAutoLabel();
    }

    public static void removeShareComponent() {
        shareRoomId = null;
        if (shareTextEditor != null) {
            ChatPanelContainer.getContext().removeAllListenersRecursively(shareTextEditor);
        }
        shareTextEditor = null;
    }

    private void setListeners() {

        textEditor.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseReleased(MouseEvent e) {
                if (e.getButton() == MouseEvent.BUTTON3) {
                    chatEditorPopupMenu.show((Component) e.getSource(), e.getX(), e.getY());
                }
                super.mouseReleased(e);
            }
        });



        fileLabel.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseEntered(MouseEvent e) {
                fileLabel.setIcon(fileActiveIcon);
                super.mouseEntered(e);
            }

            @Override
            public void mouseExited(MouseEvent e) {
                fileLabel.setIcon(fileNormalIcon);
                super.mouseExited(e);
            }
        });

        expressionLabel.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseEntered(MouseEvent e) {
                expressionLabel.setIcon(emotionActiveIcon);
                super.mouseEntered(e);
            }

            @Override
            public void mouseExited(MouseEvent e) {
                expressionLabel.setIcon(emotionNormalIcon);
                super.mouseExited(e);
            }

            @Override
            public void mouseClicked(MouseEvent e) {
                messageEditorExpressionPopup.show((Component) e.getSource(), e.getX() - 200, e.getY() - 320);
                super.mouseClicked(e);
            }
        });

        cutLabel.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseEntered(MouseEvent e) {
                cutLabel.setIcon(cutActiveIcon);
                super.mouseEntered(e);
            }

            @Override
            public void mouseExited(MouseEvent e) {
                cutLabel.setIcon(cutNormalIcon);
                super.mouseExited(e);
            }

            @Override
            public void mouseClicked(MouseEvent e) {
                ScreenShotFrame ssw = new ScreenShotFrame();
                ssw.setRoomId(shareRoomId);
                ssw.setVisible(true);
                super.mouseClicked(e);
            }
        });


        autoReplyLabel.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                changeAutoStatus();

                super.mouseClicked(e);
            }
        });


        chartMsgLabel.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseEntered(MouseEvent e) {
                chartMsgLabel.setIcon(chartActiveIcon);
                super.mouseEntered(e);
            }

            @Override
            public void mouseExited(MouseEvent e) {
                chartMsgLabel.setIcon(chartNormalIcon);
                super.mouseExited(e);
            }

            @Override
            public void mouseClicked(MouseEvent e) {
                ChartPopupMenu instance = ChartPopupMenu.getInstance(shareRoomId);
                instance.show((Component) e.getSource(), e.getX() - instance.getWidth(), e.getY() - instance.getHeight());
                super.mouseClicked(e);
            }
        });
        final BombFrame[] bombFrame = {null};

        bombMsgLabel.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseEntered(MouseEvent e) {
                bombMsgLabel.setIcon(bombMsgActiveIcon);
                super.mouseEntered(e);
            }

            @Override
            public void mouseExited(MouseEvent e) {
                bombMsgLabel.setIcon(bombMsgNormalIcon);
                super.mouseExited(e);
            }

            @Override
            public void mouseClicked(MouseEvent e) {
                if (bombFrame[0] == null) {
                    bombFrame[0] = new BombFrame(shareRoomId);
                    bombFrame[0].setDefaultCloseOperation(JFrame.HIDE_ON_CLOSE);
                } else {
                    bombFrame[0].setVisible(true);
                }

                super.mouseClicked(e);
            }
        });

        preventUndoLabel.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                changeUndoStatus();
                super.mouseClicked(e);
            }
        });


    }



    public RCTextEditor getEditor() {
        return textEditor;
    }

    public JButton getSendButton() {
        return sendButton;
    }

    public JLabel getUploadFileLabel() {
        return fileLabel;
    }

    /**
     * 修改联系人的自动回复状态
     */
    private void changeAutoStatus() {

        ExecutorServiceUtil.getGlobalExecutorService().submit(() -> {
            Short autoStatus = 0;
            String to = ContactsTools.getContactDisplayNameByUserName(shareRoomId);
            IMsgHandlerFaceImpl face = SpringContextHolder.getBean(IMsgHandlerFaceImpl.class);
            StatusMapper statusMapper = SpringContextHolder.getBean(StatusMapper.class);
            Status status = statusMapper.selectByPrimaryKey(to);
            if (status == null) {
                //开启自动回复
                status = new Status();
                autoStatus = 1;
            } else {
                autoStatus = status.getAutoStatus();
                if (autoStatus == null) {
                    //开启自动回复
                    autoStatus = 1;
                } else if (autoStatus == 1) {
                    //关闭自动回复
                    autoStatus = 2;

                } else if (autoStatus == 2) {
                    //开启自动回复
                    autoStatus = 1;
                }
            }
            if (autoStatus == 1) {
                face.autoChatUserNameList.add(to);
            } else if (autoStatus == 2) {
                face.autoChatUserNameList.remove(to);
            }
            status.setAutoStatus(autoStatus);
            status.setName(to);
            int i = statusMapper.insertOrUpdateSelectiveForSqlite(status);

            if (i == 0) {
                return;
            }
            short finalAutoStatus = autoStatus;
            SwingUtilities.invokeLater(() -> {
                if (finalAutoStatus == 1) {
                    autoReplyLabel.setIcon(autoReplyActiveIcon);
                } else if (finalAutoStatus == 2) {
                    autoReplyLabel.setIcon(autoReplyNormalIcon);
                }
            });

        });
    }

    /**
     * 修改联系人的防撤回状态
     */
    private void changeUndoStatus() {

        ExecutorServiceUtil.getGlobalExecutorService().submit(() -> {
            Short preventStatus = 0;
            boolean isGroup = roomId.startsWith("@@");

            String to = ContactsTools.getContactDisplayNameByUserName(roomId);
            IMsgHandlerFaceImpl face = SpringContextHolder.getBean(IMsgHandlerFaceImpl.class);
            StatusMapper statusMapper = SpringContextHolder.getBean(StatusMapper.class);
            Status status = statusMapper.selectByPrimaryKey(to);
            if (isGroup) {
                //群：白名单模式，null→1(开启)，1→2(关闭)，2→1(开启)
                if (status == null || status.getUndoStatus() == null || status.getUndoStatus() == 2) {
                    preventStatus = 1;
                } else {
                    preventStatus = 2;
                }
            } else {
                //个人：黑名单模式，null→2(关闭)，1→2(关闭)，2→1(开启)
                if (status == null || status.getUndoStatus() == null || status.getUndoStatus() == 1) {
                    preventStatus = 2;
                } else {
                    preventStatus = 1;
                }
            }
            if (preventStatus == 1) {
                if (isGroup) {
                    face.preventUndoMsgUserName.add(to);
                } else {
                    face.nonPreventUndoMsgUserName.remove(to);
                }
            } else if (preventStatus == 2) {
                if (isGroup) {
                    face.preventUndoMsgUserName.remove(to);
                } else {
                    face.nonPreventUndoMsgUserName.add(to);
                }
            }
            if (status == null) {
                status = new Status();
            }
            status.setUndoStatus(preventStatus);
            status.setName(to);
            int i = statusMapper.insertOrUpdateSelectiveForSqlite(status);

            if (i == 0) {
                return;
            }
            Short finalPreventStatus = preventStatus;
            SwingUtilities.invokeLater(() -> {
                if (finalPreventStatus == 2) {
                    preventUndoLabel.setIcon(preventUndoNormalIcon);
                } else if (finalPreventStatus == 1) {
                    preventUndoLabel.setIcon(preventUndoActiveIcon);
                }
            });
        });
    }


    /**
     * 获取当前用户的撤回状态、自动回复状态
     */
    public void setUndoAndAutoLabel() {
        ExecutorServiceUtil.getGlobalExecutorService().submit(new Runnable() {
            @Override
            public void run() {
                String to = ContactsTools.getContactDisplayNameByUserName(roomId);
                boolean isGroup = roomId.startsWith("@@");
                StatusMapper statusMapper = SpringContextHolder.getBean(StatusMapper.class);
                Status finalStatus = statusMapper.selectByPrimaryKey(to);
                SwingUtilities.invokeLater(() -> {
                    boolean preventActive;
                    if (isGroup) {
                        //群：白名单，仅显式开启(1)才激活
                        preventActive = finalStatus != null && finalStatus.getUndoStatus() != null && finalStatus.getUndoStatus() == 1;
                    } else {
                        //个人：黑名单，仅显式关闭(2)才不激活
                        preventActive = !(finalStatus != null && finalStatus.getUndoStatus() != null && finalStatus.getUndoStatus() == 2);
                    }
                    preventUndoLabel.setIcon(preventActive ? preventUndoActiveIcon : preventUndoNormalIcon);

                    if (finalStatus == null || finalStatus.getAutoStatus() == null || finalStatus.getAutoStatus() == 2) {
                        autoReplyLabel.setIcon(autoReplyNormalIcon);
                    } else {
                        autoReplyLabel.setIcon(autoReplyActiveIcon);
                    }
                });
            }
        });

    }

}
