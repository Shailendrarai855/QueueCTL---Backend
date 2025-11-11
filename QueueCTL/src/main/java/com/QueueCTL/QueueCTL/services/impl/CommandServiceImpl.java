package com.QueueCTL.QueueCTL.services.impl;

import com.QueueCTL.QueueCTL.entity.Job;
import com.QueueCTL.QueueCTL.repository.JobRepository;
import com.QueueCTL.QueueCTL.services.CommandService;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

@Service
@RequiredArgsConstructor
public class CommandServiceImpl implements CommandService {

    private final ObjectMapper objectMapper;
    private final JobRepository jobRepository;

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
            job.setUpdatedAt(LocalDateTime.now());

            Job savedJob =  jobRepository.save(job);

            return "Job " + savedJob.getId() + " enqueued successfully!";
        } catch (Exception e) {
            return "Failed to enqueue job: " + e.getMessage();
        }
    }

    @Override
    public Map<String, Object> getStatus() {
        return Map.of();
    }

    @Override
    public List<Map<String, Object>> listJobs(String state) {
        return List.of();
    }

    @Override
    public List<Map<String, Object>> listDlqJobs() {
        return List.of();
    }

    @Override
    public String retryDlqJob(String jobId) {
        return "";
    }

    @Override
    public String setConfig(String key, String value) {
        return "";
    }

    @Override
    public Map<String, String> getConfig() {
        return Map.of();
    }
}
