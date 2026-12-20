package com.TaskManagement.TaskManager.Repository;

import com.TaskManagement.TaskManager.Model.EmailJob;
import com.TaskManagement.TaskManager.Model.JobStatus;

import jakarta.persistence.LockModeType;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Repository
public interface EmailJobRepository
        extends JpaRepository<EmailJob, Long> {

    List<EmailJob>
    findTop10ByStatusAndNextAttemptAtLessThanEqualOrderByNextAttemptAtAscIdAsc(
            JobStatus status,
            LocalDateTime currentTime
    );

    List<EmailJob> findByStatus(JobStatus status);

    List<EmailJob> findByStatusOrderByIdDesc(
            JobStatus status
    );

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
            SELECT j FROM EmailJob j
            WHERE j.id = :id
            """)
    Optional<EmailJob> findByIdForUpdate(
            @Param("id") Long id
    );
}