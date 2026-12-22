package com.TaskManagement.TaskManager.Service;

import com.TaskManagement.TaskManager.Model.EmailJob;
import com.TaskManagement.TaskManager.Model.JobStatus;
import com.TaskManagement.TaskManager.Model.Task;
import com.TaskManagement.TaskManager.Repository.EmailJobRepository;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import com.TaskManagement.TaskManager.DTO.EmailJobResponseDTO;

import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import java.util.Locale;

@Service
public class EmailJobService {

    private static final Logger logger =
            LoggerFactory.getLogger(EmailJobService.class);

    private final EmailJobRepository emailJobRepository;

    @Value("${email.worker.max-attempts:5}")
    private int maxAttempts;

    public EmailJobService(
            EmailJobRepository emailJobRepository
    ) {
        this.emailJobRepository = emailJobRepository;
    }

    // Create email job inside task creation transaction
    // This ensures that if the task creation fails, the email job is not created either.
    //This means the method must execute inside an already existing transaction
    @Transactional(propagation = Propagation.MANDATORY)
    public void createTaskAssignmentJob(Task task) {

        EmailJob job = new EmailJob();

        job.setTaskId(task.getTaskId());

        job.setRecipientEmail(
                task.getUser().getEmail()
        );

        job.setSubject("New Task Assigned");

        job.setBody(
                "Hello " + task.getUser().getUsername()
                        + ",\n\n"
                        + "A new task has been assigned to you."
                        + "\n\nTask ID: " + task.getTaskId()
                        + "\nTitle: " + task.getTitle()
                        + "\nDescription: " + task.getDescription()
                        + "\nPriority: " + task.getPriority().name()
                        + "\nDue Date: " + task.getDueDate()
                        + "\n\nPlease complete the task on time."
        );

        job.setStatus(JobStatus.PENDING);

        job.setAttempts(0);

        job.setNextAttemptAt(LocalDateTime.now());

        emailJobRepository.save(job);
    }

    // Fetch eligible pending jobs

    @Transactional(readOnly = true)
    public List<EmailJob> getPendingJobs() {

        return emailJobRepository
                .findTop10ByStatusAndNextAttemptAtLessThanEqualOrderByNextAttemptAtAscIdAsc(
                        JobStatus.PENDING,
                        LocalDateTime.now()
                );
    }

    // Mark successful job as DONE

    @Transactional
    public void markAsDone(Long jobId) {

        EmailJob job = findJobById(jobId);

        if (job.getStatus() != JobStatus.PENDING) {
            return;
        }

        job.setStatus(JobStatus.DONE);

        job.setLastError(null);

        emailJobRepository.save(job);
    }

    // Handle failed email delivery

    @Transactional
    public void markAsFailed(
            Long jobId,
            String errorMessage
    ) {

        EmailJob job = findJobById(jobId);

        if (job.getStatus() != JobStatus.PENDING) {
            return;
        }

        int attempts = job.getAttempts() + 1;

        job.setAttempts(attempts);

        job.setLastError(truncateError(errorMessage));

        if (attempts >= maxAttempts) {

            job.setStatus(JobStatus.DEAD);

            logger.error(
                    "Email job {} marked as DEAD after {} failures",
                    jobId,
                    attempts
            );

        } else {

            long delaySeconds =
                    (long) Math.pow(2, attempts);

            job.setStatus(JobStatus.PENDING);

            job.setNextAttemptAt(
                    LocalDateTime.now()
                            .plusSeconds(delaySeconds)
            );

            logger.warn(
                    "Email job {} failed. Attempt: {}. "
                            + "Next retry in {} seconds",
                    jobId,
                    attempts,
                    delaySeconds
            );
        }

        emailJobRepository.save(job);
    }

    // Find job by ID

    private EmailJob findJobById(Long jobId) {

        return emailJobRepository.findById(jobId)
                .orElseThrow(
                        () -> new IllegalStateException(
                                "Email job not found: " + jobId
                        )
                );
    }

    // Prevent exceeding database column length

    private String truncateError(String message) {

        if (message == null) {
            return "Unknown email provider error";
        }

        return message.length() > 1000
                ? message.substring(0, 1000)
                : message;
    }

    @Transactional(readOnly = true)
    public List<EmailJobResponseDTO> getJobsByStatus(
            String status
    ) {

        JobStatus jobStatus = parseJobStatus(status);

        return emailJobRepository
                .findByStatusOrderByIdDesc(jobStatus)
                .stream()
                .map(this::toResponseDTO)
                .toList();
    }

    @Transactional
    public EmailJobResponseDTO retryJob(Long jobId) {

        EmailJob job = emailJobRepository
                .findByIdForUpdate(jobId)
                .orElseThrow(
                        () -> new ResponseStatusException(
                                HttpStatus.NOT_FOUND,
                                "Email job not found: " + jobId
                        )
                );

        if (job.getStatus() != JobStatus.DEAD) {

            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Only DEAD email jobs can be retried"
            );
        }

        job.setStatus(JobStatus.PENDING);

        job.setAttempts(0);

        job.setNextAttemptAt(LocalDateTime.now());

        job.setLastError(null);

        EmailJob savedJob =
                emailJobRepository.save(job);

        logger.info(
                "Email job {} manually scheduled for retry",
                jobId
        );

        return toResponseDTO(savedJob);
    }
    private JobStatus parseJobStatus(String status) {

        try {

            return JobStatus.valueOf(
                    status.trim().toUpperCase(Locale.ROOT)
            );

        } catch (IllegalArgumentException ex) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Invalid job status. Allowed values: "
                            + "PENDING, DONE, DEAD"
            );
        }
    }

    private EmailJobResponseDTO toResponseDTO(
            EmailJob job
    ) {

        return new EmailJobResponseDTO(
                job.getId(),
                job.getTaskId(),
                job.getRecipientEmail(),
                job.getSubject(),
                job.getStatus().name(),
                job.getAttempts(),
                job.getNextAttemptAt(),
                job.getLastError(),
                job.getCreatedAt()
        );
    }
}