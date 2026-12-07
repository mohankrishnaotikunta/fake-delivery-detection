package com.delivery.verify.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;

import com.delivery.verify.TestSupport;
import com.delivery.verify.model.ProductPackage;
import com.delivery.verify.model.Verdict;
import com.delivery.verify.repo.PackageRepository;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class VerificationServiceTest {
    @Mock PackageRepository repo;
    SignatureService sig = new SignatureService(TestSupport.props());
    VerificationService svc;
    ProductPackage pkg;

    @BeforeEach
    void setUp() {
        svc = new VerificationService(repo, sig);
        pkg = TestSupport.signedPackage(sig);
    }

    private String qr(ProductPackage p) { return new QrPayload(p.getId(), p.getPackageHash(), p.getSignature()).encode(); }

    @Test
    void genuinePackageVerifies() {
        when(repo.findById("pkg-1")).thenReturn(Optional.of(pkg));
        VerificationResult r = svc.verify(qr(pkg));
        assertThat(r.verdict()).isEqualTo(Verdict.GENUINE);
    }

    @Test
    void malformedQrIsTampered() {
        assertThat(svc.verify("garbage").reason()).isEqualTo("MALFORMED_QR");
    }

    @Test
    void forgedSignatureIsTampered() {
        String forged = new QrPayload("pkg-1", pkg.getPackageHash(), "AAAA").encode();
        VerificationResult r = svc.verify(forged);
        assertThat(r.verdict()).isEqualTo(Verdict.TAMPERED);
        assertThat(r.reason()).isEqualTo("SIGNATURE_INVALID");
    }

    @Test
    void counterfeitWithOwnHashButNoKeyIsTampered() {
        // Attacker invents a package + hash but cannot sign it.
        String forged = new QrPayload("fake-id", "deadbeef", "AAAA").encode();
        assertThat(svc.verify(forged).reason()).isEqualTo("SIGNATURE_INVALID");
    }

    @Test
    void validSignatureForMissingPackageIsTampered() {
        when(repo.findById("pkg-1")).thenReturn(Optional.empty());
        assertThat(svc.verify(qr(pkg)).reason()).isEqualTo("PACKAGE_NOT_FOUND");
    }

    @Test
    void alteredStoredRecordIsDetected() {
        String code = qr(pkg);                 // QR printed while data was good
        pkg.setQuantity(9999);                 // record altered afterwards
        when(repo.findById("pkg-1")).thenReturn(Optional.of(pkg));
        VerificationResult r = svc.verify(code);
        assertThat(r.verdict()).isEqualTo(Verdict.TAMPERED);
        assertThat(r.reason()).isEqualTo("HASH_MISMATCH");
    }

    @Test
    void alteredStoredHashIsDetected() {
        String code = qr(pkg);
        pkg.setPackageHash("0000");
        when(repo.findById("pkg-1")).thenReturn(Optional.of(pkg));
        assertThat(svc.verify(code).reason()).isEqualTo("HASH_MISMATCH");
    }
}
