package com.QueueCTL.QueueCTL.services.impl;

import com.QueueCTL.QueueCTL.config.QueueConfigStore;
import com.QueueCTL.QueueCTL.entity.Job;
import com.QueueCTL.QueueCTL.entity.JobQueueStore;
import com.QueueCTL.QueueCTL.repository.JobRepository;
import com.QueueCTL.QueueCTL.services.WorkerService;
import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.time.LocalDateTime;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

@Service
@RequiredArgsConstructor
@Slf4j
public class WorkerServiceImpl implements WorkerService {

    private final JobRepository jobRepository;
    private final QueueConfigStore queueConfigStore;

    private final ExecutorService workerExecutor = Executors.newCachedThreadPool();
    private volatile boolean running = false;

    @Async
    @Override
    public synchronized void startWorkers(int count) {
        if (running) {
            log.warn("Workers are already running.");
            return;
        }

        running = true;
        log.info("Starting {} worker(s)...", count);

        // Load all pending jobs into in-memory queue
        List<Job> pendingJobs = jobRepository.findByState("PENDING");
        JobQueueStore.jobQueue.addAll(pendingJobs);
        log.info("Loaded {} pending jobs into memory queue.", pendingJobs.size());

        // Start worker threads
        for (int i = 1; i <= count; i++) {
            int workerId = i;
            workerExecutor.submit(() -> runWorker(workerId));
        }

        // Start monitoring thread
        workerExecutor.submit(this::monitorAndStop);
    }

    private void monitorAndStop() {
        try {
            while (running) {
                boolean queueEmpty = JobQueueStore.jobQueue.isEmpty();
                boolean dbEmpty = jobRepository.findByState("PENDING").isEmpty();

                if (queueEmpty && dbEmpty) {
                    log.info("All jobs processed. Shutting down workers...");
                    stopWorkers();
                    return;
                }

                Thread.sleep(2000);
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            log.error("️Monitor interrupted: {}", e.getMessage());
        }
    }

    @Override
    public synchronized void stopWorkers() {
        if (!running) {
            log.warn("No workers are currently running.");
            return;
        }

        running = false;
        log.info("Stopping workers gracefully...");
    }

    private void runWorker(int workerId) {
        log.info("Worker-{} started.", workerId);

        while (running) {
            Job job = JobQueueStore.jobQueue.poll();

            if (job == null) {
                List<Job> pendingJobs = jobRepository.findByState("PENDING");
                if (pendingJobs.isEmpty()) {
                    log.info("No pending jobs left. Worker-{} stopping.", workerId);
                    break;
                } else {
                    JobQueueStore.jobQueue.addAll(pendingJobs);
                    try {
                        Thread.sleep(1000);
                    } catch (InterruptedException ignored) {}
                    continue;
                }
            }

            processJobTransactional(job, workerId);
        }

        log.info("Worker-{} stopped.", workerId);
    }

    @Transactional
    public void processJobTransactional(Job job, int workerId) {
        job.setState("PROCESSING");
        job.setUpdatedAt(LocalDateTime.now());
        jobRepository.save(job);

        executeJob(job, workerId);
    }

    @Transactional
    private void executeJob(Job job, int workerId) {
        try {
            log.info("🚀 Worker-{} executing: {}", workerId, job.getCommand());

            Process process = Runtime.getRuntime().exec(job.getCommand());
            int exitCode = process.waitFor();

            // Read command output
            try (BufferedReader reader = new BufferedReader(new InputStreamReader(process.getInputStream()))) {
                String line;
                while ((line = reader.readLine()) != null) {
                    log.info("[Job {} Output]: {}", job.getId(), line);
                }
            }

            if (exitCode == 0) {
                job.setState("COMPLETED");
                log.info("✅ Job {} completed successfully.", job.getId());
            } else {
                log.error("❌ Job {} failed with exitCode={}", job.getId(), exitCode);
                handleFailure(job);
                return;
            }

        } catch (Exception e) {
            log.error("💥 Job {} crashed: {}", job.getId(), e.getMessage());
            handleFailure(job);
            return;
        } finally {
            job.setUpdatedAt(LocalDateTime.now());
            jobRepository.save(job);
        }
    }


    @Transactional
    private void handleFailure(Job job) {
        int maxRetries = job.getMaxRetries();
        int baseBackoff = queueConfigStore.getBaseBackoff();

        // Increment attempt count
        job.setAttempts(job.getAttempts() + 1);
        job.setUpdatedAt(LocalDateTime.now());

        // 🧠 Check if we've reached or exceeded max retries
        if (job.getAttempts() >= maxRetries) {
            job.setState("DEAD");
            jobRepository.save(job);
            log.error("💀 Job {} permanently failed after {} attempts. Moved to DLQ.", job.getId(), maxRetries);
            return; // Stop here — no requeue
        }

        // ⚠️ Otherwise, schedule a retry
//        long delay = (long) Math.pow(baseBackoff, job.getAttempts());
        long delay = baseBackoff * (long) Math.pow(2, job.getAttempts() - 1);

        job.setState("FAILED");
        jobRepository.save(job);

        log.warn("⏳ Job {} failed (attempt {}/{}). Retrying after {} seconds...",
                job.getId(), job.getAttempts(), maxRetries, delay);

        try {
            Thread.sleep(delay * 1000L);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }

        // 🔁 Requeue for retry only if within retry limit
        job.setState("PENDING");
        jobRepository.save(job);
        JobQueueStore.jobQueue.offer(job);

        log.info("🔁 Job {} requeued for retry (attempt {}).", job.getId(), job.getAttempts());
    }

}