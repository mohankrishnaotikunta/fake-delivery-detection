package com.delivery.verify.web;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import com.delivery.verify.model.*;
import com.delivery.verify.repo.*;
import com.delivery.verify.security.JwtService;
import com.delivery.verify.service.QrPayload;
import com.delivery.verify.service.SignatureService;
import com.delivery.verify.TestSupport;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.MockMvc;

/** Full Spring Security stack with Mongo repositories mocked: tests the RBAC rules end to end. */
@SpringBootTest(properties = {
        "spring.data.mongodb.auto-index-creation=false",
        "app.signing.secret=" + TestSupport.SIGNING,
        "app.jwt.secret=" + TestSupport.JWT})
@AutoConfigureMockMvc
class ApiSecurityTest {
    @Autowired MockMvc mvc;
    @Autowired JwtService jwt;
    @Autowired SignatureService sig;
    @Autowired PasswordEncoder encoder;
    @MockBean UserRepository users;
    @MockBean PackageRepository packages;
    @MockBean AuditEventRepository audit;

    private String bearer(String user, Role role) { return "Bearer " + jwt.issue(user, role); }
    private static final String PKG_BODY = "{\"productName\":\"Pen\",\"batchNumber\":\"B1\",\"manufacturer\":\"Acme\",\"quantity\":5}";

    @Test
    void protectedEndpointsRequireAuthentication() throws Exception {
        mvc.perform(get("/api/packages")).andExpect(status().isUnauthorized());
        mvc.perform(post("/api/scans").contentType(MediaType.APPLICATION_JSON).content("{\"qrPayload\":\"x\"}"))
                .andExpect(status().isUnauthorized());
        mvc.perform(get("/api/audit")).andExpect(status().isUnauthorized());
    }

    @Test
    void invalidTokenIsRejected() throws Exception {
        mvc.perform(get("/api/packages").header("Authorization", "Bearer abc.def.ghi")).andExpect(status().isUnauthorized());
    }

    @Test
    void onlySellersCreatePackages() throws Exception {
        when(packages.save(any(ProductPackage.class))).thenAnswer(i -> i.getArgument(0));
        mvc.perform(post("/api/packages").header("Authorization", bearer("s", Role.SELLER))
                .contentType(MediaType.APPLICATION_JSON).content(PKG_BODY))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.qrPayload").value(org.hamcrest.Matchers.startsWith("DVS1.")));
        for (Role r : new Role[]{Role.CUSTOMER, Role.DELIVERY_AGENT}) {
            mvc.perform(post("/api/packages").header("Authorization", bearer("x", r))
                    .contentType(MediaType.APPLICATION_JSON).content(PKG_BODY)).andExpect(status().isForbidden());
        }
    }

    @Test
    void sellersCannotScan() throws Exception {
        mvc.perform(post("/api/scans").header("Authorization", bearer("s", Role.SELLER))
                .contentType(MediaType.APPLICATION_JSON).content("{\"qrPayload\":\"x\"}")).andExpect(status().isForbidden());
    }

    @Test
    void customerScanOfGenuinePackageIsGenuine() throws Exception {
        ProductPackage p = TestSupport.signedPackage(sig);
        when(packages.findById("pkg-1")).thenReturn(Optional.of(p));
        String qr = new QrPayload(p.getId(), p.getPackageHash(), p.getSignature()).encode();
        mvc.perform(post("/api/scans").header("Authorization", bearer("c", Role.CUSTOMER))
                .contentType(MediaType.APPLICATION_JSON).content("{\"qrPayload\":\"" + qr + "\"}"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.verdict").value("GENUINE"));
    }

    @Test
    void forgedQrReturnsTampered() throws Exception {
        mvc.perform(post("/api/scans").header("Authorization", bearer("a", Role.DELIVERY_AGENT))
                .contentType(MediaType.APPLICATION_JSON).content("{\"qrPayload\":\"DVS1.pkg-1.abcd.forged\"}"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.verdict").value("TAMPERED"));
    }

    @Test
    void blankScanPayloadIsBadRequest() throws Exception {
        mvc.perform(post("/api/scans").header("Authorization", bearer("a", Role.DELIVERY_AGENT))
                .contentType(MediaType.APPLICATION_JSON).content("{\"qrPayload\":\"\"}")).andExpect(status().isBadRequest());
    }

    @Test
    void sellerCannotFetchQrOfSomeoneElsesPackage() throws Exception {
        ProductPackage p = TestSupport.signedPackage(sig);   // owned by seller1
        when(packages.findById("pkg-1")).thenReturn(Optional.of(p));
        mvc.perform(get("/api/packages/pkg-1/qr").header("Authorization", bearer("seller2", Role.SELLER)))
                .andExpect(status().isNotFound());
        mvc.perform(get("/api/packages/pkg-1/qr").header("Authorization", bearer("seller1", Role.SELLER)))
                .andExpect(status().isOk()).andExpect(content().contentType(MediaType.IMAGE_PNG));
    }

    @Test
    void registerThenLoginFlow() throws Exception {
        when(users.existsByUsername("newuser")).thenReturn(false);
        when(users.save(any(UserAccount.class))).thenAnswer(i -> i.getArgument(0));
        mvc.perform(post("/api/auth/register").contentType(MediaType.APPLICATION_JSON)
                .content("{\"username\":\"newuser\",\"password\":\"password123\",\"role\":\"CUSTOMER\"}"))
                .andExpect(status().isCreated()).andExpect(jsonPath("$.token").isNotEmpty());

        when(users.findByUsername("newuser")).thenReturn(Optional.of(
                new UserAccount("newuser", encoder.encode("password123"), Role.CUSTOMER)));
        mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                .content("{\"username\":\"newuser\",\"password\":\"password123\"}")).andExpect(status().isOk());
        mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                .content("{\"username\":\"newuser\",\"password\":\"wrongpass\"}")).andExpect(status().isUnauthorized());
        mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                .content("{\"username\":\"ghost\",\"password\":\"password123\"}")).andExpect(status().isUnauthorized());
    }

    @Test
    void registerRejectsWeakPasswordAndDuplicate() throws Exception {
        mvc.perform(post("/api/auth/register").contentType(MediaType.APPLICATION_JSON)
                .content("{\"username\":\"abc\",\"password\":\"short\",\"role\":\"SELLER\"}")).andExpect(status().isBadRequest());
        when(users.existsByUsername("taken")).thenReturn(true);
        mvc.perform(post("/api/auth/register").contentType(MediaType.APPLICATION_JSON)
                .content("{\"username\":\"taken\",\"password\":\"password123\",\"role\":\"SELLER\"}")).andExpect(status().isConflict());
    }

    @Test
    void auditForCustomerQueriesOwnEventsOnly() throws Exception {
        when(audit.findByScannedByOrderByTimestampDesc("c")).thenReturn(List.of());
        mvc.perform(get("/api/audit").header("Authorization", bearer("c", Role.CUSTOMER)))
                .andExpect(status().isOk()).andExpect(content().json("[]"));
    }
}
