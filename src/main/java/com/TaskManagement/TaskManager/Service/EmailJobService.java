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
}