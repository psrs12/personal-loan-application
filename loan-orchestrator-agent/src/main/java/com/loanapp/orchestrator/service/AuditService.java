package com.loanapp.orchestrator.service;

import com.loanapp.orchestrator.model.AuditLog;
import com.loanapp.orchestrator.model.ApplicationState;
import jakarta.persistence.EntityManager;
import jakarta.transaction.Transactional;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Service;

@Service
public class AuditService {

    private final EntityManager em;
    private final KafkaTemplate<String, Object> kafka;

    public AuditService(EntityManager em, KafkaTemplate<String, Object> kafka) {
        this.em = em;
        this.kafka = kafka;
    }

    @Transactional
    public void log(String applicationId, String action, String agent,
                    ApplicationState from, ApplicationState to, String payload) {
        var audit = new AuditLog();
        audit.setApplicationId(applicationId);
        audit.setAction(action);
        audit.setAgent(agent);
        audit.setFromState(from);
        audit.setToState(to);
        audit.setPayload(payload);
        audit.setPerformedBy("orchestrator");
        em.persist(audit);

        kafka.send("loan.audit.events", applicationId, audit);
    }
}
