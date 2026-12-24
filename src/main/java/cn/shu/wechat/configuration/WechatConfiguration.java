package cn.shu.wechat.configuration;

import cn.shu.wechat.constant.OsNameEnum;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Configuration;

import java.util.Arrays;
import java.util.List;

@Configuration
@ConfigurationProperties(prefix = "wechat")
public class WechatConfiguration {
    private String userAgent;
    private List<String> specialUser ;
    private String appVersion;
    private String basePath;
    private String autoChatPrefix;
    private String autoChatSuffix;
    private String bigModelUni;
    private String bigModelDual;
    /**
     * 是否模糊头像
     */
    private Boolean fuzzUpAvatar;
    /**
     * 是否开启自动登录：启动时优先复用上次保存的登录会话，免扫码
     */
    private Boolean autoLogin = true;
    private static WechatConfiguration instance;

    public WechatConfiguration() {
        instance = this;
    }

    public static WechatConfiguration getInstance(){
        return instance;
    }
    public String getLoginTitle() {
        return loginTitle;
    }

    public void setLoginTitle(String loginTitle) {
        this.loginTitle = loginTitle;
    }

    public String getBigModelUni() {
        return bigModelUni;
    }

    public void setBigModelUni(String bigModelUni) {
        this.bigModelUni = bigModelUni;
    }

    public String getBigModelDual() {
        return bigModelDual;
    }

    public void setBigModelDual(String bigModelDual) {
        this.bigModelDual = bigModelDual;
    }

    private String loginTitle;
    public String getAppVersion() {
        return appVersion;
    }

    public void setAppVersion(String appVersion) {
        this.appVersion = appVersion;
    }

    public String getBasePath() {
        return basePath;
    }

    public void setBasePath(String basePath) {
        this.basePath = basePath;
    }

    public String getAutoChatPrefix() {
        return autoChatPrefix;
    }

    public void setAutoChatPrefix(String autoChatPrefix) {
        this.autoChatPrefix = autoChatPrefix;
    }

    public String getAutoChatSuffix() {
        return autoChatSuffix;
    }

    public void setAutoChatSuffix(String autoChatSuffix) {
        this.autoChatSuffix = autoChatSuffix;
    }

    /**
     * 获取系统平台
     *
     * @author ShuXinSheng
     * @date 2017年4月8日 下午10:27:53
     */
    public static OsNameEnum getOsNameEnum() {
        String os = System.getProperty("os.name").toUpperCase();
        if (os.contains(OsNameEnum.DARWIN.toString())) {
            return OsNameEnum.DARWIN;
        } else if (os.contains(OsNameEnum.WINDOWS.toString())) {
            return OsNameEnum.WINDOWS;
        } else if (os.contains(OsNameEnum.LINUX.toString())) {
            return OsNameEnum.LINUX;
        } else if (os.contains(OsNameEnum.MAC.toString())) {
            return OsNameEnum.MAC;
        }
        return OsNameEnum.OTHER;
    }

    public String getUserAgent() {
        return userAgent;
    }

    public void setUserAgent(String userAgent) {
        this.userAgent = userAgent;
    }

    public List<String> getSpecialUser() {
        return specialUser;
    }

    public void setSpecialUser(String specialUser) {
        String[] split = specialUser.split(",");
        this.specialUser = Arrays.asList(split);
    }

    public Boolean getFuzzUpAvatar() {
        return fuzzUpAvatar;
    }

    public void setFuzzUpAvatar(Boolean fuzzUpAvatar) {
        this.fuzzUpAvatar = fuzzUpAvatar;
    }

    /**
     * 未配置时默认开启自动登录
     */
    public boolean isAutoLogin() {
        return autoLogin == null || autoLogin;
    }

    public void setAutoLogin(Boolean autoLogin) {
        this.autoLogin = autoLogin;
    }
}
