package com.delivery.verify.service;

import com.delivery.verify.model.*;
import com.delivery.verify.repo.AuditEventRepository;
import com.delivery.verify.repo.PackageRepository;
import java.time.Instant;
import java.util.List;
import org.springframework.stereotype.Service;

/** Verifies, advances package status on genuine scans, and ALWAYS writes an audit event. */
@Service
public class ScanService {
    private final VerificationService verification;
    private final PackageRepository packages;
    private final AuditEventRepository audit;

    public ScanService(VerificationService verification, PackageRepository packages, AuditEventRepository audit) {
        this.verification = verification;
        this.packages = packages;
        this.audit = audit;
    }

    public static ScanStage stageFor(Role role) {
        return switch (role) {
            case DELIVERY_AGENT -> ScanStage.IN_TRANSIT;
            case CUSTOMER -> ScanStage.ARRIVAL;
            case SELLER -> throw new IllegalArgumentException("Sellers do not scan");
        };
    }

    public VerificationResult scan(String rawQr, String username, Role role, String ip) {
        ScanStage stage = stageFor(role);
        VerificationResult result = verification.verify(rawQr);
        if (result.packageId() != null) {
            packages.findById(result.packageId()).ifPresent(p -> {
                // Only flag when the stored record itself fails its hash; a forged QR must not be able to flag real packages.
                PackageStatus next = "HASH_MISMATCH".equals(result.reason()) ? PackageStatus.FLAGGED
                        : result.verdict() == Verdict.TAMPERED ? p.getStatus()
                        : stage == ScanStage.ARRIVAL ? PackageStatus.DELIVERED
                        : p.getStatus() == PackageStatus.DELIVERED ? PackageStatus.DELIVERED : PackageStatus.IN_TRANSIT;
                if (next != p.getStatus()) { p.setStatus(next); packages.save(p); }
            });
        }
        audit.save(new AuditEvent(result.packageId(), username, role, stage,
                result.verdict(), result.reason(), ip, Instant.now()));
        return result;
    }

    public List<AuditEvent> auditFor(String username, Role role) {
        if (role == Role.SELLER) {
            List<String> ids = packages.findBySellerUsernameOrderByCreatedAtDesc(username)
                    .stream().map(ProductPackage::getId).toList();
            return audit.findByPackageIdInOrderByTimestampDesc(ids);
        }
        return audit.findByScannedByOrderByTimestampDesc(username);
    }
}
