package cn.shu.wechat.entity;

import lombok.Data;

/**
 * 微信登录会话快照，用于下次启动时免扫码恢复登录态。
 * 仅在本地 sqlite 的 login_session 表中保留最近一次会话。
 */
@Data
public class LoginSession {

    /** 会话状态：有效，可尝试自动登录 */
    public static final String STATUS_ACTIVE = "ACTIVE";
    /** 会话状态：已失效，需重新扫码 */
    public static final String STATUS_EXPIRED = "EXPIRED";
    private String account;
    private String uin;
    private String uuid;
    private String skey;
    private String wxsid;
    private String wxuin;
    private String passTicket;

    /**
     * 本地生成的设备标识，复用旧值可让服务端认为仍是同一设备
     */
    private String deviceId;

    /**
     * 登录后确定的接口域名基址（wx.qq.com / wx2.qq.com 等）
     */
    private String baseUrl;
    private String fileUrl;
    private String syncUrl;

    /**
     * 同步键对象 JSON，用于恢复后继续拉取离线消息
     */
    private String syncKey;
    private String syncCheckKey;

    /**
     * Cookie 列表 JSON（name/value/domain/path），恢复登录态必需
     */
    private String cookies;

    /**
     * 本次会话登录成功的时间戳（毫秒）
     */
    private Long loginTime;
    private Long updateTime;

    private String status;
}