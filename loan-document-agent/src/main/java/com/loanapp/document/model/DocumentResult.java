package com.loanapp.document.model;

import java.util.List;

public record DocumentResult(
    boolean allDocumentsReceived,
    boolean ocrCompleted,
    List<DocumentInfo> documents,
    String remarks
) {
    public record DocumentInfo(String type, String s3Key, boolean validated, String extractedData) {}
}
