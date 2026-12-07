package com.delivery.verify.web;

import com.delivery.verify.security.AuthenticatedUser;
import com.delivery.verify.service.ScanService;
import com.delivery.verify.service.VerificationResult;
import com.delivery.verify.web.dto.Dtos.*;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController
public class ScanController {
    private final ScanService scans;

    public ScanController(ScanService scans) { this.scans = scans; }

    @PostMapping("/api/scans")
    public ScanResponse scan(@Valid @RequestBody ScanRequest r, @AuthenticationPrincipal AuthenticatedUser u,
                             HttpServletRequest http) {
        VerificationResult res = scans.scan(r.qrPayload(), u.username(), u.role(), http.getRemoteAddr());
        return new ScanResponse(res.verdict(), res.reason(), res.packageId());
    }

    @GetMapping("/api/audit")
    public List<AuditResponse> audit(@AuthenticationPrincipal AuthenticatedUser u) {
        return scans.auditFor(u.username(), u.role()).stream().map(AuditResponse::of).toList();
    }
}
