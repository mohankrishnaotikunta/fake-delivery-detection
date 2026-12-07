package com.delivery.verify.service;

import com.delivery.verify.model.PackageStatus;
import com.delivery.verify.model.ProductPackage;
import com.delivery.verify.repo.PackageRepository;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.UUID;
import org.springframework.stereotype.Service;

@Service
public class PackageService {
    private final PackageRepository repo;
    private final SignatureService signatures;

    public PackageService(PackageRepository repo, SignatureService signatures) {
        this.repo = repo;
        this.signatures = signatures;
    }

    public ProductPackage create(String seller, String productName, String batch, String manufacturer, int qty) {
        ProductPackage p = new ProductPackage();
        p.setId(UUID.randomUUID().toString());
        p.setSellerUsername(seller);
        p.setProductName(productName.trim());
        p.setBatchNumber(batch.trim());
        p.setManufacturer(manufacturer.trim());
        p.setQuantity(qty);
        // Millisecond precision so the value survives the Mongo round-trip unchanged.
        p.setCreatedAt(Instant.now().truncatedTo(ChronoUnit.MILLIS));
        p.setPackageHash(signatures.hash(p));
        p.setSignature(signatures.sign(p.getId(), p.getPackageHash()));
        p.setStatus(PackageStatus.CREATED);
        return repo.save(p);
    }

    public List<ProductPackage> listFor(String seller) {
        return repo.findBySellerUsernameOrderByCreatedAtDesc(seller);
    }

    public QrPayload qrFor(ProductPackage p) {
        return new QrPayload(p.getId(), p.getPackageHash(), p.getSignature());
    }
}
