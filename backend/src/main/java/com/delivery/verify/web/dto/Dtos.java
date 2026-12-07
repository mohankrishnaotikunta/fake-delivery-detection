package com.delivery.verify.web.dto;

import com.delivery.verify.model.*;
import jakarta.validation.constraints.*;
import java.time.Instant;

public final class Dtos {
    private Dtos() {}

    public record RegisterRequest(
            @NotBlank @Size(min = 3, max = 40) @Pattern(regexp = "[A-Za-z0-9_.-]+") String username,
            @NotBlank @Size(min = 8, max = 100) String password,
            @NotNull Role role) {}
    public record LoginRequest(@NotBlank String username, @NotBlank String password) {}
    public record AuthResponse(String token, String username, Role role) {}

    public record CreatePackageRequest(
            @NotBlank @Size(max = 120) String productName,
            @NotBlank @Size(max = 60) String batchNumber,
            @NotBlank @Size(max = 120) String manufacturer,
            @Min(1) @Max(100000) int quantity) {}
    public record PackageResponse(String id, String productName, String batchNumber, String manufacturer,
                                  int quantity, Instant createdAt, PackageStatus status, String qrPayload) {}

    public record ScanRequest(@NotBlank @Size(max = 500) String qrPayload) {}
    public record ScanResponse(Verdict verdict, String reason, String packageId) {}

    public record AuditResponse(String id, String packageId, String scannedBy, Role scannerRole,
                                ScanStage stage, Verdict verdict, String reason, Instant timestamp) {
        public static AuditResponse of(AuditEvent e) {
            return new AuditResponse(e.getId(), e.getPackageId(), e.getScannedBy(), e.getScannerRole(),
                    e.getStage(), e.getVerdict(), e.getReason(), e.getTimestamp());
        }
    }
}
