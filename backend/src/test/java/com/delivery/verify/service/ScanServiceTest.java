package com.delivery.verify.service;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

import com.delivery.verify.TestSupport;
import com.delivery.verify.model.*;
import com.delivery.verify.repo.AuditEventRepository;
import com.delivery.verify.repo.PackageRepository;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class ScanServiceTest {
    @Mock PackageRepository packages;
    @Mock AuditEventRepository audit;
    SignatureService sig = new SignatureService(TestSupport.props());
    ScanService svc;
    ProductPackage pkg;
    String code;

    @BeforeEach
    void setUp() {
        svc = new ScanService(new VerificationService(packages, sig), packages, audit);
        pkg = TestSupport.signedPackage(sig);
        code = new QrPayload(pkg.getId(), pkg.getPackageHash(), pkg.getSignature()).encode();
    }

    @Test
    void agentScanMarksInTransitAndAudits() {
        when(packages.findById("pkg-1")).thenReturn(Optional.of(pkg));
        VerificationResult r = svc.scan(code, "agent1", Role.DELIVERY_AGENT, "1.2.3.4");
        assertThat(r.verdict()).isEqualTo(Verdict.GENUINE);
        assertThat(pkg.getStatus()).isEqualTo(PackageStatus.IN_TRANSIT);
        ArgumentCaptor<AuditEvent> ev = ArgumentCaptor.forClass(AuditEvent.class);
        verify(audit).save(ev.capture());
        assertThat(ev.getValue().getStage()).isEqualTo(ScanStage.IN_TRANSIT);
        assertThat(ev.getValue().getScannedBy()).isEqualTo("agent1");
    }

    @Test
    void customerScanMarksDelivered() {
        when(packages.findById("pkg-1")).thenReturn(Optional.of(pkg));
        svc.scan(code, "cust1", Role.CUSTOMER, "ip");
        assertThat(pkg.getStatus()).isEqualTo(PackageStatus.DELIVERED);
    }

    @Test
    void laterAgentScanDoesNotRegressDelivered() {
        pkg.setStatus(PackageStatus.DELIVERED);
        when(packages.findById("pkg-1")).thenReturn(Optional.of(pkg));
        svc.scan(code, "agent1", Role.DELIVERY_AGENT, "ip");
        assertThat(pkg.getStatus()).isEqualTo(PackageStatus.DELIVERED);
    }

    @Test
    void tamperedRecordFlagsPackageAndStillAudits() {
        pkg.setQuantity(1);
        when(packages.findById("pkg-1")).thenReturn(Optional.of(pkg));
        VerificationResult r = svc.scan(code, "cust1", Role.CUSTOMER, "ip");
        assertThat(r.verdict()).isEqualTo(Verdict.TAMPERED);
        assertThat(pkg.getStatus()).isEqualTo(PackageStatus.FLAGGED);
        verify(audit).save(any(AuditEvent.class));
    }

    @Test
    void forgedQrDoesNotFlagRealPackageButIsAudited() {
        String forged = new QrPayload("pkg-1", pkg.getPackageHash(), "AAAA").encode();
        when(packages.findById("pkg-1")).thenReturn(Optional.of(pkg));
        svc.scan(forged, "cust1", Role.CUSTOMER, "ip");
        assertThat(pkg.getStatus()).isEqualTo(PackageStatus.CREATED);
        verify(audit).save(any(AuditEvent.class));
    }

    @Test
    void garbageInputIsAudited() {
        VerificationResult r = svc.scan("nonsense", "cust1", Role.CUSTOMER, "ip");
        assertThat(r.verdict()).isEqualTo(Verdict.TAMPERED);
        verify(audit).save(any(AuditEvent.class));
    }

    @Test
    void sellersCannotScan() {
        assertThatThrownBy(() -> svc.scan(code, "s", Role.SELLER, "ip")).isInstanceOf(IllegalArgumentException.class);
        verifyNoInteractions(audit);
    }
}
