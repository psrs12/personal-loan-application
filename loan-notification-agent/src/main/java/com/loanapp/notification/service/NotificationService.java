package com.loanapp.notification.service;

import com.loanapp.notification.model.AgentEvent;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Service;

import java.util.Map;

@Service
public class NotificationService {

    private static final Logger log = LoggerFactory.getLogger(NotificationService.class);
    private final AwsNotificationClient awsClient;

    public NotificationService(AwsNotificationClient awsClient) {
        this.awsClient = awsClient;
    }

    private static final Map<String, String> STATUS_MESSAGES = Map.ofEntries(
        Map.entry("KYC_PENDING", "Your identity verification is in progress."),
        Map.entry("KYC_COMPLETED", "Identity verification completed successfully."),
        Map.entry("DOCUMENT_PENDING", "We're reviewing your documents."),
        Map.entry("DOCUMENT_COMPLETED", "Document verification completed."),
        Map.entry("FRAUD_CHECK_PENDING", "Security checks are in progress."),
        Map.entry("FRAUD_CHECK_COMPLETED", "Security checks passed."),
        Map.entry("CREDIT_CHECK_PENDING", "We're checking your credit history."),
        Map.entry("CREDIT_CHECK_COMPLETED", "Credit check completed."),
        Map.entry("UNDERWRITING_PENDING", "Your application is under review."),
        Map.entry("UNDERWRITING_COMPLETED", "Application review completed."),
        Map.entry("PRICING_PENDING", "We're preparing your loan offer."),
        Map.entry("OFFER_GENERATED", "Great news! Your loan offer is ready. Please review and accept."),
        Map.entry("OFFER_ACCEPTED", "You've accepted the offer. Disbursement is being processed."),
        Map.entry("COMPLETED", "Your loan has been disbursed. Thank you for choosing us!"),
        Map.entry("REJECTED", "We're sorry, your application could not be approved at this time."),
        Map.entry("ERROR", "There was an issue processing your application. Our team is looking into it.")
    );

    @KafkaListener(topics = "loan.notification.request", groupId = "notification-agent-group")
    public void processNotification(AgentEvent event) {
        String status = event.status();
        String message = STATUS_MESSAGES.getOrDefault(status, "Your application status has been updated.");

        log.info("Notification for application={}: [{}] {}", event.applicationId(), status, message);

        // TODO: Integrate with AWS SES for email
        sendEmail(event.applicationId(), status, message);

        // TODO: Integrate with AWS SNS for SMS/push
        sendSms(event.applicationId(), message);

        // TODO: Send push notification via Firebase/APNs
        sendPush(event.applicationId(), message);
    }

    private void sendEmail(String applicationId, String status, String message) {
        // In production, look up applicant email from a user service
        String subject = "Loan Application Update - " + status;
        String htmlBody = "<h2>Application Update</h2><p>" + message + "</p><p>Application ID: " + applicationId + "</p>";
        awsClient.sendEmail("applicant@example.com", subject, htmlBody);
    }

    private void sendSms(String applicationId, String message) {
        // In production, look up applicant phone from a user service
        awsClient.sendSms("+1234567890", message);
    }

    private void sendPush(String applicationId, String message) {
        // TODO: Integrate with Firebase Cloud Messaging or APNs
        log.info("PUSH → application={}: '{}'", applicationId, message);
    }
}
