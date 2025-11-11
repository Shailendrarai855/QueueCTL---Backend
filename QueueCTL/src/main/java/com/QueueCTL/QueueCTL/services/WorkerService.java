package com.QueueCTL.QueueCTL.services;

public interface WorkerService {
    String startWorkers(int count);

    String stopWorkers();
}
