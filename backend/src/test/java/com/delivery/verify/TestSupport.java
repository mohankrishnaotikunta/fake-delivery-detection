package com.delivery.verify;

import com.delivery.verify.config.AppProperties;
import com.delivery.verify.model.ProductPackage;
import com.delivery.verify.service.SignatureService;
import java.time.Instant;

public final class TestSupport {
    private TestSupport() {}

    public static final String SIGNING = "test-signing-secret-0123456789abcdef-xyz";
    public static final String JWT = "test-jwt-secret-0123456789abcdef-xyz-123";

    public static AppProperties props() {
        return new AppProperties(new AppProperties.Jwt(JWT, 60), new AppProperties.Signing(SIGNING), "http://localhost:5173");
    }

    public static ProductPackage signedPackage(SignatureService s) {
        ProductPackage p = new ProductPackage();
        p.setId("pkg-1");
        p.setSellerUsername("seller1");
        p.setProductName("Insulin Pen");
        p.setBatchNumber("B-100");
        p.setManufacturer("Acme Pharma");
        p.setQuantity(10);
        p.setCreatedAt(Instant.parse("2026-01-01T00:00:00Z"));
        p.setPackageHash(s.hash(p));
        p.setSignature(s.sign(p.getId(), p.getPackageHash()));
        return p;
    }
}
