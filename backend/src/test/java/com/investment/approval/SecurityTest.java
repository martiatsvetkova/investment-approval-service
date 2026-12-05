package com.investment.approval;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.web.servlet.MockMvc;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.httpBasic;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Authentication and URL-based authorization tests. Requests go through the real Spring
 * Security filter chain (stateless HTTP Basic) with demo users loaded from the database.
 *
 * <p>The decision controller is added in a later stage, so an APPROVER there reaches the
 * dispatcher and gets 404 (no handler yet). The application controller already exists, so a
 * REQUESTER posting an empty body gets 400 (validation), not 403.</p>
 */
@AutoConfigureMockMvc
class SecurityTest extends AbstractIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Test
    void unauthenticatedGets401() throws Exception {
        mockMvc.perform(get("/api/v1/me"))
                .andExpect(status().isUnauthorized())
                .andExpect(content().contentTypeCompatibleWith("application/problem+json"))
                .andExpect(jsonPath("$.status").value(401));
    }

    @Test
    void wrongPasswordGets401() throws Exception {
        mockMvc.perform(get("/api/v1/me").with(httpBasic("alice", "wrong")))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void meReturnsRolesWithoutPrefix() throws Exception {
        mockMvc.perform(get("/api/v1/me").with(httpBasic("alice", "password")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.username").value("alice"))
                .andExpect(jsonPath("$.roles[0]").value("REQUESTER"));

        mockMvc.perform(get("/api/v1/me").with(httpBasic("bob", "password")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.username").value("bob"))
                .andExpect(jsonPath("$.roles[0]").value("APPROVER"));

        mockMvc.perform(get("/api/v1/me").with(httpBasic("erin", "password")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.username").value("erin"))
                .andExpect(jsonPath("$.roles[0]").value("APPROVER"))
                .andExpect(jsonPath("$.roles[1]").value("REQUESTER"));
    }

    @Test
    void requesterForbiddenOnApproverEndpoint() throws Exception {
        mockMvc.perform(post("/api/v1/applications/1/decisions")
                        .with(httpBasic("alice", "password"))
                        .contentType("application/json")
                        .content("{\"decision\":\"APPROVE\"}"))
                .andExpect(status().isForbidden());
    }

    @Test
    void approverForbiddenOnRequesterEndpoint() throws Exception {
        mockMvc.perform(post("/api/v1/applications")
                        .with(httpBasic("bob", "password"))
                        .contentType("application/json")
                        .content("{}"))
                .andExpect(status().isForbidden());
    }

    @Test
    void approverGets404OnMissingDecisionEndpoint() throws Exception {
        mockMvc.perform(post("/api/v1/applications/1/decisions")
                        .with(httpBasic("bob", "password"))
                        .contentType("application/json")
                        .content("{\"decision\":\"APPROVE\"}"))
                .andExpect(status().isNotFound());
    }

    @Test
    void requesterReachesApplicationsEndpoint() throws Exception {
        // alice has REQUESTER, so authorization passes; the empty body then fails validation (400), not 403.
        mockMvc.perform(post("/api/v1/applications")
                        .with(httpBasic("alice", "password"))
                        .contentType("application/json")
                        .content("{}"))
                .andExpect(status().isBadRequest());
    }
}
