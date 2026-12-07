package com.investment.approval;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.web.servlet.MockMvc;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Authentication and URL-based authorization tests. Requests go through the real Spring
 * Security filter chain (stateless JWT resource server) with the subject and roles injected
 * via a mocked JWT (see {@link AbstractIntegrationTest#authedAs}).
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
    void meReturnsRolesWithoutPrefix() throws Exception {
        mockMvc.perform(get("/api/v1/me").with(authedAs("alice", "REQUESTER")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.username").value("alice"))
                .andExpect(jsonPath("$.roles[0]").value("REQUESTER"));

        mockMvc.perform(get("/api/v1/me").with(authedAs("bob", "APPROVER")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.username").value("bob"))
                .andExpect(jsonPath("$.roles[0]").value("APPROVER"));

        mockMvc.perform(get("/api/v1/me").with(authedAs("erin", "APPROVER", "REQUESTER")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.username").value("erin"))
                .andExpect(jsonPath("$.roles[0]").value("APPROVER"))
                .andExpect(jsonPath("$.roles[1]").value("REQUESTER"));
    }

    @Test
    void requesterForbiddenOnApproverEndpoint() throws Exception {
        mockMvc.perform(post("/api/v1/applications/1/decisions")
                        .with(authedAs("alice", "REQUESTER"))
                        .contentType("application/json")
                        .content("{\"decision\":\"APPROVE\"}"))
                .andExpect(status().isForbidden());
    }

    @Test
    void approverForbiddenOnRequesterEndpoint() throws Exception {
        mockMvc.perform(post("/api/v1/applications")
                        .with(authedAs("bob", "APPROVER"))
                        .contentType("application/json")
                        .content("{}"))
                .andExpect(status().isForbidden());
    }

    @Test
    void approverGets404OnMissingDecisionEndpoint() throws Exception {
        mockMvc.perform(post("/api/v1/applications/999999/decisions")
                        .with(authedAs("bob", "APPROVER"))
                        .contentType("application/json")
                        .content("{\"decision\":\"APPROVE\"}"))
                .andExpect(status().isNotFound());
    }

    @Test
    void requesterReachesApplicationsEndpoint() throws Exception {
        // alice has REQUESTER, so authorization passes; the empty body then fails validation (400), not 403.
        mockMvc.perform(post("/api/v1/applications")
                        .with(authedAs("alice", "REQUESTER"))
                        .contentType("application/json")
                        .content("{}"))
                .andExpect(status().isBadRequest());
    }
}
