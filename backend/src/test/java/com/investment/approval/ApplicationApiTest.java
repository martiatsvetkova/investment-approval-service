package com.investment.approval;

import com.investment.approval.catalog.CategoryRepository;
import com.investment.approval.catalog.CostCenterRepository;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.transaction.annotation.Transactional;

import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.hamcrest.Matchers.everyItem;
import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.is;
import static org.hamcrest.Matchers.matchesPattern;
import static org.hamcrest.Matchers.startsWith;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@AutoConfigureMockMvc
@Transactional
class ApplicationApiTest extends AbstractIntegrationTest {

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

    private String body(long categoryId, long costCenterId, String amount) {
        return "{\"title\":\"New laptops\",\"description\":\"Replacement\",\"amount\":" + amount
                + ",\"currency\":\"EUR\",\"categoryId\":" + categoryId
                + ",\"costCenterId\":" + costCenterId + "}";
    }

    @Test
    void createApplicationSetsServerSideFields() throws Exception {
        long category = categoryId("IT Equipment");
        long costCenter = costCenterId("Engineering");

        mockMvc.perform(post("/api/v1/applications")
                        .with(authedAs("alice", "REQUESTER"))
                        .contentType("application/json")
                        .content(body(category, costCenter, "2500.00")))
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", startsWith("/api/v1/applications/")))
                .andExpect(jsonPath("$.title").value("New laptops"))
                .andExpect(jsonPath("$.referenceNumber", matchesPattern("IA-\\d{4}-\\d{4,}")))
                .andExpect(jsonPath("$.status").value("PENDING"))
                .andExpect(jsonPath("$.requiredApprovals").value(3))
                .andExpect(jsonPath("$.receivedApprovals").value(0))
                .andExpect(jsonPath("$.requesterUsername").value("alice"))
                .andExpect(jsonPath("$.currency").value("EUR"));
    }

    @Test
    void createApplicationRejectsInvalidAmount() throws Exception {
        long category = categoryId("IT Equipment");
        long costCenter = costCenterId("Engineering");

        for (String amount : new String[]{"0", "-100.00", "1.234"}) {
            mockMvc.perform(post("/api/v1/applications")
                            .with(authedAs("alice", "REQUESTER"))
                            .contentType("application/json")
                            .content(body(category, costCenter, amount)))
                    .andExpect(status().isBadRequest());
        }
    }

    @Test
    void createApplicationRejectsUnsupportedCurrency() throws Exception {
        long category = categoryId("IT Equipment");
        long costCenter = costCenterId("Engineering");

        mockMvc.perform(post("/api/v1/applications")
                        .with(authedAs("alice", "REQUESTER"))
                        .contentType("application/json")
                        .content(body(category, costCenter, "100.00").replace("\"EUR\"", "\"USD\"")))
                .andExpect(status().isBadRequest());
    }

    @Test
    void createApplicationRejectsCostCenterOfAnotherCategory() throws Exception {
        long costCenter = costCenterId("Engineering"); // belongs to IT Equipment
        long otherCategory = categoryId("Software");

        mockMvc.perform(post("/api/v1/applications")
                        .with(authedAs("alice", "REQUESTER"))
                        .contentType("application/json")
                        .content(body(otherCategory, costCenter, "100.00")))
                .andExpect(status().isBadRequest());
    }

    @Test
    void referenceNumberIsGeneratedAndUnique() throws Exception {
        long category = categoryId("IT Equipment");
        long costCenter = costCenterId("Engineering");

        String first = referenceNumberOf(body(category, costCenter, "100.00"));
        String second = referenceNumberOf(body(category, costCenter, "200.00"));

        assertTrue(first.matches("IA-\\d{4}-\\d{4,}"), "unexpected format: " + first);
        assertTrue(second.matches("IA-\\d{4}-\\d{4,}"), "unexpected format: " + second);
        assertNotEquals(first, second);
    }

    private String referenceNumberOf(String requestBody) throws Exception {
        MvcResult result = mockMvc.perform(post("/api/v1/applications")
                        .with(authedAs("alice", "REQUESTER"))
                        .contentType("application/json")
                        .content(requestBody))
                .andExpect(status().isCreated())
                .andReturn();
        String body = result.getResponse().getContentAsString();
        Matcher matcher = Pattern.compile("\"referenceNumber\"\\s*:\\s*\"([^\"]+)\"").matcher(body);
        assertTrue(matcher.find(), "referenceNumber missing in response: " + body);
        return matcher.group(1);
    }

    @Test
    void listFiltersByAccess() throws Exception {
        long category = categoryId("IT Equipment");
        long costCenter = costCenterId("Engineering");

        mockMvc.perform(post("/api/v1/applications").with(authedAs("alice", "REQUESTER"))
                .contentType("application/json").content(body(category, costCenter, "1000.00")))
                .andExpect(status().isCreated());

        mockMvc.perform(post("/api/v1/applications").with(authedAs("erin", "REQUESTER"))
                .contentType("application/json").content(body(category, costCenter, "2000.00")))
                .andExpect(status().isCreated());

        // alice is a requester only -> sees only her own applications (seed included), never others'.
        mockMvc.perform(get("/api/v1/applications").with(authedAs("alice", "REQUESTER")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items[*].requesterUsername", everyItem(is("alice"))));

        // bob is an approver -> sees everyone's applications, including erin's.
        mockMvc.perform(get("/api/v1/applications").with(authedAs("bob", "APPROVER")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items[*].requesterUsername", hasItem("alice")))
                .andExpect(jsonPath("$.items[*].requesterUsername", hasItem("erin")));
    }

    @Test
    void listFiltersByStatus() throws Exception {
        long category = categoryId("IT Equipment");
        long costCenter = costCenterId("Engineering");

        mockMvc.perform(post("/api/v1/applications").with(authedAs("alice", "REQUESTER"))
                .contentType("application/json").content(body(category, costCenter, "500.00")))
                .andExpect(status().isCreated());

        mockMvc.perform(get("/api/v1/applications").with(authedAs("bob", "APPROVER"))
                        .param("status", "PENDING"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items[*].status", everyItem(is("PENDING"))));

        mockMvc.perform(get("/api/v1/applications").with(authedAs("bob", "APPROVER"))
                        .param("status", "APPROVED"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items[*].status", everyItem(is("APPROVED"))));
    }

    @Test
    void detailHiddenForOtherRequester() throws Exception {
        long category = categoryId("IT Equipment");
        long costCenter = costCenterId("Engineering");

        String location = mockMvc.perform(post("/api/v1/applications").with(authedAs("erin", "REQUESTER"))
                        .contentType("application/json").content(body(category, costCenter, "1000.00")))
                .andExpect(status().isCreated())
                .andReturn()
                .getResponse()
                .getHeader("Location");
        long id = Long.parseLong(location.substring(location.lastIndexOf('/') + 1));

        // alice (requester only) cannot see erin's application
        mockMvc.perform(get("/api/v1/applications/" + id).with(authedAs("alice", "REQUESTER")))
                .andExpect(status().isNotFound());

        // bob (approver) can see it
        mockMvc.perform(get("/api/v1/applications/" + id).with(authedAs("bob", "APPROVER")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.requesterUsername").value("erin"));
    }

    @Test
    void catalogListsCategoriesAndCostCenters() throws Exception {
        mockMvc.perform(get("/api/v1/categories").with(authedAs("alice", "REQUESTER")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].name").value("Facilities"))
                .andExpect(jsonPath("$[1].name").value("IT Equipment"))
                .andExpect(jsonPath("$[2].name").value("Software"));

        long category = categoryId("IT Equipment");
        mockMvc.perform(get("/api/v1/categories/" + category + "/cost-centers").with(authedAs("alice", "REQUESTER")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].name").value("Data Platform"))
                .andExpect(jsonPath("$[1].name").value("Engineering"));
    }
}
