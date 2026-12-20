package com.TaskManagement.TaskManager.Worker;

import com.TaskManagement.TaskManager.Client.EmailProviderClient;
import com.TaskManagement.TaskManager.Model.EmailJob;
import com.TaskManagement.TaskManager.Service.EmailJobService;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClientException;

import java.util.List;

@Component
public class EmailJobWorker {

    private static final Logger logger =
            LoggerFactory.getLogger(EmailJobWorker.class);

    private final EmailJobService emailJobService;

    private final EmailProviderClient emailProviderClient;

    public EmailJobWorker(
            EmailJobService emailJobService,
            EmailProviderClient emailProviderClient
    ) {

        this.emailJobService = emailJobService;

        this.emailProviderClient = emailProviderClient;
    }

    @Scheduled(
            fixedDelayString = "${email.worker.delay-ms:1000}"
    )
    public void processPendingJobs() {

        List<EmailJob> jobs =
                emailJobService.getPendingJobs();

        for (EmailJob job : jobs) {

            try {

                processJob(job);

            } catch (Exception ex) {

                logger.error(
                        "Unexpected worker error for job {}",
                        job.getId(),
                        ex
                );
            }
        }
    }

    private void processJob(EmailJob job) {

        logger.info(
                "Processing email job {}. Previous failures: {}",
                job.getId(),
                job.getAttempts()
        );

        try {

            emailProviderClient.sendEmail(job);

        } catch (RestClientException ex) {

            emailJobService.markAsFailed(
                    job.getId(),
                    ex.getMessage()
            );

            return;
        }

        emailJobService.markAsDone(job.getId());

        logger.info(
                "Email job completed: {}",
                job.getId()
        );
    }
}