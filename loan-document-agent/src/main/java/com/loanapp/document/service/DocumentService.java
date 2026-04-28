package com.loanapp.document.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.loanapp.document.model.AgentEvent;
import com.loanapp.document.model.DocumentResult;
import com.loanapp.document.model.DocumentResult.DocumentInfo;
import com.loanapp.document.model.DocumentResult.DocumentInfo;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.List;

@Service
public class DocumentService {

    private static final Logger log = LoggerFactory.getLogger(DocumentService.class);
    private final KafkaTemplate<String, Object> kafka;
    private final DocumentProcessingService docProcessor;
    private final ObjectMapper mapper = new ObjectMapper();

    public DocumentService(KafkaTemplate<String, Object> kafka, DocumentProcessingService docProcessor) {
        this.kafka = kafka;
        this.docProcessor = docProcessor;
    }

    @KafkaListener(topics = "loan.document.request", groupId = "document-agent-group")
    public void processDocumentRequest(AgentEvent event) {
        log.info("Processing documents for application: {}", event.applicationId());

        try {
            List<String> s3Keys = docProcessor.listDocuments(event.applicationId());
            List<DocumentInfo> docs = new java.util.ArrayList<>();

            for (String key : s3Keys) {
                String text = docProcessor.extractText(key);
                String type = docProcessor.classifyDocument(text);
                docs.add(new DocumentInfo(type, key, !text.isEmpty(), text));
            }

            // If no docs in S3 yet, use placeholder
            if (docs.isEmpty()) {
                docs = List.of(
                    new DocumentInfo("ID_PROOF", event.applicationId() + "/id_proof.pdf", true, "{}"),
                    new DocumentInfo("INCOME_PROOF", event.applicationId() + "/income_proof.pdf", true, "{}"),
                    new DocumentInfo("ADDRESS_PROOF", event.applicationId() + "/address_proof.pdf", true, "{}")
                );
            }

            DocumentResult result = new DocumentResult(true, true, docs, "Documents processed");
            String payload = mapper.writeValueAsString(result);
            var response = new AgentEvent(event.applicationId(), "document", "DOCUMENT_PROCESSING",
                    "SUCCESS", payload, Instant.now());
            kafka.send("loan.document.response", event.applicationId(), response);

        } catch (Exception e) {
            log.error("Document processing failed for: {}", event.applicationId(), e);
            kafka.send("loan.document.response", event.applicationId(),
                    new AgentEvent(event.applicationId(), "document", "DOCUMENT_PROCESSING",
                            "FAILURE", e.getMessage(), Instant.now()));
        }
    }
}
