package com.investment.approval;

import com.investment.approval.catalog.CategoryRepository;
import com.investment.approval.catalog.CostCenterRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.httpBasic;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@AutoConfigureMockMvc
@Transactional
class DecisionApiTest extends AbstractIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private CategoryRepository categories;

    @Autowired
    private CostCenterRepository costCenters;

    private long categoryId(String name) {
        return categories.findAll().stream()
                .filter(c -> name.equals(c.getName()))
                .findFirst()
                .orElseThrow()
                .getId();
    }

    private long costCenterId(String name) {
        return costCenters.findAll().stream()
                .filter(c -> name.equals(c.getName()))
                .findFirst()
                .orElseThrow()
                .getId();
    }

    private long createApplication(String requester, String amount) throws Exception {
        long category = categoryId("IT Equipment");
        long costCenter = costCenterId("Engineering");
        String body = "{\"title\":\"Test\",\"description\":\"d\",\"amount\":" + amount
                + ",\"currency\":\"EUR\",\"categoryId\":" + category + ",\"costCenterId\":" + costCenter + "}";
        String location = mockMvc.perform(post("/api/v1/applications")
                        .with(httpBasic(requester, "password"))
                        .contentType("application/json")
                        .content(body))
                .andExpect(status().isCreated())
                .andReturn()
                .getResponse()
                .getHeader("Location");
        return Long.parseLong(location.substring(location.lastIndexOf('/') + 1));
    }

    @Test
    void approveBelowThresholdStaysPending() throws Exception {
        long id = createApplication("alice", "2500.00"); // needs 3 approvals

        mockMvc.perform(post("/api/v1/applications/" + id + "/decisions")
                        .with(httpBasic("bob", "password"))
                        .contentType("application/json")
                        .content("{\"decision\":\"APPROVE\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("PENDING"))
                .andExpect(jsonPath("$.receivedApprovals").value(1));
    }

    @Test
    void approveReachingThresholdFinalizesApproved() throws Exception {
        long id = createApplication("alice", "1000.00"); // needs 1 approval

        mockMvc.perform(post("/api/v1/applications/" + id + "/decisions")
                        .with(httpBasic("bob", "password"))
                        .contentType("application/json")
                        .content("{\"decision\":\"APPROVE\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("APPROVED"))
                .andExpect(jsonPath("$.receivedApprovals").value(1))
                .andExpect(jsonPath("$.finalizedAt").isNotEmpty());
    }

    @Test
    void rejectFinalizesRejected() throws Exception {
        long id = createApplication("alice", "1000.00");

        mockMvc.perform(post("/api/v1/applications/" + id + "/decisions")
                        .with(httpBasic("bob", "password"))
                        .contentType("application/json")
                        .content("{\"decision\":\"REJECT\",\"comment\":\"Too expensive\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("REJECTED"));
    }

    @Test
    void duplicateDecisionConflict() throws Exception {
        long id = createApplication("alice", "2000.00"); // needs 2 approvals

        mockMvc.perform(post("/api/v1/applications/" + id + "/decisions")
                        .with(httpBasic("bob", "password"))
                        .contentType("application/json")
                        .content("{\"decision\":\"APPROVE\"}"))
                .andExpect(status().isOk());

        mockMvc.perform(post("/api/v1/applications/" + id + "/decisions")
                        .with(httpBasic("bob", "password"))
                        .contentType("application/json")
                        .content("{\"decision\":\"APPROVE\"}"))
                .andExpect(status().isConflict());
    }

    @Test
    void userHasDecidedFlagReflectsVote() throws Exception {
        long id = createApplication("alice", "2000.00"); // needs 2 approvals

        // Nobody has voted yet.
        mockMvc.perform(get("/api/v1/applications").with(httpBasic("bob", "password")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items[0].userHasDecided").value(false));

        // Bob approves; the decision response marks him as having decided.
        mockMvc.perform(post("/api/v1/applications/" + id + "/decisions")
                        .with(httpBasic("bob", "password"))
                        .contentType("application/json")
                        .content("{\"decision\":\"APPROVE\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.userHasDecided").value(true));

        // Bob sees his decision in the list; Carol (another approver) does not.
        mockMvc.perform(get("/api/v1/applications").with(httpBasic("bob", "password")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items[0].userHasDecided").value(true));

        mockMvc.perform(get("/api/v1/applications").with(httpBasic("carol", "password")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items[0].userHasDecided").value(false));
    }

    @Test
    void decisionAfterFinalConflict() throws Exception {
        long id = createApplication("alice", "1000.00");

        mockMvc.perform(post("/api/v1/applications/" + id + "/decisions")
                        .with(httpBasic("bob", "password"))
                        .contentType("application/json")
                        .content("{\"decision\":\"APPROVE\"}"))
                .andExpect(status().isOk());

        mockMvc.perform(post("/api/v1/applications/" + id + "/decisions")
                        .with(httpBasic("carol", "password"))
                        .contentType("application/json")
                        .content("{\"decision\":\"APPROVE\"}"))
                .andExpect(status().isConflict());
    }

    @Test
    void selfApprovalForbidden() throws Exception {
        long id = createApplication("erin", "1000.00"); // erin is REQUESTER + APPROVER

        mockMvc.perform(post("/api/v1/applications/" + id + "/decisions")
                        .with(httpBasic("erin", "password"))
                        .contentType("application/json")
                        .content("{\"decision\":\"APPROVE\"}"))
                .andExpect(status().isForbidden());
    }

    @Test
    void decisionOnMissingApplicationNotFound() throws Exception {
        mockMvc.perform(post("/api/v1/applications/999999/decisions")
                        .with(httpBasic("bob", "password"))
                        .contentType("application/json")
                        .content("{\"decision\":\"APPROVE\"}"))
                .andExpect(status().isNotFound());
    }
}
