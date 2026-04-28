package com.loanapp.document.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import software.amazon.awssdk.auth.credentials.DefaultCredentialsProvider;
import software.amazon.awssdk.regions.Region;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.model.ListObjectsV2Request;
import software.amazon.awssdk.services.textract.TextractClient;
import software.amazon.awssdk.services.textract.model.*;

import java.util.List;

@Service
public class DocumentProcessingService {

    private static final Logger log = LoggerFactory.getLogger(DocumentProcessingService.class);
    private final S3Client s3;
    private final TextractClient textract;

    @Value("${aws.s3.bucket}") private String bucket;

    public DocumentProcessingService(@Value("${aws.region}") String region) {
        var creds = DefaultCredentialsProvider.create();
        this.s3 = S3Client.builder().region(Region.of(region)).credentialsProvider(creds).build();
        this.textract = TextractClient.builder().region(Region.of(region)).credentialsProvider(creds).build();
    }

    public List<String> listDocuments(String applicationId) {
        var response = s3.listObjectsV2(ListObjectsV2Request.builder()
                .bucket(bucket).prefix(applicationId + "/").build());
        return response.contents().stream().map(o -> o.key()).toList();
    }

    public String extractText(String s3Key) {
        try {
            var s3Object = S3Object.builder().bucket(bucket).name(s3Key).build();
            var document = Document.builder().s3Object(s3Object).build();

            var response = textract.detectDocumentText(DetectDocumentTextRequest.builder()
                    .document(document).build());

            StringBuilder text = new StringBuilder();
            for (Block block : response.blocks()) {
                if (block.blockType() == BlockType.LINE) {
                    text.append(block.text()).append("\n");
                }
            }
            return text.toString();
        } catch (Exception e) {
            log.error("Textract extraction failed for {}: {}", s3Key, e.getMessage());
            return "";
        }
    }

    public String classifyDocument(String extractedText) {
        String lower = extractedText.toLowerCase();
        if (lower.contains("passport") || lower.contains("driver") || lower.contains("national id")) {
            return "ID_PROOF";
        } else if (lower.contains("salary") || lower.contains("income") || lower.contains("pay")) {
            return "INCOME_PROOF";
        } else if (lower.contains("address") || lower.contains("utility") || lower.contains("bank statement")) {
            return "ADDRESS_PROOF";
        }
        return "OTHER";
    }
}
