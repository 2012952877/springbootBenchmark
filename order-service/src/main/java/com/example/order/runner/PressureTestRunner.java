package com.example.order.runner;

import com.example.order.client.ProductServiceClient;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;

import java.lang.management.ManagementFactory;
import java.text.DecimalFormat;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.OptionalDouble;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicInteger;

@Component
public class PressureTestRunner implements CommandLineRunner {

    private static final Logger log = LoggerFactory.getLogger(PressureTestRunner.class);
    private final ProductServiceClient productServiceClient;

    // --- 在这里配置你的压测参数 ---
    private static final int TOTAL_REQUESTS = 10000;     // 总请求次数
    private static final int CONCURRENT_USERS = 4;      // 并发线程数
    private static final long TARGET_PRODUCT_ID = 101L;  // 目标商品ID
    // ------------------------------------

    public PressureTestRunner(ProductServiceClient productServiceClient) {
        this.productServiceClient = productServiceClient;
    }

    @Override
    public void run(String... args) throws Exception {
        log.info("将在3秒后开始自动压测... 目标: 以{}个并发线程完成{}次请求", CONCURRENT_USERS, TOTAL_REQUESTS);
        Thread.sleep(3000);

        ExecutorService testExecutor = Executors.newFixedThreadPool(CONCURRENT_USERS);
        ScheduledExecutorService monitorExecutor = Executors.newSingleThreadScheduledExecutor();

        CountDownLatch latch = new CountDownLatch(CONCURRENT_USERS);
        
        final AtomicInteger requestCounter = new AtomicInteger(0); // 线程安全的请求计数器
        final List<Long> latencies = Collections.synchronizedList(new ArrayList<>());
        final AtomicInteger successCount = new AtomicInteger(0);
        final AtomicInteger failureCount = new AtomicInteger(0);
        final List<Double> cpuReadings = Collections.synchronizedList(new ArrayList<>());

        final com.sun.management.OperatingSystemMXBean osBean = ManagementFactory.getPlatformMXBean(com.sun.management.OperatingSystemMXBean.class);

        Runnable cpuMonitorTask = () -> {
            double cpuLoad = osBean.getProcessCpuLoad();
            if (cpuLoad >= 0) {
                cpuReadings.add(cpuLoad * 100);
            }
        };

        final ScheduledFuture<?> monitorFuture = monitorExecutor.scheduleAtFixedRate(cpuMonitorTask, 0, 1, TimeUnit.SECONDS);

        long testStartTime = System.currentTimeMillis();
        
        for (int i = 0; i < CONCURRENT_USERS; i++) {
            testExecutor.submit(() -> {
                try {
                    // 每个线程都在循环，直到总请求数达标
                    while (requestCounter.incrementAndGet() <= TOTAL_REQUESTS) {
                        long callStartTime = System.nanoTime();
                        try {
                            if (productServiceClient.getProductById(TARGET_PRODUCT_ID) != null) {
                                successCount.incrementAndGet();
                            } else {
                                failureCount.incrementAndGet();
                            }
                        } finally {
                            long callEndTime = System.nanoTime();
                            latencies.add((callEndTime - callStartTime) / 1_000_000);
                        }
                    }
                } finally {
                    latch.countDown();
                }
            });
        }

        latch.await(); // 等待所有线程都完成工作
        long testEndTime = System.currentTimeMillis();

        monitorFuture.cancel(true); // 立即停止CPU监控
        monitorExecutor.shutdown();
        testExecutor.shutdown();
        
        generateReport(latencies, successCount.get(), failureCount.get(), testEndTime - testStartTime, cpuReadings);
    }

    private void generateReport(List<Long> latencies, int successCount, int failureCount, long durationMs, List<Double> cpuReadings) {
        if (latencies.isEmpty()) {
            System.out.println("\n\n========================= 压测性能报告 =========================");
            System.out.println("测试未执行或未产生任何请求数据。");
            System.out.println("=================================================================\n\n");
            return;
        }

        Collections.sort(latencies);
        
        long totalRequests = successCount + failureCount;
        double qps = totalRequests / (durationMs / 1000.0);
        double errorRate = (totalRequests > 0) ? (double) failureCount / totalRequests * 100 : 0;
        
        double avgLatency = latencies.stream().mapToLong(Long::longValue).average().orElse(0);
        long p50Latency = latencies.get((int) (latencies.size() * 0.50));
        long p90Latency = latencies.get((int) (latencies.size() * 0.90));
        long p95Latency = latencies.get((int) (latencies.size() * 0.95));
        long p99Latency = latencies.get((int) (latencies.size() * 0.99));
        
        OptionalDouble avgCpuUsage = cpuReadings.stream().mapToDouble(Double::doubleValue).average();
        OptionalDouble peakCpuUsage = cpuReadings.stream().mapToDouble(Double::doubleValue).max();
        
        DecimalFormat df = new DecimalFormat("#.##");
        
        System.out.println("\n\n========================= 压测性能报告 =========================");
        System.out.println("测试配置:");
        System.out.println("  - 总请求次数: " + TOTAL_REQUESTS);
        System.out.println("  - 并发线程数: " + CONCURRENT_USERS);
        System.out.println("-----------------------------------------------------------------");
        System.out.println("核心指标:");
        System.out.println("  - 完成总耗时: " + durationMs + " ms");
        System.out.println("  - 平均QPS (每秒请求数): " + df.format(qps));
        System.out.println("  - 成功请求数: " + successCount);
        System.out.println("  - 失败请求数: " + failureCount);
        System.out.println("  - 错误率: " + df.format(errorRate) + "%");
        System.out.println("-----------------------------------------------------------------");
        System.out.println("响应时间 (RT/Latency) in ms:");
        System.out.println("  - 平均 (Average): " + df.format(avgLatency));
        System.out.println("  - 中位数 (P50): " + p50Latency);
        System.out.println("  - P90: " + p90Latency);
        System.out.println("  - P95: " + p95Latency);
        System.out.println("  - P99: " + p99Latency);
        System.out.println("-----------------------------------------------------------------");
        System.out.println("服务端资源 (order-service JVM):");
        System.out.println("  - 平均CPU使用率: " + df.format(avgCpuUsage.orElse(0)) + "%");
        System.out.println("  - 峰值CPU使用率: " + df.format(peakCpuUsage.orElse(0)) + "%");
        System.out.println("=================================================================\n\n");
    }
}