package com.minispring.demo;

import com.minispring.annotations.Component;
import com.minispring.annotations.Inject;

/**
 * Field injection demo (optional feature).
 */
@Component
public class AuditService {
    @Inject
    private AuditLogger auditLogger;

    public void record(String action) {
        auditLogger.log(action);
    }
}

