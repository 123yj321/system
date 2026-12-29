package common.util;

import java.util.concurrent.Callable;
import java.util.concurrent.Future;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.ThreadFactory;
import java.util.concurrent.ThreadPoolExecutor;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * 全局自定义线程池工具（V5.0，纯 JDK 原生并发 API，无第三方依赖）。
 *
 * <p>饿汉单例，统一承接后台异步任务：异步日志写入、异步数据统计、并发模拟等，
 * 避免到处 new Thread / 阻塞业务主线程。
 *
 * <p>设计要点：
 * <ul>
 *   <li>自定义 {@link ThreadPoolExecutor}：核心/最大线程数、有界队列、命名守护线程工厂、
 *       {@link ThreadPoolExecutor.CallerRunsPolicy} 拒绝策略；</li>
 *   <li>有界队列 + CallerRunsPolicy：队列满时由提交线程执行任务，形成背压，
 *       不丢任务、不抛 {@code RejectedExecutionException}，保证日志等关键任务不丢失；</li>
 *   <li>工作线程为守护线程，不阻止 JVM 正常退出；</li>
 *   <li>注册 JVM 关闭钩子：停机时先停止接收新任务，再等待残留任务完成（限时），
 *       确保异步日志在进程退出前刷盘，避免数据丢失。</li>
 * </ul>
 */
public class ThreadPoolUtil {

    /** 核心线程数：常驻处理后台任务 */
    private static final int CORE_POOL_SIZE = 4;
    /** 最大线程数：队列满时扩容的上限 */
    private static final int MAX_POOL_SIZE = 8;
    /** 非核心线程空闲存活时间 */
    private static final long KEEP_ALIVE_SECONDS = 60L;
    /** 有界队列容量：防止无限堆积导致 OOM */
    private static final int QUEUE_CAPACITY = 200;
    /** 停机时等待残留任务完成的超时时间（秒） */
    private static final long SHUTDOWN_TIMEOUT_SECONDS = 5L;

    private static final ThreadPoolExecutor EXECUTOR;

    static {
        AtomicInteger seq = new AtomicInteger(1);
        ThreadFactory factory = r -> {
            Thread t = new Thread(r, "v5-worker-" + seq.getAndIncrement());
            t.setDaemon(true);
            return t;
        };
        EXECUTOR = new ThreadPoolExecutor(
                CORE_POOL_SIZE, MAX_POOL_SIZE,
                KEEP_ALIVE_SECONDS, TimeUnit.SECONDS,
                new LinkedBlockingQueue<>(QUEUE_CAPACITY),
                factory,
                new ThreadPoolExecutor.CallerRunsPolicy());

        // JVM 退出钩子：优雅停机，确保异步日志等残留任务落盘
        Runtime.getRuntime().addShutdownHook(new Thread(() -> {
            EXECUTOR.shutdown();
            try {
                if (!EXECUTOR.awaitTermination(SHUTDOWN_TIMEOUT_SECONDS, TimeUnit.SECONDS)) {
                    EXECUTOR.shutdownNow();
                }
            } catch (InterruptedException e) {
                EXECUTOR.shutdownNow();
                Thread.currentThread().interrupt();
            }
        }, "v5-pool-shutdown"));
    }

    private ThreadPoolUtil() {
        // 工具类禁止实例化
    }

    /**
     * 提交一个无返回值的异步任务（fire-and-forget），如异步日志写入。
     * 任务内部需自行捕获异常，避免异常被线程池吞没且不影响业务主流程。
     */
    public static void execute(Runnable task) {
        if (task == null) {
            return;
        }
        EXECUTOR.execute(task);
    }

    /**
     * 提交一个有返回值的异步任务，返回 Future 可按需阻塞获取结果（如异步统计）。
     */
    public static <T> Future<T> submit(Callable<T> task) {
        return EXECUTOR.submit(task);
    }

    /** 暴露线程池原始实例，仅用于监控指标（活跃线程数、队列长度等） */
    public static ThreadPoolExecutor getExecutor() {
        return EXECUTOR;
    }
}
