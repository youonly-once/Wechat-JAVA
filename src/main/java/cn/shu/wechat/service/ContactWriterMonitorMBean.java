package cn.shu.wechat.service;

public interface ContactWriterMonitorMBean {

    int getQueueSize();

    int getActiveCount();

    long getCompletedTaskCount();

    long getTaskCount();

    long getReplacedTaskCount();

    long getRejectedTaskCount();

    boolean isShutdown();

    long getLastTaskDuration();

    long getAverageTaskDuration();

    long getMaxTaskDuration();
}