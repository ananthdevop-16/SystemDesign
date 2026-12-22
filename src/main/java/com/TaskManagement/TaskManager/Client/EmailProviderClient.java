package com.TaskManagement.TaskManager.Client;

import com.TaskManagement.TaskManager.DTO.EmailRequest;
import com.TaskManagement.TaskManager.Model.EmailJob;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

@Component
public class EmailProviderClient {

    private final RestClient restClient;

    private final String providerUrl;

    public EmailProviderClient(

            @Value("${email.provider.url}")
            String providerUrl,

            @Value("${email.provider.connect-timeout-ms}")
            int connectTimeout,

            @Value("${email.provider.read-timeout-ms}")
            int readTimeout
    ) {

        this.providerUrl = providerUrl;

        SimpleClientHttpRequestFactory factory =
                new SimpleClientHttpRequestFactory();

        factory.setConnectTimeout(connectTimeout);

        factory.setReadTimeout(readTimeout);

        this.restClient = RestClient.builder()
                .requestFactory(factory)
                .build();
    }

    public void sendEmail(EmailJob job) {

        EmailRequest request = new EmailRequest(
                job.getRecipientEmail(),
                job.getSubject(),
                job.getBody()
        );

        restClient.post()
                .uri(providerUrl)
                .contentType(MediaType.APPLICATION_JSON)
                .header(
                        "Idempotency-Key",
                        "email-job-" + job.getId()
                )
                .body(request)
                .retrieve()
                .toBodilessEntity();// We don't care about the response body, just the status code.
    }
}