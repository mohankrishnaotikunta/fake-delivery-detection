package com.delivery.verify.service;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

class QrPayloadTest {
    @Test
    void roundTrips() {
        QrPayload p = new QrPayload("id-1", "abc123", "sig_-x");
        assertThat(QrPayload.parse(p.encode())).contains(p);
    }

    @Test
    void rejectsMalformed() {
        assertThat(QrPayload.parse(null)).isEmpty();
        assertThat(QrPayload.parse("")).isEmpty();
        assertThat(QrPayload.parse("DVS1.a.b")).isEmpty();
        assertThat(QrPayload.parse("XXX1.a.b.c")).isEmpty();
        assertThat(QrPayload.parse("DVS1.a..c")).isEmpty();
        assertThat(QrPayload.parse("DVS1.a.b.c.d")).isEmpty();
    }
}
