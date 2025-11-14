package com.QueueCTL.QueueCTL.repository;

import com.QueueCTL.QueueCTL.entity.Job;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import jakarta.persistence.LockModeType;
import java.util.List;

@Repository
public interface JobRepository extends JpaRepository<Job, Long> {

    List<Job> findByState(String state);

    long countByState(String state);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT j FROM Job j WHERE j.state = 'PENDING' ORDER BY j.createdAt ASC")
    List<Job> findPendingJobsWithLock(Pageable pageable);
}
