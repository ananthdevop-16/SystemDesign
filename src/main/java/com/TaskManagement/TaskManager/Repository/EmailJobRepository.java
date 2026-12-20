package com.TaskManagement.TaskManager.Repository;

import com.TaskManagement.TaskManager.Model.EmailJob;
import com.TaskManagement.TaskManager.Model.JobStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;

@Repository
public interface EmailJobRepository
        extends JpaRepository<EmailJob, Long> {

    List<EmailJob>
    findTop10ByStatusAndNextAttemptAtLessThanEqualOrderByNextAttemptAtAscIdAsc(
            JobStatus status,
            LocalDateTime currentTime
    );

    List<EmailJob> findByStatus(JobStatus status);

}