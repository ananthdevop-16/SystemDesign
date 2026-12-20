package com.TaskManagement.TaskManager.Worker;

import com.TaskManagement.TaskManager.Client.EmailProviderClient;
import com.TaskManagement.TaskManager.Model.EmailJob;
import com.TaskManagement.TaskManager.Service.EmailJobService;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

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

                logger.info(
                        "Processing email job: {}",
                        job.getId()
                );

                emailProviderClient.sendEmail(job);

                emailJobService.markAsDone(job.getId());

                logger.info(
                        "Email job completed: {}",
                        job.getId()
                );

            } catch (Exception ex) {

                logger.error(
                        "Email job failed: {}. Reason: {}",
                        job.getId(),
                        ex.getMessage()
                );
            }
        }
    }
}