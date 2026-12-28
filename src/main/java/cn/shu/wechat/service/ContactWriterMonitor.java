package cn.shu.wechat.service;

import lombok.AllArgsConstructor;

import java.util.concurrent.ThreadPoolExecutor;

@AllArgsConstructor
public class ContactWriterMonitor
        implements ContactWriterMonitorMBean {

    private final ThreadPoolExecutor executor;

    private final ContactService.ContactTaskQueue queue;


    @Override
    public int getQueueSize() {
        return executor.getQueue().size();
    }

    @Override
    public int getActiveCount() {
        return executor.getActiveCount();
    }

    @Override
    public long getCompletedTaskCount() {
        return executor.getCompletedTaskCount();
    }

    @Override
    public long getTaskCount() {
        return executor.getTaskCount();
    }

    @Override
    public long getReplacedTaskCount() {
        return queue.getReplacedTaskCount();
    }

    @Override
    public long getRejectedTaskCount() {
        return 0;
    }

    @Override
    public boolean isShutdown() {
        return executor.isShutdown();
    }
}