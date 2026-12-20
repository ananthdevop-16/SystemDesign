package com.TaskManagement.TaskManager.Service;

import com.TaskManagement.TaskManager.Model.EmailJob;
import com.TaskManagement.TaskManager.Model.JobStatus;
import com.TaskManagement.TaskManager.Model.Task;
import com.TaskManagement.TaskManager.Repository.EmailJobRepository;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import java.util.List;
import java.time.LocalDateTime;

@Service
public class EmailJobService {

    private final EmailJobRepository emailJobRepository;

    public EmailJobService(
            EmailJobRepository emailJobRepository
    ) {
        this.emailJobRepository = emailJobRepository;
    }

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

    @Transactional(readOnly = true)
    public List<EmailJob> getPendingJobs() {

        return emailJobRepository
                .findTop10ByStatusAndNextAttemptAtLessThanEqualOrderByNextAttemptAtAscIdAsc(
                        JobStatus.PENDING,
                        LocalDateTime.now()
                );
    }

    @Transactional
    public void markAsDone(Long jobId) {

        EmailJob job = emailJobRepository.findById(jobId)
                .orElseThrow(
                        () -> new IllegalStateException(
                                "Email job not found: " + jobId
                        )
                );

        job.setStatus(JobStatus.DONE);

        job.setLastError(null);

        emailJobRepository.save(job);
    }
}