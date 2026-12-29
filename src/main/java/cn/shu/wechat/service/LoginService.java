package cn.shu.wechat.service;

import cn.shu.wechat.dto.response.WxCreateRoomResp;
import cn.shu.wechat.dto.response.wxinit.WxInitResponse;
import cn.shu.wechat.entity.Contacts;
import cn.shu.wechat.entity.LoginSession;
import cn.shu.wechat.exception.WebWXException;
import com.alibaba.fastjson.JSONArray;

import java.awt.image.BufferedImage;
import java.io.IOException;
import java.util.List;
import java.util.Set;

/**
 * 登陆服务接口
 *
 * @author SXS
 * @version 1.1
 * @date 创建时间：2017年5月13日 上午12:07:21
 */
public interface LoginService {


    void doNoScanLogin(String uin) throws Exception;

    /**
     * 获取UUID
     *
     * @return
     * @author SXS
     * @date 2017年5月13日 上午12:21:40
     */
    String getUuid() throws IOException, InterruptedException, WebWXException;

    /**
     * 下周登录二维码图片
     *
     * @param qrPath 二维码图片保存路径
     * @author SXS
     * @date 2017年5月13日 上午12:13:51
     */
    void getQR(String qrPath) throws IOException, InterruptedException ;


    /**
     * 登录二维码图片
     *
     * @author SXS
     * @date 2017年5月13日 上午12:13:51
     */
    BufferedImage getQR() throws IOException, InterruptedException;

    /**
     * 登陆
     *
     * @return {@code true} 获取成功 {@code false} 获取失败
     * @author SXS
     * @date 2017年5月13日 上午12:14:07
     */
    boolean preLogin(LoginCallBack loginCallBack) throws Exception;
    interface LoginCallBack{
        void CallBack(String loginInfo);
        void avatar(String avatarBase64);

        void refreshCode();
    }

    /**
     * 使用上次保存的登录会话恢复登录态（免扫码）
     *
     * @param session 数据库中保存的会话
     * @return 初始化结果，BaseResponse.Ret 为 0 表示恢复成功
     * @throws WebWXException 服务端拒绝该会话时抛出
     */
    WxInitResponse restoreLogin(LoginSession session) throws Exception;

    /**
     * web初始化
     *
     * @author SXS
     * @date 2017年5月13日 上午12:14:13
     */
    WxInitResponse webWxInit() throws IOException, InterruptedException;

    /**
     * 微信状态通知
     *
     * @author SXS
     * @date 2017年5月13日 上午12:14:24
     */
    void wxStatusNotify();

    /**
     * 接收消息
     *
     * @author SXS
     * @date 2017年5月13日 上午12:14:37
     */
    void startReceiving();

    /**
     * 获取微信联系人
     *
     * @author SXS
     * @date 2017年5月13日 下午2:26:18
     */
    void webWxGetContact() throws IOException, InterruptedException;

    /**
     * 自动登录时从本地缓存加载联系人（含群成员），不调用微信接口
     *
     * @return 加载到的联系人数量，为0表示无可用缓存
     */
    int loadCachedContacts();

    /**
     * 扫码登录后清空本地联系人缓存，后续同步只做插入/更新
     */

    void resetContactCache(String account);

    boolean WebWxBatchGetContact(Set<String> groupName) throws IOException, InterruptedException;

    /**
     * 批量获取群成员信息
     *
     * @date 2017年6月22日 下午11:24:35
     */
    void WebWxBatchGetContact() throws IOException, InterruptedException;


    /**
     * 创建群聊
     * @param contacts 联系人列表
     * @return
     */
    WxCreateRoomResp webWxCreateRoom(List<Contacts> contacts) throws IOException, Exception;
    /**
     * 获取群成员信息
     * @param groupName 群名
     */
    void WebWxBatchGetContact(String groupName) throws IOException, InterruptedException;

    /**
     * 批量获取群成员详细信息
     * 和上个方法的区别在于这个方法可以获取群成员的性别、省市等信息
     * 一次只能获取50个，群成员是好友的可以不用获取
     *
     * @param group 群对象
     * @return 群成员数组
     * @date 2017年6月22日 下午11:24:35
     */
    JSONArray WebWxBatchGetContactGroupMemberDetail(Contacts group);

}
