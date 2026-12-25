package cn.shu.wechat.service.impl;

import cn.shu.wechat.api.ContactsTools;
import cn.shu.wechat.constant.StorageLoginInfoEnum;
import cn.shu.wechat.constant.WxReqParamsConstant;
import cn.shu.wechat.constant.WxRespConstant;
import cn.shu.wechat.constant.WxURLEnum;
import cn.shu.wechat.core.Core;
import cn.shu.wechat.core.LoginResultData;
import cn.shu.wechat.core.MsgCenter;
import cn.shu.wechat.core.MsgDedupCache;
import cn.shu.wechat.dto.request.*;
import cn.shu.wechat.dto.response.SyncCheckResp;
import cn.shu.wechat.dto.response.WxCreateRoomResp;
import cn.shu.wechat.dto.response.sync.AddMsgList;
import cn.shu.wechat.dto.response.sync.SyncCheckKey;
import cn.shu.wechat.dto.response.sync.SyncKey;
import cn.shu.wechat.dto.response.sync.WebWxSyncResp;
import cn.shu.wechat.dto.response.wxinit.WxInitResponse;
import cn.shu.wechat.entity.Contacts;
import cn.shu.wechat.entity.LoginSession;
import cn.shu.wechat.exception.WebWXException;
import cn.shu.wechat.repository.ContactRepository;
import cn.shu.wechat.repository.LoginSessionRepository;
import cn.shu.wechat.service.LoginService;
import cn.shu.wechat.utils.*;
import com.alibaba.fastjson.JSON;
import com.alibaba.fastjson.JSONArray;
import com.alibaba.fastjson.JSONObject;
import com.alibaba.fastjson.TypeReference;
import jakarta.annotation.Resource;
import lombok.extern.log4j.Log4j2;
import org.apache.commons.compress.utils.Sets;
import org.apache.commons.lang3.StringUtils;
import org.springframework.stereotype.Component;
import org.w3c.dom.Document;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.net.http.HttpResponse;
import java.nio.file.Path;
import java.util.*;
import java.util.Map.Entry;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicLong;
import java.util.regex.Matcher;
import java.util.stream.Collectors;

/**
 * 登陆服务实现类
 *
 * @author SXS
 * @version 1.1
 * @date 创建时间：2017年5月13日 上午12:09:35
 */
@Log4j2
@Component
public class LoginServiceImpl implements LoginService {


    @Resource
    private MsgCenter msgCenter;

    @Resource
    private MsgDedupCache msgDedupCache;

    @Resource
    private LoginSessionRepository loginSessionRepository;

    @Resource
    private ContactRepository contactRepository;

    /**
     * 1205限流冷却时长（毫秒）：30分钟
     */
    private static final long BATCH_GET_CONTACT_COOLDOWN_MS = 1000L * 60 * 30;

    /**
     * 1205限流冷却截止时间戳（毫秒），0表示未处于冷却期
     */
    private final AtomicLong batchGetContactBlockedUntil = new AtomicLong(0L);

    public static <T> List<List<T>> splitIntoGroups(List<T> input, int groupSize) {
        List<List<T>> result = new ArrayList<>();
        for (int i = 0; i < input.size(); i += groupSize) {
            result.add(input.subList(i, Math.min(i + groupSize, input.size())));
        }
        return result;
    }

    /**
     * 检查登陆状态
     *
     * @param result 二维码扫描状态
     * @return 状态码
     */
    public WxRespConstant.CheckLoginResultCodeEnum checkQRCodeScanStatus(String result) throws Exception {
        String regEx = "window.code=(\\d+)";
        Matcher matcher = EmojiUtil.getMatcher(regEx, result);
        if (matcher.find()) {
            return WxRespConstant.CheckLoginResultCodeEnum.getByCode(Integer.parseInt(matcher.group(1)));
        } else {
            throw new Exception("获取扫描状态失败！");
        }
    }

    /**
     * 处理登陆信息
     *
     * @param loginContent
     * @author SXS
     * @date 2017年4月9日 下午12:16:26
     */
    private String processQRScanInfo(String loginContent) throws Exception {
        //返回数据格式
        // window.code = 200;
        // window.redirect_uri = "https://wx2.qq.com/cgi-bin/mmwebwx-bin/webwxnewloginpage?ticket=A8XCLb3mURiL7HSW-Hwoqd3b@qrticket_0&uuid=wdhd2iiUGQ==&lang=zh_CN&scan=1685067009";

        String regEx = "window.redirect_uri=\"(\\S+)\";";
        Matcher matcher = EmojiUtil.getMatcher(regEx, loginContent);
        if (matcher.find()) {
            String originalUrl = matcher.group(1);
            String url = originalUrl.substring(0, originalUrl.lastIndexOf('/'));
            //获取主机名：https://wx2.qq.com/cgi-bin/mmwebwx-bin
            Core.getLoginResultData().setUrl(url);
            Map<String, List<String>> possibleUrlMap = this.getPossibleUrlMap();
            Iterator<Entry<String, List<String>>> iterator = possibleUrlMap.entrySet().iterator();
            Entry<String, List<String>> entry;
            String fileUrl;
            String syncUrl;
            while (iterator.hasNext()) {
                entry = iterator.next();
                String indexUrl = entry.getKey();
                fileUrl = "https://" + entry.getValue().get(0) + "/cgi-bin/mmwebwx-bin";
                syncUrl = "https://" + entry.getValue().get(1) + "/cgi-bin/mmwebwx-bin";
                if (Core.getLoginResultData().getUrl().contains(indexUrl)) {
                    Core.getLoginResultData().setFileUrl(fileUrl);
                    Core.getLoginResultData().setSyncUrl(syncUrl);
                    break;
                }
            }
            if (Core.getLoginResultData().getFileUrl() == null
                    && Core.getLoginResultData().getSyncUrl() == null) {
                Core.getLoginResultData().setFileUrl(url);
                Core.getLoginResultData().setSyncUrl(url);
            }
            Core.getLoginResultData().setDeviceId("e" + String.valueOf(new Random().nextLong()).substring(1, 16)); // 生成15位随机数
            Core.getLoginResultData().setBaseRequest(new BaseRequest());
            Core.getLoginResultData().getBaseRequest().setDeviceId(Core.getLoginResultData().getDeviceId());
            return originalUrl;
        }
        throw new Exception("获取登录地址失败！");
    }

    /**
     * @param callBack
     * @return
     * @throws Exception
     */
    @Override
    public boolean preLogin(LoginCallBack callBack) throws Exception {

        boolean isLogin = false;

        while1:
        while (!isLogin) {
            // 组装参数和URL
            HashMap<String, String> params = new HashMap<>();
            params.put(WxReqParamsConstant.LoginParaEnum.LOGIN_ICON.para(), WxReqParamsConstant.LoginParaEnum.LOGIN_ICON.value());
            params.put(WxReqParamsConstant.LoginParaEnum.UUID.para(), Core.getUuid());
            params.put(WxReqParamsConstant.LoginParaEnum.TIP.para(), WxReqParamsConstant.LoginParaEnum.TIP.value());

            long millis = System.currentTimeMillis();
            params.put(WxReqParamsConstant.LoginParaEnum.R.para(), String.valueOf(millis / 1579L));
            params.put(WxReqParamsConstant.LoginParaEnum.LINE.para(), String.valueOf(millis));

            try {
                String result = HttpUtil.doGet(WxURLEnum.LOGIN_URL.getUrl(), params, null, true, HttpResponse.BodyHandlers.ofString());
                WxRespConstant.CheckLoginResultCodeEnum codeEnum = checkQRCodeScanStatus(result);
                switch (codeEnum) {

                    case SUCCESS: {
                        String redirectUrl = processQRScanInfo(result);
                        doLogin(redirectUrl);
                        isLogin = true;
                        callBack.CallBack(codeEnum.getMsg());
                        break while1;
                    }
                    case CANCEL:
                    case WAIT_CONFIRM:
                        //返回数据格式
                        //  * window.code = 201;
                        //  * window.userAvatar = '头像数据';
                        log.info(codeEnum.getMsg());
                        String avatar = getUserAvatar(result);
                        callBack.avatar(avatar);
                        callBack.CallBack(codeEnum.getMsg());
                        break;
                    case WAIT_SCAN: {
                        log.info(codeEnum.getMsg());
                        //TODO 刷新二维码
                        callBack.refreshCode();
                        break;
                    }
                    case NONE: {
                        log.info(codeEnum.getMsg());
                        break;
                    }

                }

            } catch (Exception e) {
                //callBack.refreshCode();
                log.error("微信登陆异常：{}", e.getMessage());
                SleepUtils.sleep(1000);
            }
            SleepUtils.sleep(100);
        }
        return isLogin;
    }

    /**
     * 登录
     *
     * @param redirectUrl
     */
    public void doLogin(String redirectUrl) throws Exception {
        try {
//            String url = redirectUrl + "&fun=new&version=v2&mod=desktop&lang=zh_CN";
//            Map<String, String> header = new HashMap<>();
//            //UOS header
//            header.put("client-version", "2.0.0");
//            header.put("extspam", "Go8FCIkFEokFCggwMDAwMDAwMRAGGvAESySibk50w5Wb3uTl2c2h64jVVrV7gNs06GFlWplHQbY/5FfiO++1yH4ykCyNPWKXmco+wfQzK5R98D3so7rJ5LmGFvBLjGceleySrc3SOf2Pc1gVehzJgODeS0lDL3/I/0S2SSE98YgKleq6Uqx6ndTy9yaL9qFxJL7eiA/R3SEfTaW1SBoSITIu+EEkXff+Pv8NHOk7N57rcGk1w0ZzRrQDkXTOXFN2iHYIzAAZPIOY45Lsh+A4slpgnDiaOvRtlQYCt97nmPLuTipOJ8Qc5pM7ZsOsAPPrCQL7nK0I7aPrFDF0q4ziUUKettzW8MrAaiVfmbD1/VkmLNVqqZVvBCtRblXb5FHmtS8FxnqCzYP4WFvz3T0TcrOqwLX1M/DQvcHaGGw0B0y4bZMs7lVScGBFxMj3vbFi2SRKbKhaitxHfYHAOAa0X7/MSS0RNAjdwoyGHeOepXOKY+h3iHeqCvgOH6LOifdHf/1aaZNwSkGotYnYScW8Yx63LnSwba7+hESrtPa/huRmB9KWvMCKbDThL/nne14hnL277EDCSocPu3rOSYjuB9gKSOdVmWsj9Dxb/iZIe+S6AiG29Esm+/eUacSba0k8wn5HhHg9d4tIcixrxveflc8vi2/wNQGVFNsGO6tB5WF0xf/plngOvQ1/ivGV/C1Qpdhzznh0ExAVJ6dwzNg7qIEBaw+BzTJTUuRcPk92Sn6QDn2Pu3mpONaEumacjW4w6ipPnPw+g2TfywJjeEcpSZaP4Q3YV5HG8D6UjWA4GSkBKculWpdCMadx0usMomsSS/74QgpYqcPkmamB4nVv1JxczYITIqItIKjD35IGKAUwAA==");
//
//            HttpEntity entity = HttpUtil.doGet(url, null, false, header);
            //结果格式：
            //<error>
            // <ret>0</ret>
            // <message></message>
            // <skey>@crypt_acc90d00_30f16e0f14fbf5bb094e7542866de58c</skey>
            // <wxsid>9fP/G/y4Ggnr4G2v</wxsid>
            // <wxuin>2955965517</wxuin>
            // <pass_ticket>KHZtdahInDUwtz486wGnaLKVAWJoVDZ6cxNJWs5KfWQ0qUW7F%2Ffqf1JebBG77B98</pass_ticket>
            // <isgrayscale>1</isgrayscale>
            // </error>
            String resultOfXml = HttpUtil.doGet(redirectUrl, null, null, false, HttpResponse.BodyHandlers.ofString());

            //如果登录被禁止时，则登录返回的message内容不为空，下面代码则判断登录内容是否为空，不为空则退出程序
            String msg = getLoginMessage(resultOfXml);
            if (!"".equals(msg)) {
                throw new Exception(msg);
            }
            //解析XML
            Document doc = XmlStreamUtil.xmlParser(resultOfXml);
            if (doc != null) {
                Core.getLoginResultData().getBaseRequest().setSKey(
                        doc.getElementsByTagName(StorageLoginInfoEnum.skey.getKey()).item(0).getFirstChild()
                                .getNodeValue());
                Core.getLoginResultData().getBaseRequest().setWxSid(
                        doc.getElementsByTagName(StorageLoginInfoEnum.wxsid.getKey()).item(0).getFirstChild()
                                .getNodeValue());
                Core.getLoginResultData().getBaseRequest().setWxUin(
                        doc.getElementsByTagName(StorageLoginInfoEnum.wxuin.getKey()).item(0).getFirstChild()
                                .getNodeValue());
                Core.getLoginResultData().setPassTicket(
                        doc.getElementsByTagName(StorageLoginInfoEnum.pass_ticket.getKey()).item(0).getFirstChild()
                                .getNodeValue());
            }
        } catch (Exception e) {
            throw new Exception(e.getMessage());
        }


    }

    @Override
    public WxInitResponse restoreLogin(LoginSession session) throws Exception {
        if (session == null || StringUtils.isBlank(session.getPassTicket())
                || StringUtils.isBlank(session.getBaseUrl())) {
            throw new WebWXException("登录会话数据不完整，无法恢复");
        }
        // 1. 还原登录态到内存
        LoginResultData loginResultData = new LoginResultData();
        loginResultData.setUrl(session.getBaseUrl());
        loginResultData.setFileUrl(session.getFileUrl());
        loginResultData.setSyncUrl(session.getSyncUrl());
        loginResultData.setDeviceId(session.getDeviceId());

        BaseRequest baseRequest = new BaseRequest();
        baseRequest.setSKey(session.getSkey());
        baseRequest.setWxSid(session.getWxsid());
        baseRequest.setWxUin(session.getWxuin());
        baseRequest.setDeviceId(session.getDeviceId());
        loginResultData.setBaseRequest(baseRequest);
        loginResultData.setPassTicket(session.getPassTicket());

        if (StringUtils.isNotBlank(session.getSyncKey())) {
            loginResultData.setSyncKeyObject(JSON.parseObject(session.getSyncKey(), SyncKey.class));
        }
        if (StringUtils.isNotBlank(session.getSyncCheckKey())) {
            loginResultData.setSyncCheckKey(JSON.parseObject(session.getSyncCheckKey(), SyncCheckKey.class));
        }
        Core.setLoginResultData(loginResultData);
        Core.setUuid(session.getUuid());

        // 2. 还原Cookie：init、发消息、上传文件都依赖登录时下发的Cookie
        if (StringUtils.isNotBlank(session.getCookies())) {
            HttpUtil.restoreCookies(JSON.parseObject(session.getCookies(),
                    new TypeReference<List<Map<String, String>>>() {
                    }));
        }

        // 3. 调用初始化接口，校验服务端是否仍认可该会话
        WxInitResponse wxInitResponse = webWxInit();
        if (wxInitResponse == null || wxInitResponse.getBaseResponse() == null) {
            throw new WebWXException("自动登录初始化返回为空");
        }
        if (wxInitResponse.getBaseResponse().getRet() != 0) {
            throw new WebWXException("自动登录初始化失败，ret=" + wxInitResponse.getBaseResponse().getRet());
        }
        log.info("已使用上次登录会话恢复登录态，账号：{}", Core.getNickName());
        return wxInitResponse;
    }

    /**
     * 登录
     *
     * @param =
     */
    //TODO 未实现
    @Override
    public void doNoScanLogin(String uin) throws Exception {

//            String url = redirectUrl + "&fun=new&version=v2&mod=desktop&lang=zh_CN";
//            Map<String, String> header = new HashMap<>();
//            //UOS header
//            header.put("client-version", "2.0.0");
//            header.put("extspam", "Go8FCIkFEokFCggwMDAwMDAwMRAGGvAESySibk50w5Wb3uTl2c2h64jVVrV7gNs06GFlWplHQbY/5FfiO++1yH4ykCyNPWKXmco+wfQzK5R98D3so7rJ5LmGFvBLjGceleySrc3SOf2Pc1gVehzJgODeS0lDL3/I/0S2SSE98YgKleq6Uqx6ndTy9yaL9qFxJL7eiA/R3SEfTaW1SBoSITIu+EEkXff+Pv8NHOk7N57rcGk1w0ZzRrQDkXTOXFN2iHYIzAAZPIOY45Lsh+A4slpgnDiaOvRtlQYCt97nmPLuTipOJ8Qc5pM7ZsOsAPPrCQL7nK0I7aPrFDF0q4ziUUKettzW8MrAaiVfmbD1/VkmLNVqqZVvBCtRblXb5FHmtS8FxnqCzYP4WFvz3T0TcrOqwLX1M/DQvcHaGGw0B0y4bZMs7lVScGBFxMj3vbFi2SRKbKhaitxHfYHAOAa0X7/MSS0RNAjdwoyGHeOepXOKY+h3iHeqCvgOH6LOifdHf/1aaZNwSkGotYnYScW8Yx63LnSwba7+hESrtPa/huRmB9KWvMCKbDThL/nne14hnL277EDCSocPu3rOSYjuB9gKSOdVmWsj9Dxb/iZIe+S6AiG29Esm+/eUacSba0k8wn5HhHg9d4tIcixrxveflc8vi2/wNQGVFNsGO6tB5WF0xf/plngOvQ1/ivGV/C1Qpdhzznh0ExAVJ6dwzNg7qIEBaw+BzTJTUuRcPk92Sn6QDn2Pu3mpONaEumacjW4w6ipPnPw+g2TfywJjeEcpSZaP4Q3YV5HG8D6UjWA4GSkBKculWpdCMadx0usMomsSS/74QgpYqcPkmamB4nVv1JxczYITIqItIKjD35IGKAUwAA==");
//
//            HttpEntity entity = HttpUtil.doGet(url, null, false, header);
        //结果格式：
        //<error>
        // <ret>0</ret>
        // <message></message>
        // <skey>@crypt_acc90d00_30f16e0f14fbf5bb094e7542866de58c</skey>
        // <wxsid>9fP/G/y4Ggnr4G2v</wxsid>
        // <wxuin>2955965517</wxuin>
        // <pass_ticket>KHZtdahInDUwtz486wGnaLKVAWJoVDZ6cxNJWs5KfWQ0qUW7F%2Ffqf1JebBG77B98</pass_ticket>
        // <isgrayscale>1</isgrayscale>
        // </error>
        String resultOfXml = HttpUtil.doGet("https://wx2.qq.com/cgi-bin/mmwebwx-bin/webwxpushloginurl?uin=" + uin, null, null, false, HttpResponse.BodyHandlers.ofString());

        //如果登录被禁止时，则登录返回的message内容不为空，下面代码则判断登录内容是否为空，不为空则退出程序
        String msg = getLoginMessage(resultOfXml);
        if (!"".equals(msg)) {
            throw new Exception(msg);
        }
        //解析XML
        Document doc = XmlStreamUtil.xmlParser(resultOfXml);
        if (doc != null) {
            Core.getLoginResultData().getBaseRequest().setSKey(
                    doc.getElementsByTagName(StorageLoginInfoEnum.skey.getKey()).item(0).getFirstChild()
                            .getNodeValue());
            Core.getLoginResultData().getBaseRequest().setWxSid(
                    doc.getElementsByTagName(StorageLoginInfoEnum.wxsid.getKey()).item(0).getFirstChild()
                            .getNodeValue());
            Core.getLoginResultData().getBaseRequest().setWxUin(
                    doc.getElementsByTagName(StorageLoginInfoEnum.wxuin.getKey()).item(0).getFirstChild()
                            .getNodeValue());
            Core.getLoginResultData().setPassTicket(
                    doc.getElementsByTagName(StorageLoginInfoEnum.pass_ticket.getKey()).item(0).getFirstChild()
                            .getNodeValue());
        }


    }

    @Override
    public String getUuid() throws IOException, InterruptedException, WebWXException {
        // 组装参数和URL
        HashMap<String, String> params = new HashMap<>();
        params.put(WxReqParamsConstant.UUIDParaEnum.APP_ID.para(), WxReqParamsConstant.UUIDParaEnum.APP_ID.value());
        params.put(WxReqParamsConstant.UUIDParaEnum.FUN.para(), WxReqParamsConstant.UUIDParaEnum.FUN.value());
        params.put(WxReqParamsConstant.UUIDParaEnum.LANG.para(), WxReqParamsConstant.UUIDParaEnum.LANG.value());
        params.put(WxReqParamsConstant.UUIDParaEnum.LINE.para(), String.valueOf(System.currentTimeMillis()));

        String result = HttpUtil.doGet(WxURLEnum.UUID_URL.getUrl(), params, null, true, HttpResponse.BodyHandlers.ofString());
        String regEx = "window.QRLogin.code = (\\d+); window.QRLogin.uuid = \"(\\S+?)\";";
        Matcher matcher = EmojiUtil.getMatcher(regEx, result);
        if (matcher.find()) {
            if (("200".equals(matcher.group(1)))) {
                Core.setUuid(matcher.group(2));
            } else {
                throw new WebWXException("get uuid return code {}" + matcher.group(1));
            }
        } else {
            throw new WebWXException("matcher not find.");
        }

        return Core.getUuid();
    }

    @Override
    public void getQR(String qrPath) throws IOException, InterruptedException {

        String qrUrl = WxURLEnum.QRCODE_URL.getUrl() + Core.getUuid();
        HttpUtil.doGet(qrUrl, null, null, true, HttpResponse.BodyHandlers.ofFile(Path.of(qrPath)));
        //二维码地址
        String qrUrl2 = WxURLEnum.cAPI_qrcode.getUrl() + Core.getUuid();

    }

    @Override
    public BufferedImage getQR() throws IOException, InterruptedException {
        String qrUrl = WxURLEnum.QRCODE_URL.getUrl() + Core.getUuid();

        return ImageIO.read(HttpUtil.doGet(qrUrl, null, null, true, HttpResponse.BodyHandlers.ofInputStream()));

    }

    @Override
    public WxInitResponse webWxInit() throws IOException, InterruptedException {
        Core.setLastNormalRetCodeTime(System.currentTimeMillis());
        // 组装请求URL和参数
        String url = String.format(WxURLEnum.INIT_URL.getUrl(),
                Core.getLoginResultData().getUrl(),
                System.currentTimeMillis() / 3158L,
                Core.getLoginResultData().getPassTicket());

        // 请求初始化接口
        WxInitReq wxInitReq = new WxInitReq();
        wxInitReq.setBaseRequest(Core.getLoginResultData().getBaseRequest());
        WxInitResponse wxInitResponse = HttpUtil.doPost(url, JSON.toJSONString(wxInitReq), HttpUtil.getJsonEntityBodyHandler(WxInitResponse.class));
        Contacts me = wxInitResponse.getUser();


        Core.getLoginResultData().setInviteStartCount(wxInitResponse.getInviteStartCount());
        Core.getLoginResultData().setSyncKeyObject(wxInitResponse.getSyncKey());


        Core.setUserName(me.getUsername());
        Core.setNickName(me.getNickname());
        Core.setUserSelf(me);
        ContactsTools.addContacts(me,false);

        return wxInitResponse;
    }

    @Override
    public void wxStatusNotify() {
        // 组装请求URL和参数
        String url = String.format(WxURLEnum.STATUS_NOTIFY_URL.getUrl(),
                Core.getLoginResultData().getUrl(),
                Core.getLoginResultData().getPassTicket());

        WxStatusNotifyReq wxStatusNotifyReq = new WxStatusNotifyReq();
        wxStatusNotifyReq.setBaseRequest(Core.getLoginResultData().getBaseRequest());
        wxStatusNotifyReq.setCode(3);
        wxStatusNotifyReq.setFromUserName(Core.getUserName());
        wxStatusNotifyReq.setToUserName(Core.getUserName());
        wxStatusNotifyReq.setClientMsgId(System.currentTimeMillis());
        String paramStr = JSON.toJSONString(wxStatusNotifyReq);

        try {
            HttpUtil.doPost(url, paramStr, HttpResponse.BodyHandlers.ofString());
        } catch (Exception e) {
            log.error("微信状态通知接口失败！", e);
        }

    }

    /**
     * 处理成功消息
     *
     * @param selector 类型
     */
    private void processSuccessMsg(String selector) throws Exception {
        // 最后收到正常报文时间
        Core.setLastNormalRetCodeTime(System.currentTimeMillis());
        //消息同步
        //JSONObject msgObj = webWxSync();
        WebWxSyncResp webWxSyncMsg = webWxSync();
        switch (WxRespConstant.SyncCheckSelectorEnum.getByCode(selector)) {
            case ENTER_OR_LEAVE_CHAT:
                webWxSync();
                break;
            case A:
            default:
                log.error("消息类型：{},{}", selector, webWxSyncMsg);
            case NORMAL:
            case MOD_CONTACT:
            case ADD_OR_DEL_CONTACT:
            case NEW_MSG:
                if (!webWxSyncMsg.getModContactList().isEmpty()) {
                    ExecutorServiceUtil.getGlobalExecutorService().execute(() -> {
                        msgCenter.handleModContact(webWxSyncMsg.getModContactList());
                    });
                }
                //新消息
                for (AddMsgList msg : webWxSyncMsg.getAddMsgList()) {
                    if (!msgDedupCache.tryMark(msg)) {
                        //log.warn("消息重复，已丢弃：msgId={}, from={}", msg.getMsgId(), msg.getFromUserName());
                        continue;
                    }
                    ExecutorServiceUtil.getGlobalExecutorService().execute(() -> {
                        msgCenter.handleNewMsg(msg);
                    });
                }

                for (Contacts contacts : webWxSyncMsg.getDelContactList()) {
                    log.info("联系人删除：{}", contacts);
                }

                break;


        }
    }

    @Override
    public void startReceiving() {
        Runnable runnable = () -> {
            //预加载历史 msgId，必须早于第一次同步，否则重启后重推的旧消息会被当成新消息
            msgDedupCache.preload();
            while (true) {
                try {

                    //检测是否有新消息
                    SyncCheckResp syncCheckResp = syncCheck();
                    WxRespConstant.SyncCheckRetCodeEnum syncCheckRetCodeEnum = WxRespConstant.SyncCheckRetCodeEnum.getByCode(syncCheckResp.getRetCode());
                    switch (syncCheckRetCodeEnum) {

                        case SUCCESS: {
                            processSuccessMsg(syncCheckResp.getSelector());
                            break;
                        }
                        case UNKOWN: {
                            log.info(syncCheckRetCodeEnum.getType());
                            continue;
                        }
                        case LOGIN_OUT:
                        case LOGIN_OTHERWHERE: {
                            log.warn(syncCheckRetCodeEnum.getType());
                            // 会话已失效，标记后下次启动直接走扫码登录
                            loginSessionRepository.markExpired();
                            //重启客户端
                            //WeChatStater.restartApplication();
                            break;
                        }
                        case TICKET_ERROR:
                        case PARAM_ERROR:
                        case NOT_LOGIN_WARN:
                        case LOGIN_ENV_ERROR:
                        case TOO_OFEN: {
                            log.error(syncCheckRetCodeEnum.getType());
                            if (syncCheckRetCodeEnum == WxRespConstant.SyncCheckRetCodeEnum.TICKET_ERROR
                                    || syncCheckRetCodeEnum == WxRespConstant.SyncCheckRetCodeEnum.NOT_LOGIN_WARN) {
                                loginSessionRepository.markExpired();
                            }
                            break;
                        }
                        default:
                            log.error("未知消息：{}", syncCheckResp);
                    }
                } catch (Exception e) {
                    log.error("消息同步错误：{}", e.getMessage(), e);
                    SleepUtils.sleep(1000);
                }

            }
        };
        ExecutorServiceUtil.getReceivingExecutorService().execute(runnable);
    }


    @Override
    public void webWxGetContact() throws IOException, InterruptedException {
        String url = String.format(WxURLEnum.WEB_WX_GET_CONTACT.getUrl(),
                Core.getLoginResultData().getUrl());

        JSONObject fullFriendsJsonList = HttpUtil.doPost(url, JSON.toJSONString(Core.getLoginResultData().getBaseRequest()), HttpUtil.getJsonEntityBodyHandler(JSONObject.class));
        // 查看seq是否为0，0表示好友列表已全部获取完毕，若大于0，则表示好友列表未获取完毕，当前的字节数（断点续传）
        long seq = 0;
        long currentTime = 0L;
        HashMap<String, String> params = new HashMap<>();
        if (fullFriendsJsonList.get("Seq") != null) {
            seq = fullFriendsJsonList.getLong("Seq");
            currentTime = System.currentTimeMillis();
        }
        JSONArray member = fullFriendsJsonList.getJSONArray(StorageLoginInfoEnum.MemberList.getKey());
        // 循环获取seq直到为0，即获取全部好友列表
        // ==0：好友获取完毕
        // >0：好友未获取完毕，此时seq为已获取的字节数
        while (seq > 0) {
            // 设置seq传参
            params.put("r", String.valueOf(currentTime));
            params.put("seq", String.valueOf(seq));

            fullFriendsJsonList = HttpUtil.doGet(url, params, null, false, HttpUtil.getJsonEntityBodyHandler(JSONObject.class));

            if (fullFriendsJsonList.get("Seq") != null) {
                seq = fullFriendsJsonList.getLong("Seq");
                currentTime = System.currentTimeMillis();
            }

            // 累加好友列表
            member.addAll(fullFriendsJsonList.getJSONArray(StorageLoginInfoEnum.MemberList.getKey()));
        }
        member.forEach(value -> {

            JSONObject o = (JSONObject) value;
            Contacts contacts = JSON.parseObject(JSON.toJSONString(o), Contacts.class);
            //这里获取到的群成员MemberList是空的
            if (ContactsTools.isRoomContact(contacts) && Core.getMemberMap().containsKey(contacts.getUsername())) {
                contacts.setMemberlist(Core.getMemberMap().get(contacts.getUsername()).getMemberlist());
            }
            ContactsTools.addContacts(contacts, true);

        });
        if (!Core.getMemberMap().containsKey("filehelper")) {
            ContactsTools.addContacts(Contacts.builder().username("filehelper").displayname("文件传输助手")
                    .type(Contacts.ContactsType.ORDINARY_USER).build());
        }
        contactRepository.saveAll(Core.getMemberMap().values().stream().filter(contact -> !ContactsTools.isRoomContact(contact)).collect(Collectors.toSet()));


    }

    @Override
    public int loadCachedContacts() {
        List<Contacts> cachedContacts = contactRepository.loadAll();
        for (Contacts contacts : cachedContacts) {
            Contacts existing = Core.getMemberMap().get(contacts.getUsername());
            if (existing != null) {
                //本次初始化已拿到最新的联系人信息，只用缓存补齐群成员列表，避免旧数据覆盖新数据
                if ((existing.getMemberlist() == null || existing.getMemberlist().isEmpty())
                        && contacts.getMemberlist() != null && !contacts.getMemberlist().isEmpty()) {
                    existing.setMemberlist(contacts.getMemberlist());
                }
                continue;
            }
            ContactsTools.addContacts(contacts,false);
        }
        log.info("从本地缓存加载联系人{}个", cachedContacts.size());
        return cachedContacts.size();
    }


    @Override
    public void resetContactCache() {
        contactRepository.clearAccount();
        log.info("扫码登录，已清空本地联系人缓存");
    }

    @Override
    public void WebWxBatchGetContact(Set<String> groupName) throws IOException, InterruptedException {
        // 1205冷却期内直接拒绝，冷却起点为首次触发限流的时刻，到期自动恢复
        if (isBatchGetContactBlocked()) {
            log.error("微信接口1205频繁异常信息，剩余冷却{}秒，暂时停止访问",
                    (batchGetContactBlockedUntil.get() - System.currentTimeMillis()) / 1000);
            return;
        }

        String url = String.format(WxURLEnum.WEB_WX_BATCH_GET_CONTACT.getUrl(),
                Core.getLoginResultData().getUrl(), new Date().getTime(),
                Core.getLoginResultData().getPassTicket());


        List<Map<String, String>> queryList = new ArrayList<>(groupName.size());
        for (String s : groupName) {
            Map<String, String> map = new HashMap<>(2); // 预设容量
            map.put("UserName", s);
            map.put("EncryChatRoomId", "");
            queryList.add(map);
        }

        Map<String, Object> paramMap = new HashMap<>();
        paramMap.put("Count", groupName.size());
        paramMap.put("List", queryList);
        paramMap.put("BaseRequest", Core.getLoginResultData().getBaseRequest());

        JSONObject obj = HttpUtil.doPost(url, JSON.toJSONString(paramMap), HttpUtil.getJsonEntityBodyHandler(JSONObject.class));
        if (obj.getJSONObject("BaseResponse").getInteger("Ret") != 0) {
            if (obj.getJSONObject("BaseResponse").getInteger("Ret") == 1205) {
                markBatchGetContactBlocked();
            }
            //太频繁
            log.error("获取群信息失败：{}", obj.getJSONObject("BaseResponse"));
            return;
        }
        JSONArray contactList = obj.getJSONArray("ContactList");
        if (contactList.size() <= 1) {
            // 只有一个群（或为空），直接在调用线程处理，省去线程调度和同步开销
            contactList.forEach(this::handleBatchGetContactGroup);
            return;
        }


        // 用独立的固定线程池：限制并发群数量，且绝不能复用被接收循环长期占用的接收线程池
        if (!Core.isBootSuccess()) {
            //程序首次启动使用多线程加载  后续定时任务使用单线程
            CountDownLatch latch = new CountDownLatch(contactList.size());
            contactList.forEach(groupObject -> {
                ExecutorServiceUtil.getGlobalExecutorService().execute(() -> {
                    try {
                        handleBatchGetContactGroup(groupObject);
                    } finally {
                        latch.countDown();   // 即使抛出 Error 也能保证计数递减
                    }
                });
            });
            try {
                if ( !latch.await(10, TimeUnit.MINUTES)) {
                    log.error("批量获取群成员等待超时，仍有{}个群未处理", latch.getCount());
                }
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                log.error("批量获取群成员等待被中断", e);
            }
        }else{
            contactList.forEach(this::handleBatchGetContactGroup);
        }




    }
    /**
     * 处理批量获取到的单个群：拉取成员详情、补齐 DisplayName，并写入内存联系人表。
     *
     * @param groupObject 微信接口返回的群对象
     */
    private void handleBatchGetContactGroup(Object groupObject) {
        try {  // 群好友
             // 群好友
                Contacts group = JSON.parseObject(JSON.toJSONString(groupObject), Contacts.class);
                String userName = group.getUsername();

                if (ContactsTools.isRoomContact(userName)) {

                    Map<String, Contacts> newMemberMap = new HashMap<>();
                    if (group.getMemberlist()!=null) {
                        for (Contacts c : group.getMemberlist()) {
                            newMemberMap.put(c.getUsername(), c); // 后值覆盖前值
                        }
                    }

                    Map<String, Contacts> oldMemberMap = new HashMap<>();
                    Contacts cached = Core.getMemberMap().get(userName);
                    if (cached!=null && cached.getMemberlist()!=null) {
                        for (Contacts c : cached.getMemberlist()) {
                            oldMemberMap.put(c.getUsername(), c); // 后值覆盖前值
                        }
                    }

                    JSONArray memberArray = WebWxBatchGetContactGroupMemberDetail(group);
                    List<Contacts> memberList = JSON.parseArray(JSON.toJSONString(memberArray), Contacts.class);

                    if (memberList!=null  && !memberList.isEmpty()) {
                        for (Contacts contacts : memberList) {
                            contacts.setGroupName(userName);
                            //详情接口不返回DisplayName,手动设置每个群成员的DisplayName
                            if (StringUtils.isEmpty(contacts.getDisplayname())) {
                                Contacts newC = newMemberMap.get(contacts.getUsername());
                                Contacts oldC = oldMemberMap.get(contacts.getUsername());
                                if (newC != null && StringUtils.isNotEmpty(newC.getDisplayname())) {
                                    contacts.setDisplayname(newC.getDisplayname());
                                }else if (oldC != null && StringUtils.isNotEmpty(oldC.getDisplayname())) {
                                    contacts.setDisplayname(oldC.getDisplayname());
                                }
                            }

                        }
                        group.setMemberlist(memberList);
                    }

                    if (group.getMemberlist() == null || group.getMemberlist().isEmpty()) {

                        if (cached != null && cached.getMemberlist() != null) {
                            group.setMemberlist(cached.getMemberlist());
                        }
                    }
                    ContactsTools.addContacts(group,true);


                }

        } catch (Exception e) {
            log.error("获取群成员信息失败：{}",e.getMessage(), e);
        }
    }
    /**
     * 是否处于1205限流冷却期
     */
    private boolean isBatchGetContactBlocked() {
        return System.currentTimeMillis() < batchGetContactBlockedUntil.get();
    }

    /**
     * 标记1205限流，从当前时刻起冷却30分钟。
     * 线程安全：并行详情线程同时触发时取较大截止时间，避免冷却期被反复重置。
     */
    private void markBatchGetContactBlocked() {
        long until = System.currentTimeMillis() + BATCH_GET_CONTACT_COOLDOWN_MS;
        long effective = batchGetContactBlockedUntil.accumulateAndGet(until, Math::max);
        log.error("微信接口1205频繁异常，{}秒后恢复批量获取群信息",
                (effective - System.currentTimeMillis()) / 1000);
    }

    @Override
    public void WebWxBatchGetContact() throws IOException, InterruptedException {
        WebWxBatchGetContact(Core.getMemberMap().keySet().stream().filter(ContactsTools::isRoomContact).collect(Collectors.toSet()));
        //全量联系人已同步到内存，异步落库供下次自动登录直接读取（不阻塞当前联系人刷新流程）
        contactRepository.saveAll(Core.getMemberMap().values().stream().filter(ContactsTools::isRoomContact).collect(Collectors.toSet()));
    }

    @Override
    public void WebWxBatchGetContact(String groupName) throws IOException, InterruptedException {
        WebWxBatchGetContact(Sets.newHashSet(groupName));
        contactRepository.save(Core.getMemberMap().get(groupName));
    }

    /**
     * 获取每个群的群成员详细信息
     *
     * @param group 群对象
     * @return
     */
    @Override
    public JSONArray WebWxBatchGetContactGroupMemberDetail(Contacts group) {

        String url = String.format(WxURLEnum.WEB_WX_BATCH_GET_CONTACT.getUrl(),
                Core.getLoginResultData().getUrl(), System.currentTimeMillis(),
                Core.getLoginResultData().getPassTicket());

        List<Map<String, String>> list = new ArrayList<Map<String, String>>(group.getMemberlist().size());
        for (Contacts o : group.getMemberlist()) {
            //遍历群成员
            HashMap<String, String> map = new HashMap<String, String>();
            map.put("UserName", o.getUsername());
            map.put("EncryChatRoomId", group.getUsername());
            list.add(map);
        }

        List<CompletableFuture<JSONArray>> futures = splitIntoGroups(list, 50).stream().map(subList -> CompletableFuture.supplyAsync(() -> {
            try {
                if (isBatchGetContactBlocked()) {
                    log.error("微信接口1205频繁异常信息，剩余冷却{}秒，暂时停止访问",
                            (batchGetContactBlockedUntil.get() - System.currentTimeMillis()) / 1000);
                    throw new RuntimeException("微信接口1205频繁异常信息，剩余冷却" + (batchGetContactBlockedUntil.get() - System.currentTimeMillis()) / 1000 + "秒，暂时停止访问");
                }
                Map<String, Object> paramMap = new HashMap<>();
                paramMap.put("BaseRequest", Core.getLoginResultData().getBaseRequest());
                paramMap.put("Count", subList.size());
                paramMap.put("List", subList);
                JSONObject obj = HttpUtil.doPost(url, JSON.toJSONString(paramMap), HttpUtil.getJsonEntityBodyHandler(JSONObject.class));
                if (obj.getJSONObject("BaseResponse").getInteger("Ret") != 0) {
                    if (obj.getJSONObject("BaseResponse").getInteger("Ret") == 1205) {
                        markBatchGetContactBlocked();
                    }
                    log.error("获取群信息失败：{}，{}", group.getNickname(), obj.getJSONObject("BaseResponse"));
                    throw new RuntimeException("获取群信息失败：" + group.getNickname() + ":" + obj.getJSONObject("BaseResponse"));
                }
                return obj.getJSONArray("ContactList");
            } catch (IOException | InterruptedException e) {
                throw new RuntimeException(e);
            }

        },ExecutorServiceUtil.getGlobalExecutorService())).toList();
        // 按提交顺序 join 合并，顺序语义与原来 parallelStream + collect 完全一致
        JSONArray merged = new JSONArray();
        for (CompletableFuture<JSONArray> future : futures) {
            merged.addAll(future.join());
        }
        return merged;
    }


    /**
     * 检查登录人的头像
     *
     */
    public String getUserAvatar(String result) {
        String regEx = "window.userAvatar\\s*=\\s*'data:img/jpg;base64,(.+)'";
        Matcher matcher = EmojiUtil.getMatcher(regEx, result);
        if (matcher.find()) {
            return matcher.group(1);
        }
        return null;
    }


    private Map<String, List<String>> getPossibleUrlMap() {
        Map<String, List<String>> possibleUrlMap = new HashMap<String, List<String>>();
        possibleUrlMap.put("wx.qq.com", new ArrayList<String>() {
            /**
             *
             */
            private static final long serialVersionUID = 1L;

            {
                add("file.wx.qq.com");
                add("webpush.wx.qq.com");
            }
        });

        possibleUrlMap.put("wx2.qq.com", new ArrayList<String>() {
            /**
             *
             */
            private static final long serialVersionUID = 1L;

            {
                add("file.wx2.qq.com");
                add("webpush.wx2.qq.com");
            }
        });
        possibleUrlMap.put("wx8.qq.com", new ArrayList<String>() {
            /**
             *
             */
            private static final long serialVersionUID = 1L;

            {
                add("file.wx8.qq.com");
                add("webpush.wx8.qq.com");
            }
        });

        possibleUrlMap.put("web2.wechat.com", new ArrayList<String>() {
            /**
             *
             */
            private static final long serialVersionUID = 1L;

            {
                add("file.web2.wechat.com");
                add("webpush.web2.wechat.com");
            }
        });
        possibleUrlMap.put("wechat.com", new ArrayList<String>() {
            /**
             *
             */
            private static final long serialVersionUID = 1L;

            {
                add("file.web.wechat.com");
                add("webpush.web.wechat.com");
            }
        });
        return possibleUrlMap;
    }

    /**
     * 同步消息 sync the messages
     *
     */
    private WebWxSyncResp webWxSync() throws IOException, InterruptedException, WebWXException {
        String url = String.format(WxURLEnum.WEB_WX_SYNC_URL.getUrl(),
                Core.getLoginResultData().getUrl(),
                Core.getLoginResultData().getBaseRequest().getWxSid(),
                Core.getLoginResultData().getBaseRequest().getSKey(),
                Core.getLoginResultData().getPassTicket());

        WxSyncReq wxSyncReq = WxSyncReq.builder().SyncKey(Core.getLoginResultData().getSyncKeyObject())
                .rr(-System.currentTimeMillis() / 1000)
                .BaseRequest(Core.getLoginResultData().getBaseRequest()).build();
        String paramStr = JSON.toJSONString(wxSyncReq);

        WebWxSyncResp webWxSyncMsg = HttpUtil.doPost(url, paramStr,HttpUtil.getJsonEntityBodyHandler(WebWxSyncResp.class));
        if (webWxSyncMsg.getBaseResponse().getRet() != 0) {
            throw new WebWXException("消息同步失败！");
        } else {
            Core.getLoginResultData().setSyncCheckKey(webWxSyncMsg.getSyncCheckKey());
            Core.getLoginResultData().setSyncKey(
                    webWxSyncMsg.getSyncKey()
                            .getList()
                            .stream()
                            .map(e -> e.getKey() + "_" + e.getVal())
                            .collect(Collectors.joining("|"))
            );
            Core.getLoginResultData().setSyncKeyObject(webWxSyncMsg.getSyncKey());
            // 同步键变化后按需落库，保证重启后能从上次进度继续拉取消息
            loginSessionRepository.markDirty();
        }
        return webWxSyncMsg;
    }

    /**
     * 检查是否有新消息 check whether there's a message
     *
     */
    private SyncCheckResp syncCheck() throws IOException, InterruptedException, WebWXException {
        // 组装请求URL和参数
        String url = String.format(WxURLEnum.SYNC_CHECK_URL.getUrl(), Core.getLoginResultData().getSyncUrl());
        HashMap<String, String> params = new HashMap<>();
        params.put(WxReqParamsConstant.SyncCheckParaEnum.R.para(), String.valueOf(System.currentTimeMillis()));
        params.put (WxReqParamsConstant.SyncCheckParaEnum.S_KEY.para(), Core.getLoginResultData().getBaseRequest().getSKey());
        params.put (WxReqParamsConstant.SyncCheckParaEnum.SID.para(), Core.getLoginResultData().getBaseRequest().getWxSid());
        params.put (WxReqParamsConstant.SyncCheckParaEnum.UIN.para(), Core.getLoginResultData().getBaseRequest().getWxUin());
        params.put (WxReqParamsConstant.SyncCheckParaEnum.DEVICE_ID.para(), Core.getLoginResultData().getBaseRequest().getDeviceId());
        params.put(WxReqParamsConstant.SyncCheckParaEnum.SYNC_KEY.para(), Core.getLoginResultData().getSyncKey());
        params.put (WxReqParamsConstant.SyncCheckParaEnum.LINE.para(), String.valueOf(System.currentTimeMillis()));
        SleepUtils.sleep(7);
        String result = HttpUtil.doGet(url, params, true, HttpResponse.BodyHandlers.ofString(), 30 * 1000L);

        String regEx = "window.synccheck=\\{retcode:\"(\\d+)\",selector:\"(\\d+)\"\\}";
        Matcher matcher = EmojiUtil.getMatcher(regEx, result);
        if (!matcher.find()) {
            throw new WebWXException("Unexpected sync check result: " + result);
        } else {
            return SyncCheckResp.builder().retCode(Integer.parseInt(matcher.group(1)))
                    .selector(matcher.group(2)).build();
        }
    }

    /**
     * 解析登录返回的消息，如果成功登录，则message为空
     *
     */
    public String getLoginMessage(String result) {
        String[] strArr = result.split("<message>");
        String[] rs = strArr[1].split("</message>");
        if (rs.length > 1) {
            return rs[0];
        }
        return "";
    }

    @Override
    public WxCreateRoomResp webWxCreateRoom(List<Contacts> contacts) throws Exception {
        if (contacts.isEmpty()){
            throw new WebWXException("contacts is empty.");
        };
        String url = String.format(WxURLEnum.WEB_WX_CREATE_ROOM.getUrl(),
                Core.getLoginResultData().getUrl(),
                System.currentTimeMillis());
        WxCreateRoomReq createRoomReq = WxCreateRoomReq.builder().BaseRequest(Core.getLoginResultData().getBaseRequest())
                .MemberCount(contacts.size())
                .MemberList(contacts.stream()
                        .map(e-> WxCreateRoomReq.NewRoomMember
                                .builder()
                                .UserName(e.getUsername()).build())
                        .collect(Collectors.toList()))
                .Topic("")
                .build();
        return HttpUtil.doPost(url, JSON.toJSONString(createRoomReq),HttpUtil.getJsonEntityBodyHandler(WxCreateRoomResp.class));
    }
}
