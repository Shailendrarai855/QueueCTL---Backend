package com.QueueCTL.QueueCTL.services;

public interface WorkerService {
    void startWorkers(int count);

    void stopWorkers();
}
