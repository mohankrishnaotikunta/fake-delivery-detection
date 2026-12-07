package com.delivery.verify.service;

import static org.assertj.core.api.Assertions.*;

import com.delivery.verify.TestSupport;
import com.delivery.verify.config.AppProperties;
import com.delivery.verify.model.ProductPackage;
import org.junit.jupiter.api.Test;

class SignatureServiceTest {
    private final SignatureService s = new SignatureService(TestSupport.props());

    @Test
    void hashIsDeterministic() {
        assertThat(s.hash(TestSupport.signedPackage(s))).isEqualTo(s.hash(TestSupport.signedPackage(s)));
    }

    @Test
    void changingAnyFieldChangesHash() {
        ProductPackage base = TestSupport.signedPackage(s);
        String h = s.hash(base);
        base.setQuantity(11);
        assertThat(s.hash(base)).isNotEqualTo(h);
        base.setQuantity(10);
        base.setBatchNumber("B-101");
        assertThat(s.hash(base)).isNotEqualTo(h);
    }

    @Test
    void fieldBoundariesCannotCollide() {
        ProductPackage a = TestSupport.signedPackage(s);
        ProductPackage b = TestSupport.signedPackage(s);
        a.setProductName("ab"); a.setBatchNumber("c");
        b.setProductName("a");  b.setBatchNumber("bc");
        assertThat(s.hash(a)).isNotEqualTo(s.hash(b));
    }

    @Test
    void signatureDependsOnKeyAndInputs() {
        SignatureService other = new SignatureService(new AppProperties(
                TestSupport.props().jwt(), new AppProperties.Signing("another-signing-secret-0123456789abcdef"), "x"));
        assertThat(s.sign("id", "hash")).isNotEqualTo(other.sign("id", "hash"));
        assertThat(s.sign("id", "hash")).isNotEqualTo(s.sign("id2", "hash"));
    }

    @Test
    void rejectsWeakSecret() {
        assertThatThrownBy(() -> new SignatureService(new AppProperties(
                TestSupport.props().jwt(), new AppProperties.Signing("short"), "x")))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    void constantTimeEqualsHandlesNull() {
        assertThat(s.constantTimeEquals(null, "a")).isFalse();
        assertThat(s.constantTimeEquals("a", "a")).isTrue();
    }
}
