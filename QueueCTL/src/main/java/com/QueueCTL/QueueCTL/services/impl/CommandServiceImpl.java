package com.QueueCTL.QueueCTL.services.impl;

import com.QueueCTL.QueueCTL.config.QueueConfigStore;
import com.QueueCTL.QueueCTL.entity.Job;
import com.QueueCTL.QueueCTL.entity.JobQueueStore;
import com.QueueCTL.QueueCTL.repository.JobRepository;
import com.QueueCTL.QueueCTL.services.CommandService;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.tomcat.util.threads.ThreadPoolExecutor;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;


@Service
@RequiredArgsConstructor
@Slf4j
public class CommandServiceImpl implements CommandService {

    private final ObjectMapper objectMapper;
    private final JobRepository jobRepository;
    private final QueueConfigStore queueConfigStore;

    @Override
    public String enqueueJob( String jobJson) {
        try {
            Job job = objectMapper.readValue(jobJson, Job.class);

            if(job.getCommand()==null){
                return "Missing required fields: command";
            }

            job.setAttempts(0);
            job.setState("PENDING");
            job.setCreatedAt(LocalDateTime.now());
            job.setUpdatedAt    (LocalDateTime.now());
            if(queueConfigStore.getMaxRetries()!=-1){
                job.setMaxRetries(queueConfigStore.getMaxRetries());
            }

            Job savedJob =  jobRepository.save(job);

            return "Job " + savedJob.getId() + " enqueued successfully!";
        } catch (Exception e) {
            return "Failed to enqueue job: " + e.getMessage();
        }
    }

    @Override
    public Map<String, Object> getStatus() {
        long pending = jobRepository.countByState("PENDING");
        long processing = jobRepository.countByState("PROCESSING");
        long completed = jobRepository.countByState("COMPLETED");
        long failed = jobRepository.countByState("FAILED");
        long dead = jobRepository.countByState("DEAD");

//        int activeWorkers = ((ThreadPoolExecutor) workerExecutor).getActiveCount();

        Map<String, Object> jobSummary = new LinkedHashMap<>();
        jobSummary.put("pending", pending);
        jobSummary.put("processing", processing);
        jobSummary.put("completed", completed);
        jobSummary.put("failed", failed);
        jobSummary.put("dead", dead);


        log.info("QueueCTL status: {}", jobSummary);
        return jobSummary;
    }


    @Override
    public List<Map<String, Object>> listJobs(String state) {
        List<Job> jobs;

        // Fetch jobs by state or all if not provided
        if (state == null || state.equalsIgnoreCase("ALL")) {
            jobs = jobRepository.findAll();
        } else {
            jobs = jobRepository.findByState(state.toUpperCase());
        }

        // Convert each Job entity to a map for easy display
        List<Map<String, Object>> jobList = new java.util.ArrayList<>();
        for (Job job : jobs) {
            Map<String, Object> jobMap = new java.util.HashMap<>();
            jobMap.put("id", job.getId());
            jobMap.put("command", job.getCommand());
            jobMap.put("state", job.getState());
            jobMap.put("attempts", job.getAttempts());
            jobMap.put("maxRetries", job.getMaxRetries());
            jobMap.put("createdAt", job.getCreatedAt());
            jobMap.put("updatedAt", job.getUpdatedAt());
            jobList.add(jobMap);
        }

        return jobList;
    }




    @Override
    public List<Map<String, Object>> listDlqJobs() {
        // Fetch all jobs in DEAD state
        List<Job> deadJobs = jobRepository.findByState("DEAD");

        List<Map<String, Object>> dlqList = new java.util.ArrayList<>();
        for (Job job : deadJobs) {
            Map<String, Object> jobMap = new java.util.HashMap<>();
            jobMap.put("id", job.getId());
            jobMap.put("command", job.getCommand());
            jobMap.put("attempts", job.getAttempts());
            jobMap.put("maxRetries", job.getMaxRetries());
            jobMap.put("createdAt", job.getCreatedAt());
            jobMap.put("updatedAt", job.getUpdatedAt());
            dlqList.add(jobMap);
        }

        return dlqList;
    }

    @Override
    public String retryDlqJob(Long jobId) {
        Job job = jobRepository.findById(jobId).orElse(null);

        if (job == null) {
            return "No job found with ID: " + jobId;
        }

        if (!"DEAD".equalsIgnoreCase(job.getState())) {
            return "Job " + jobId + " is not in DEAD state. Current state: " + job.getState();
        }

        // Reset attempts and requeue
        job.setAttempts(0);
        job.setState("PENDING");
        job.setUpdatedAt(LocalDateTime.now());
        jobRepository.save(job);

        JobQueueStore.jobQueue.offer(job);
        log.info("Retried DLQ job {} — moved back to pending queue.", job.getId());

        return "Job " + jobId + " moved from DLQ to pending for retry.";
    }


    @Override
    public String setConfig(String key, String value) {
        switch (key.toLowerCase()) {

            case "max-retries" -> {
                int retries = Integer.parseInt(value);
                queueConfigStore.setMaxRetries(retries);
                return "Updated config: max-retries = " + retries;
            }
            case "base-backoff" -> {
                int backoff = Integer.parseInt(value);
                queueConfigStore.setBaseBackoff(backoff);
                return "Updated config: base-backoff = " + backoff;
            }
            default -> {
                return "Unknown config key: " + key + ". Use 'max-retries' or 'base-backoff'.";
            }
        }
    }

    @Override
    public Map<String, String> getConfig() {
        return Map.of();
    }
}
