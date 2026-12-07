package com.delivery.verify.service;

import java.util.Optional;

/** QR text format: DVS1.{packageId}.{hash}.{signature}. Hash is hex, signature base64url: no dots inside. */
public record QrPayload(String packageId, String hash, String signature) {
    public static final String PREFIX = "DVS1";

    public String encode() { return String.join(".", PREFIX, packageId, hash, signature); }

    public static Optional<QrPayload> parse(String raw) {
        if (raw == null) return Optional.empty();
        String[] parts = raw.trim().split("\\.");
        if (parts.length != 4 || !PREFIX.equals(parts[0])) return Optional.empty();
        for (int i = 1; i < 4; i++) if (parts[i].isBlank()) return Optional.empty();
        return Optional.of(new QrPayload(parts[1], parts[2], parts[3]));
    }
}
