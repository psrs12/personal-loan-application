package com.loanapp.notification.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import software.amazon.awssdk.auth.credentials.DefaultCredentialsProvider;
import software.amazon.awssdk.regions.Region;
import software.amazon.awssdk.services.ses.SesClient;
import software.amazon.awssdk.services.ses.model.*;
import software.amazon.awssdk.services.sns.SnsClient;
import software.amazon.awssdk.services.sns.model.PublishRequest;

@Service
public class AwsNotificationClient {

    private static final Logger log = LoggerFactory.getLogger(AwsNotificationClient.class);
    private final SesClient ses;
    private final SnsClient sns;

    @Value("${aws.ses.from-email}") private String fromEmail;

    public AwsNotificationClient(@Value("${aws.region}") String region) {
        var creds = DefaultCredentialsProvider.create();
        this.ses = SesClient.builder().region(Region.of(region)).credentialsProvider(creds).build();
        this.sns = SnsClient.builder().region(Region.of(region)).credentialsProvider(creds).build();
    }

    public void sendEmail(String toEmail, String subject, String body) {
        try {
            ses.sendEmail(SendEmailRequest.builder()
                    .source(fromEmail)
                    .destination(Destination.builder().toAddresses(toEmail).build())
                    .message(Message.builder()
                            .subject(Content.builder().data(subject).build())
                            .body(Body.builder()
                                    .html(Content.builder().data(body).build())
                                    .build())
                            .build())
                    .build());
            log.info("Email sent to {}: {}", toEmail, subject);
        } catch (Exception e) {
            log.error("Failed to send email to {}: {}", toEmail, e.getMessage());
        }
    }

    public void sendSms(String phoneNumber, String message) {
        try {
            sns.publish(PublishRequest.builder()
                    .phoneNumber(phoneNumber)
                    .message(message)
                    .build());
            log.info("SMS sent to {}", phoneNumber);
        } catch (Exception e) {
            log.error("Failed to send SMS to {}: {}", phoneNumber, e.getMessage());
        }
    }
}
