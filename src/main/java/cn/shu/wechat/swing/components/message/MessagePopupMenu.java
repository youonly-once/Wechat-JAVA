package cn.shu.wechat.swing.components.message;

import cn.shu.wechat.api.MessageTools;
import cn.shu.wechat.constant.WxRespConstant;
import cn.shu.wechat.dto.response.msg.send.WebWXSendMsgResponse;
import cn.shu.wechat.entity.Message;
import cn.shu.wechat.entity.subtype.*;
import cn.shu.wechat.entity.subtype.app.AppMessage;
import cn.shu.wechat.mapper.MessageMapper;
import cn.shu.wechat.swing.components.Colors;
import cn.shu.wechat.swing.components.RCMenuItemUI;
import cn.shu.wechat.swing.components.SizeAutoAdjustTextArea;
import cn.shu.wechat.swing.frames.ForwardMsgDialog;
import cn.shu.wechat.swing.frames.MainFrame;
import cn.shu.wechat.utils.*;
import com.alibaba.fastjson.JSON;
import lombok.Setter;
import lombok.extern.log4j.Log4j2;
import org.apache.commons.lang3.StringUtils;
import org.apache.commons.lang3.ThreadUtils;

import javax.swing.*;
import javax.swing.border.LineBorder;
import java.awt.*;
import java.awt.event.ActionEvent;
import java.io.IOException;
import java.lang.ref.WeakReference;
import java.util.concurrent.locks.LockSupport;

/**
 * Created by 舒新胜 on 2017/6/5.
 */
@Log4j2
public class MessagePopupMenu extends JPopupMenu {
    private WxRespConstant.WXReceiveMsgCodeEnum messageType;
    private final JMenuItem showPathItem = new JMenuItem("文件夹");
    private final JMenuItem revokeItem = new JMenuItem("撤回");
    private final JMenuItem asrItem = new JMenuItem("转文字");
    /**
     * 语音转文字处理回调：参数为消息对象与触发菜单的组件
     */
    @Setter
    private java.util.function.BiConsumer<VoiceMessage, Component> asrHandler;
    private WeakReference<Component> lastInvokerRef = new WeakReference<>(null);
    private WeakReference<Message> msg = new WeakReference<>(null);

    public MessagePopupMenu() {
        initMenuItem();
    }

    private void initMenuItem() {
        JMenuItem copy = new JMenuItem("复制");
        JMenuItem delItem = new JMenuItem("删除");
        JMenuItem pause = new JMenuItem("启动/暂停");
        JMenuItem forwardItem = new JMenuItem("转发");

        copy.setUI(new RCMenuItemUI());
        copy.addActionListener(new AbstractAction() {
            @Override
            public void actionPerformed(ActionEvent e) {

                switch (messageType) {
                    case MSGTYPE_TEXT: {
                        SizeAutoAdjustTextArea textArea = (SizeAutoAdjustTextArea) getInvoker();
                        String text = textArea.getSelectedText() == null ? textArea.getText() : textArea.getSelectedText();
                        if (text != null) {
                            ClipboardUtil.copyString(text);
                        }
                        break;
                    }
                    case MSGTYPE_VIDEO, MSGTYPE_IMAGE, MSGTYPE_EMOTICON, MSGTYPE_VOICE, MSGTYPE_APP: {
                        String filePath;
                        if (msg.get() != null) {
                            filePath = switch (msg.get()) {
                                case VideoMessage v -> v.getFilePath();
                                case EmoticonMessage v -> v.getFilePath();
                                case ImageMessage v -> v.getFilePath();
                                case VoiceMessage v -> v.getFilePath();
                                case AppMessage v -> v.getFilePath();
                                // 必须覆盖所有可能的情况，或提供 default
                                default -> null;
                            };
                            if (filePath != null) {
                                ExecutorServiceUtil.getGlobalExecutorService().submit(() -> {
                                    ClipboardUtil.copyFile(filePath);
                                });
                            }
                        } else {
                            filePath = null;
                        }

                        break;
                    }
                    default:
                        break;
                }

            }
        });

        pause.setUI(new RCMenuItemUI());
        pause.addActionListener(new AbstractAction() {
            @Override
            public void actionPerformed(ActionEvent e) {

                switch (messageType) {
                    case MSGTYPE_APP: {

                        break;
                    }
                    default:
                }
                Message item = msg.get();
                if (item != null) {
                  String filePath = switch (msg.get()) {
                        case VideoMessage v -> v.getFilePath();
                      case EmoticonMessage v -> v.getFilePath();
                      case ImageMessage v -> v.getFilePath();
                      case VoiceMessage v -> v.getFilePath();
                        case AppMessage v -> v.getFilePath();
                        // 必须覆盖所有可能的情况，或提供 default
                        default -> null;
                    };

                    if (MessageTools.getMapPasue().containsKey(filePath)){
                        if (MessageTools.getMapPasue().get(filePath)){
                            MessageTools.getMapPasue().put(filePath, false);
                            Thread threadById = ThreadUtils.findThreadById(item.getThreadId());
                            if (threadById != null) {
                                LockSupport.unpark(threadById);
                            }
                            //pause.setText("暂停");
                        }else{
                            MessageTools.getMapPasue().put(filePath, true);
                            //pause.setText("启动");
                        }
                    }else{
                        MessageTools.getMapPasue().put(filePath, true);
                        // pause.setText("启动");
                    }
                }
            }
        });
        delItem.setUI(new RCMenuItemUI());
        delItem.addActionListener(new AbstractAction() {
            @Override
            public void actionPerformed(ActionEvent e) {
                Object obj = null;
                switch (messageType) {
                    case MSGTYPE_TEXT: {

                        break;
                    }
                    case MSGTYPE_VIDEO: {

                        break;
                    }
                    case MSGTYPE_EMOTICON:
                    case MSGTYPE_IMAGE: {

                        break;
                    }
                    case MSGTYPE_APP: {

                        break;
                    }
                    default:
                }
                ChatUtil.deleteMessage(msg.get());
            }
        });

        forwardItem.setUI(new RCMenuItemUI());
        forwardItem.addActionListener(new AbstractAction() {
            @Override
            public void actionPerformed(ActionEvent e) {

                switch (messageType) {
                    case MSGTYPE_TEXT: {

                        break;
                    }
                    case MSGTYPE_VIDEO: {

                        break;
                    }

                    case MSGTYPE_EMOTICON:
                    case MSGTYPE_VOICE:
                    case MSGTYPE_IMAGE: {

                        break;
                    }
                    case MSGTYPE_APP: {

                        break;
                    }
                    default:
                }

                ForwardMsgDialog dialog = new ForwardMsgDialog(MainFrame.getContext(), true, msg.get());
                dialog.setVisible(true);
            }
        });
        revokeItem.setUI(new RCMenuItemUI());
        revokeItem.addActionListener(new AbstractAction() {
            @Override
            public void actionPerformed(ActionEvent e) {
                Object obj = null;
                switch (messageType) {
                    case MSGTYPE_TEXT: {

                        break;
                    }
                    case MSGTYPE_EMOTICON:
                    case MSGTYPE_IMAGE: {

                        break;
                    }
                    case MSGTYPE_APP:
                    case MSGTYPE_VOICE: {

                        break;
                    }
                    case MSGTYPE_VIDEO: {

                        break;
                    }
                    default:
                }

                final String messageId = msg.get().getId();
                if (!StringUtils.isEmpty(messageId)) {
                    ExecutorServiceUtil.getGlobalExecutorService().execute(() -> {
                        MessageMapper bean = SpringContextHolder.getBean(MessageMapper.class);
                        Message message = bean.selectByPrimaryKey(messageId);
                        String response = message.getResponse();
                        WebWXSendMsgResponse wxSendMsgResponse = JSON.parseObject(response, WebWXSendMsgResponse.class);
                        if (wxSendMsgResponse != null && wxSendMsgResponse.getBaseResponse().getRet() == 0) {
                            try {
                                boolean b = MessageTools.sendRevokeMsgByUserId(message.getToUsername(), wxSendMsgResponse.getLocalID(), wxSendMsgResponse.getMsgID());
                            } catch (IOException | InterruptedException ex) {
                                log.error(ex.getMessage());
                            }
                        }
                    });

                }
            }
        });
        showPathItem.setUI(new RCMenuItemUI());
        showPathItem.addActionListener(new AbstractAction() {
            @Override
            public void actionPerformed(ActionEvent e) {
                String filePath = null;
                if (msg.get() != null) {
                    filePath = switch (msg.get()) {
                        case VideoMessage v -> v.getFilePath();
                        case EmoticonMessage v -> v.getFilePath();
                        case ImageMessage v -> v.getFilePath();
                        case VoiceMessage v -> v.getFilePath();
                        case AppMessage v -> v.getFilePath();
                        // 必须覆盖所有可能的情况，或提供 default
                        default -> null;
                    };
                } else {
                    filePath = null;
                }
                if (StringUtils.isNotEmpty(filePath)) {
                    String finalFilePath = filePath;
                    ExecutorServiceUtil.getGlobalExecutorService().submit(() -> FileUtil.showAtExplorer(finalFilePath));
                }


            }
        });

        asrItem.setUI(new RCMenuItemUI());
        asrItem.addActionListener(new AbstractAction() {
            @Override
            public void actionPerformed(ActionEvent e) {
                VoiceMessage item = (VoiceMessage)msg.get();
                if (item != null && asrHandler != null) {
                    asrHandler.accept(item, getInvoker());
                }
            }
        });

        this.add(copy);
        this.add(pause);
        this.add(delItem);
        this.add(revokeItem);
        this.add(forwardItem);
        this.add(showPathItem);
        setBorder(new LineBorder(Colors.SCROLL_BAR_TRACK_LIGHT));
        setBackground(Colors.FONT_WHITE);
    }

    @Override
    public void show(Component invoker, int x, int y) {
        throw new RuntimeException("此方法不会弹出菜单，请调用 show(Component invoker, int x, int y, int messageType) ");
        //super.show(invoker, x, y);
    }

    public void show(Component invoker, int x, int y,Message msg) {

        this.messageType = WxRespConstant.WXReceiveMsgCodeEnum.getByCode(msg.getMsgType());
        switch (this.messageType) {
            case MSGTYPE_TEXT:
                remove(showPathItem);
                break;
            default:
                add(showPathItem);

        }
        if (msg.getMsgType()<0){
            remove(revokeItem);
        }else{
            add(revokeItem);
        }
        // 仅语音消息显示“转文字”
        remove(asrItem);
        if (WxRespConstant.WXReceiveMsgCodeEnum.MSGTYPE_VOICE == this.messageType) {
            add(asrItem, Math.min(1, getComponentCount()));
        }
        this.msg = new WeakReference<>(msg);;
        lastInvokerRef = new WeakReference<>(invoker);
        super.show(invoker, x, y);
    }


    @Override
    public void setVisible(boolean b) {
        if (!b) {
            setInvoker(null);  // 手动解除引用
        }
        super.setVisible(b);
    }

    @Override
    public Component getInvoker() {
        Component invoker = super.getInvoker();
        if (invoker == null) {
            return lastInvokerRef.get();
        }
        return invoker;
    }
}
