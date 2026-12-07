package com.delivery.verify.security;

import static org.assertj.core.api.Assertions.assertThat;

import com.delivery.verify.TestSupport;
import com.delivery.verify.config.AppProperties;
import com.delivery.verify.model.Role;
import org.junit.jupiter.api.Test;

class JwtServiceTest {
    private final JwtService jwt = new JwtService(TestSupport.props());

    @Test
    void roundTrip() {
        var u = jwt.parse(jwt.issue("alice", Role.SELLER));
        assertThat(u).contains(new AuthenticatedUser("alice", Role.SELLER));
    }

    @Test
    void rejectsTamperedToken() {
        String t = jwt.issue("alice", Role.CUSTOMER);
        String bad = t.substring(0, t.length() - 3) + (t.endsWith("AAA") ? "BBB" : "AAA");
        assertThat(jwt.parse(bad)).isEmpty();
    }

    @Test
    void rejectsTokenSignedWithOtherKey() {
        JwtService other = new JwtService(new AppProperties(
                new AppProperties.Jwt("a-completely-different-secret-0123456789abc", 60), TestSupport.props().signing(), "x"));
        assertThat(jwt.parse(other.issue("mallory", Role.SELLER))).isEmpty();
    }

    @Test
    void rejectsExpiredToken() {
        JwtService shortLived = new JwtService(new AppProperties(
                new AppProperties.Jwt(TestSupport.JWT, -1), TestSupport.props().signing(), "x"));
        assertThat(jwt.parse(shortLived.issue("alice", Role.SELLER))).isEmpty();
    }

    @Test
    void rejectsGarbage() {
        assertThat(jwt.parse("not-a-jwt")).isEmpty();
    }
}
