package com.delivery.verify.model;

import java.time.Instant;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;

/** The signed facts about a package. The hash and signature are computed server-side only. */
@Document("packages")
public class ProductPackage {
    @Id private String id;
    private String sellerUsername;
    private String productName;
    private String batchNumber;
    private String manufacturer;
    private int quantity;
    private Instant createdAt;
    private String packageHash;
    private String signature;
    private PackageStatus status = PackageStatus.CREATED;

    public ProductPackage() {}

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }
    public String getSellerUsername() { return sellerUsername; }
    public void setSellerUsername(String v) { this.sellerUsername = v; }
    public String getProductName() { return productName; }
    public void setProductName(String v) { this.productName = v; }
    public String getBatchNumber() { return batchNumber; }
    public void setBatchNumber(String v) { this.batchNumber = v; }
    public String getManufacturer() { return manufacturer; }
    public void setManufacturer(String v) { this.manufacturer = v; }
    public int getQuantity() { return quantity; }
    public void setQuantity(int v) { this.quantity = v; }
    public Instant getCreatedAt() { return createdAt; }
    public void setCreatedAt(Instant v) { this.createdAt = v; }
    public String getPackageHash() { return packageHash; }
    public void setPackageHash(String v) { this.packageHash = v; }
    public String getSignature() { return signature; }
    public void setSignature(String v) { this.signature = v; }
    public PackageStatus getStatus() { return status; }
    public void setStatus(PackageStatus v) { this.status = v; }
}
