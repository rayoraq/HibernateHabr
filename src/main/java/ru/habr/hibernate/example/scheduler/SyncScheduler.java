package ru.habr.hibernate.example.scheduler;

import lombok.extern.slf4j.Slf4j;

import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;

@Slf4j
public class SyncScheduler {
    private final ScheduledExecutorService executor;
    private final Runnable task;
    private final long initialDelay;
    private final long delay;
    private final TimeUnit unit;

    public SyncScheduler(
        Runnable task,
        long initialDelay,
        long delay,
        TimeUnit unit
    ) {
        this(
            Executors.newSingleThreadScheduledExecutor(
                r -> new Thread(r, "sync-scheduler")),
            task,
            initialDelay,
            delay,
            unit);
    }

    SyncScheduler(
        ScheduledExecutorService executor,
        Runnable task,
        long initialDelay,
        long delay,
        TimeUnit unit
    ) {
        this.executor = executor;
        this.task = task;
        this.initialDelay = initialDelay;
        this.delay = delay;
        this.unit = unit;
    }

    public void start() {
        executor.scheduleWithFixedDelay(safe(task), initialDelay, delay, unit);
    }

    private Runnable safe(Runnable r) {
        return () -> {
            try {
                r.run();
            } catch (Exception e) {
                log.error("Ошибка во время выполнения задачи по расписанию: {}", e.getMessage(), e);
            }
        };
    }

    public void stop(long timeout, TimeUnit timeoutUnit) {
        executor.shutdown();
        try {
            if (!executor.awaitTermination(timeout, timeoutUnit)) {
                executor.shutdownNow();
            }
        } catch (InterruptedException e) {
            executor.shutdownNow();
            Thread.currentThread().interrupt();
        }
    }
}