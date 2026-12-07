package com.delivery.verify.service;

import com.delivery.verify.model.Verdict;

public record VerificationResult(Verdict verdict, String reason, String packageId) {
    public static VerificationResult genuine(String id) { return new VerificationResult(Verdict.GENUINE, "OK", id); }
    public static VerificationResult tampered(String id, String reason) { return new VerificationResult(Verdict.TAMPERED, reason, id); }
}
