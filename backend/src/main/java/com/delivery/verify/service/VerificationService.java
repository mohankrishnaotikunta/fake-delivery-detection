package com.delivery.verify.service;

import com.delivery.verify.model.ProductPackage;
import com.delivery.verify.repo.PackageRepository;
import java.util.Optional;
import org.springframework.stereotype.Service;

/** Pure decision logic: no side effects, so it is trivially unit-testable. */
@Service
public class VerificationService {
    private final PackageRepository packages;
    private final SignatureService signatures;

    public VerificationService(PackageRepository packages, SignatureService signatures) {
        this.packages = packages;
        this.signatures = signatures;
    }

    public VerificationResult verify(String rawQr) {
        Optional<QrPayload> parsed = QrPayload.parse(rawQr);
        if (parsed.isEmpty()) return VerificationResult.tampered(null, "MALFORMED_QR");
        QrPayload qr = parsed.get();

        // 1. Was this QR issued by us? (forged/edited QR fails here without needing the DB)
        String expectedSig = signatures.sign(qr.packageId(), qr.hash());
        if (!signatures.constantTimeEquals(expectedSig, qr.signature())) {
            return VerificationResult.tampered(qr.packageId(), "SIGNATURE_INVALID");
        }
        // 2. Does the package exist?
        Optional<ProductPackage> found = packages.findById(qr.packageId());
        if (found.isEmpty()) return VerificationResult.tampered(qr.packageId(), "PACKAGE_NOT_FOUND");
        ProductPackage pkg = found.get();
        // 3. Do the stored facts still hash to what was signed? (detects altered records)
        String recomputed = signatures.hash(pkg);
        if (!signatures.constantTimeEquals(recomputed, qr.hash())
                || !signatures.constantTimeEquals(pkg.getPackageHash(), qr.hash())) {
            return VerificationResult.tampered(qr.packageId(), "HASH_MISMATCH");
        }
        return VerificationResult.genuine(qr.packageId());
    }
}
