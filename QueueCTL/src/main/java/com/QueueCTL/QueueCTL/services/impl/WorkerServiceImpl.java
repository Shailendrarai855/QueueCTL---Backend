package com.QueueCTL.QueueCTL.services.impl;

import com.QueueCTL.QueueCTL.entity.Job;
import com.QueueCTL.QueueCTL.entity.JobQueueStore;
import com.QueueCTL.QueueCTL.repository.JobRepository;
import com.QueueCTL.QueueCTL.services.WorkerService;
import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.time.LocalDateTime;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;

@Service
@RequiredArgsConstructor
public class WorkerServiceImpl implements WorkerService {

    private final JobRepository jobRepository;
    private final ExecutorService executorService = Executors.newCachedThreadPool();
    private volatile boolean running = false;

    private static final int BASE_BACKOFF = 2;

    @Override
    public synchronized String startWorkers(int count) {
        if (running) return "⚠️ Workers already running.";
        running = true;

        // Load pending jobs into queue at startup
        List<Job> pendingJobs = jobRepository.findByState("PENDING");
        JobQueueStore.jobQueue.addAll(pendingJobs);
        System.out.println("📥 Loaded " + pendingJobs.size() + " pending jobs into memory queue.");

        // Start worker threads
        for (int i = 1; i <= count; i++) {
            int workerId = i;
            executorService.submit(() -> runWorker(workerId));
        }

        return "✅ Started " + count + " worker(s).";
    }

    @Override
    public synchronized String stopWorkers() {
        System.out.println("🛑 Stopping workers gracefully...");
        running = false;

        // Graceful shutdown — finish current jobs
        executorService.shutdown();
        try {
            if (!executorService.awaitTermination(30, TimeUnit.SECONDS)) {
                System.out.println("⚠️ Forcing shutdown after timeout...");
                executorService.shutdownNow();
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            executorService.shutdownNow();
        }

        return "✅ All workers stopped gracefully.";
    }

    private void runWorker(int workerId) {
        System.out.println("Worker-" + workerId + " started.");

        while (running) {
            Job job = JobQueueStore.jobQueue.poll(); // take next job
            if (job == null) {
                // Check if database has any pending jobs
                List<Job> pendingJobs = jobRepository.findByState("PENDING");
                if (pendingJobs.isEmpty()) {
                    System.out.println("No pending jobs left. Worker-" + workerId + " stopping...");
                    break; // exit loop gracefully
                } else {
                    // load them into queue for retrying
                    JobQueueStore.jobQueue.addAll(pendingJobs);
                    try { Thread.sleep(1000); } catch (InterruptedException ignored) {}
                    continue;
                }
            }

            processJobTransactional(job, workerId);
        }

        System.out.println("Worker-" + workerId + " stopped.");
    }


    @Transactional
    public void processJobTransactional(Job job, int workerId) {
        // Update state to RUNNING
        job.setState("RUNNING");
        job.setUpdatedAt(LocalDateTime.now());
        jobRepository.save(job);

        executeJob(job, workerId);
    }

    private void executeJob(Job job, int workerId) {
        try {
            System.out.println("🚀 Worker-" + workerId + " executing: " + job.getCommand());

            Process process = Runtime.getRuntime().exec(job.getCommand());
            int exitCode = process.waitFor();

            // Read command output (optional)
            try (BufferedReader reader = new BufferedReader(new InputStreamReader(process.getInputStream()))) {
                String line;
                while ((line = reader.readLine()) != null) {
                    System.out.println("[Job " + job.getId() + " Output]: " + line);
                }
            }

            if (exitCode == 0) {
                job.setState("COMPLETED");
                System.out.println("✅ Job " + job.getId() + " completed successfully (exitCode=" + exitCode + ")");
            } else {
                System.err.println("❌ Job " + job.getId() + " failed (exitCode=" + exitCode + ")");
                handleFailure(job);
                return;
            }

        } catch (Exception e) {
            System.err.println("💥 Job " + job.getId() + " crashed: " + e.getMessage());
            handleFailure(job);
            return;
        } finally {
            job.setUpdatedAt(LocalDateTime.now());
            jobRepository.save(job);
        }
    }

    private void handleFailure(Job job) {
        job.setAttempts(job.getAttempts() + 1);

        if (job.getAttempts() >= job.getMaxRetries()) {
            job.setState("DLQ");
            job.setUpdatedAt(LocalDateTime.now());
            jobRepository.save(job);
            System.err.println("🚨 Job " + job.getId() + " moved to Dead Letter Queue.");
        } else {
            int delay = (int) Math.pow(BASE_BACKOFF, job.getAttempts());
            job.setState("RETRYING");
            jobRepository.save(job);

            try {
                System.out.println("⏳ Retrying job " + job.getId() + " after " + delay + "s...");
                Thread.sleep(delay * 1000L);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }

            // Reset and requeue for next attempt
            job.setState("PENDING");
            jobRepository.save(job);
            JobQueueStore.jobQueue.offer(job);
            System.out.println("🔁 Requeued job " + job.getId() + " for retry.");
        }
    }
}
