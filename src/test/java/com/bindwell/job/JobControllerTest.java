package com.bindwell.job;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
class JobControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Test
    void healthReturnsOk() throws Exception {
        mockMvc.perform(get("/health"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("ok"))
                .andExpect(jsonPath("$.service").value("Bindwell"));
    }

    @Test
    void createSewCoverFinishDeliverAndDeleteJob() throws Exception {
        String payload = """
                {
                  "title": "River Sketchbook",
                  "clientName": "Jordan Lee",
                  "bindingStyle": "coptic",
                  "paperType": "mixed media",
                  "pageCount": 72,
                  "dueOn": "2026-09-05",
                  "status": "QUOTED",
                  "notes": "Exposed spine.",
                  "tags": ["sketch", "gift"]
                }
                """;

        MvcResult created = mockMvc.perform(post("/api/v1/jobs")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(payload))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.title").value("River Sketchbook"))
                .andExpect(jsonPath("$.status").value("QUOTED"))
                .andExpect(jsonPath("$.bindingStyle").value("coptic"))
                .andReturn();

        JsonNode body = objectMapper.readTree(created.getResponse().getContentAsString());
        String id = body.get("id").asText();
        assertTrue(id.length() > 10);

        mockMvc.perform(post("/api/v1/jobs/" + id + "/sew"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("SEWING"));

        mockMvc.perform(post("/api/v1/jobs/" + id + "/cover"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("COVERING"));

        mockMvc.perform(post("/api/v1/jobs/" + id + "/finish"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("FINISHING"));

        mockMvc.perform(post("/api/v1/jobs/" + id + "/deliver"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("DELIVERED"));

        mockMvc.perform(put("/api/v1/jobs/" + id)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "notes": "Boxed with tissue."
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.notes").value("Boxed with tissue."));

        mockMvc.perform(delete("/api/v1/jobs/" + id))
                .andExpect(status().isNoContent());

        mockMvc.perform(get("/api/v1/jobs/" + id))
                .andExpect(status().isNotFound());
    }

    @Test
    void listSupportsFilters() throws Exception {
        mockMvc.perform(get("/api/v1/jobs")
                        .param("status", "COVERING")
                        .param("bindingStyle", "case"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.total").isNumber())
                .andExpect(jsonPath("$.items").isArray());
    }

    @Test
    void validationFailureReturnsBadRequest() throws Exception {
        MvcResult result = mockMvc.perform(post("/api/v1/jobs")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "title": "",
                                  "clientName": "Sam Ortega",
                                  "bindingStyle": "case",
                                  "paperType": "laid cream",
                                  "pageCount": 64,
                                  "dueOn": "2026-09-01",
                                  "status": "QUOTED"
                                }
                                """))
                .andExpect(status().isBadRequest())
                .andReturn();

        String detail = objectMapper.readTree(result.getResponse().getContentAsString())
                .path("detail")
                .asText()
                .toLowerCase();
        assertTrue(detail.contains("title"));
    }
}
