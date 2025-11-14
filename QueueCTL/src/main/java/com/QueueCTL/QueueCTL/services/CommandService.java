package com.QueueCTL.QueueCTL.services;

import java.util.List;
import java.util.Map;

public interface CommandService {
    String enqueueJob(String jobJson);


    Map<String, Object> getStatus();

    List<Map<String, Object>> listJobs(String state);

    List<Map<String, Object>> listDlqJobs();

    String retryDlqJob(Long jobId);

    String retryAllDlqJobs();

    String setConfig(String key, String value);

//    Map<String, Object> getConfig();
}
