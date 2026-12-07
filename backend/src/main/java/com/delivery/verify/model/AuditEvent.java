package com.delivery.verify.model;

import java.time.Instant;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;

/** Append-only record of every scan, genuine or not. There is deliberately no update/delete API. */
@Document("audit_events")
public class AuditEvent {
    @Id private String id;
    @Indexed private String packageId;
    private String scannedBy;
    private Role scannerRole;
    private ScanStage stage;
    private Verdict verdict;
    private String reason;
    private String sourceIp;
    private Instant timestamp;

    public AuditEvent() {}
    public AuditEvent(String packageId, String scannedBy, Role scannerRole, ScanStage stage,
                      Verdict verdict, String reason, String sourceIp, Instant timestamp) {
        this.packageId = packageId; this.scannedBy = scannedBy; this.scannerRole = scannerRole;
        this.stage = stage; this.verdict = verdict; this.reason = reason;
        this.sourceIp = sourceIp; this.timestamp = timestamp;
    }
    public String getId() { return id; }
    public String getPackageId() { return packageId; }
    public String getScannedBy() { return scannedBy; }
    public Role getScannerRole() { return scannerRole; }
    public ScanStage getStage() { return stage; }
    public Verdict getVerdict() { return verdict; }
    public String getReason() { return reason; }
    public String getSourceIp() { return sourceIp; }
    public Instant getTimestamp() { return timestamp; }
}
