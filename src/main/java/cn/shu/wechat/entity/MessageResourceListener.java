package cn.shu.wechat.entity;

import cn.shu.wechat.api.DownloadTools;

public interface MessageResourceListener {

    String getExt();

    public void downloadResource();
}
