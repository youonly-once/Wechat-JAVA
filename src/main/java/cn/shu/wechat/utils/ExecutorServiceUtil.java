package cn.shu.wechat.utils;

import lombok.Getter;

import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicLong;

/**
 * 线程池工具类
 *
 * @author SXS
 * @since 3/12/2021
 */
public class ExecutorServiceUtil {
    /**
     * 头像下载线程池
     * 核心线程 0，临时线程最大
     * 线程执行完任务立即销毁
     */

    @Getter
    private static final ExecutorService headImageDownloadExecutorService =
            Executors.newThreadPerTaskExecutor(Thread.ofVirtual().name("HeadImgDownloadPool-VirtualThread-", 0).factory());



    /**
     * 全局线程池
     */
    @Getter
    private static final ExecutorService globalExecutorService =
            Executors.newThreadPerTaskExecutor(Thread.ofVirtual().name("GlobalPool-VirtualThread-", 0).factory());

    /**
     * 接收消息线程池
     * 单线程被 startReceiving() 的轮询循环永久占用，只能提交接收循环本身，不能再提交其它任务
     */
    @Getter
    private static final ExecutorService receivingExecutorService =
            Executors.newSingleThreadExecutor(new MyThreadFactory("Receiving-Thread-", false, Thread.NORM_PRIORITY));

    /**
     * 联系人属性比较线程池
     * 单线程串行执行：与联系人获取线程隔离，避免头像下载、数据库写入阻塞联系人刷新；
     * 同时保证同一联系人的多次变更按发生顺序比较，不会出现新旧值错乱。
     */
    @Getter
    private static final ExecutorService contactCompareExecutorService =
            Executors.newSingleThreadExecutor(new MyThreadFactory("ContactCompare-Thread-", false, Thread.NORM_PRIORITY));


    static class MyThreadFactory implements ThreadFactory {
        private final AtomicInteger integer = new AtomicInteger();
        private final String prefix;
        private final boolean daemon;
        private final int priority;

        public MyThreadFactory(String prefix, boolean daemon, int priority) {
            this.prefix = prefix;
            this.daemon = daemon;
            this.priority = priority;
        }

        @Override
        public Thread newThread(Runnable r) {
            Thread thread = new Thread(r);
            thread.setDaemon(daemon);
            thread.setPriority(priority);
            thread.setName(prefix + integer.getAndIncrement());
            return thread;
        }
    }
     public static class MonitoredThreadPoolExecutor extends ThreadPoolExecutor {

        private final ThreadLocal<Long> startTime = new ThreadLocal<>();

        private final AtomicLong totalDuration = new AtomicLong();
        private final AtomicLong completedCount = new AtomicLong();
        private final AtomicLong lastTaskDuration = new AtomicLong();
        private final AtomicLong maxTaskDuration = new AtomicLong();

        public MonitoredThreadPoolExecutor(
                int corePoolSize,
                int maximumPoolSize,
                long keepAliveTime,
                TimeUnit unit,
                BlockingQueue<Runnable> queue,
                ThreadFactory threadFactory,
                RejectedExecutionHandler handler) {

            super(corePoolSize, maximumPoolSize, keepAliveTime,
                    unit, queue, threadFactory, handler);
        }

        @Override
        protected void beforeExecute(Thread thread, Runnable task) {
            super.beforeExecute(thread, task);
            startTime.set(System.nanoTime());
        }

        @Override
        protected void afterExecute(Runnable task, Throwable error) {
            try {
                long duration = TimeUnit.NANOSECONDS.toMillis(
                        System.nanoTime() - startTime.get()
                );

                lastTaskDuration.set(duration);
                totalDuration.addAndGet(duration);
                completedCount.incrementAndGet();
                maxTaskDuration.accumulateAndGet(duration, Math::max);

            } finally {
                startTime.remove();
                super.afterExecute(task, error);
            }
        }

        public long getLastTaskDuration() {
            return lastTaskDuration.get();
        }

        public long getAverageTaskDuration() {
            long count = completedCount.get();
            return count == 0 ? 0 : totalDuration.get() / count;
        }

        public long getMaxTaskDuration() {
            return maxTaskDuration.get();
        }
    }

}
