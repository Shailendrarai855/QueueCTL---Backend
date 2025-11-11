package com.QueueCTL.QueueCTL.entity;

import com.QueueCTL.QueueCTL.entity.Job;
import java.util.concurrent.ConcurrentLinkedQueue;

public class JobQueueStore {
    public static ConcurrentLinkedQueue<Job> jobQueue = new ConcurrentLinkedQueue<>();
}
