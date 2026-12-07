package com.delivery.verify.service;

import com.delivery.verify.config.AppProperties;
import com.delivery.verify.model.ProductPackage;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.Base64;
import java.util.HexFormat;
import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import org.springframework.stereotype.Service;

/**
 * Two layers:
 *  1. hash  = SHA-256 over a canonical encoding of the package facts (detects data changes)
 *  2. sig   = HMAC-SHA256(secret, packageId + ":" + hash) (proves WE issued that hash; an
 *             attacker who edits the data cannot recompute a valid signature without the key)
 */
@Service
public class SignatureService {
    private static final String HMAC = "HmacSHA256";
    private final byte[] key;

    public SignatureService(AppProperties props) {
        String secret = props.signing().secret();
        if (secret == null || secret.length() < 32) {
            throw new IllegalStateException("app.signing.secret must be at least 32 characters");
        }
        this.key = secret.getBytes(StandardCharsets.UTF_8);
    }

    /** Length-prefixed fields so "ab"+"c" can never collide with "a"+"bc". */
    public String hash(ProductPackage p) {
        StringBuilder sb = new StringBuilder();
        for (String f : new String[]{p.getId(), p.getSellerUsername(), p.getProductName(),
                p.getBatchNumber(), p.getManufacturer(), String.valueOf(p.getQuantity()),
                String.valueOf(p.getCreatedAt() == null ? "" : p.getCreatedAt().toEpochMilli())}) {
            String v = f == null ? "" : f;
            sb.append(v.length()).append(':').append(v).append('|');
        }
        try {
            byte[] d = MessageDigest.getInstance("SHA-256").digest(sb.toString().getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(d);
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }

    public String sign(String packageId, String hash) {
        try {
            Mac mac = Mac.getInstance(HMAC);
            mac.init(new SecretKeySpec(key, HMAC));
            byte[] out = mac.doFinal((packageId + ":" + hash).getBytes(StandardCharsets.UTF_8));
            return Base64.getUrlEncoder().withoutPadding().encodeToString(out);
        } catch (Exception e) {
            throw new IllegalStateException(e);
        }
    }

    public boolean constantTimeEquals(String a, String b) {
        if (a == null || b == null) return false;
        return MessageDigest.isEqual(a.getBytes(StandardCharsets.UTF_8), b.getBytes(StandardCharsets.UTF_8));
    }
}
