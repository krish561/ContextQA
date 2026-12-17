package com.contextqa;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class DocumentApiTest {
    @Autowired MockMvc api;
    @Autowired ObjectMapper json;

    @Test
    void pdfLifecycle() throws Exception {
        var pdf = new MockMultipartFile("file", "cats.pdf", "application/pdf", IngestionPipelineTest.pdf());
        var response = api.perform(multipart("/api/documents/upload").file(pdf).param("title", "Cats"))
                .andExpect(status().isCreated()).andExpect(jsonPath("$.status").value("completed"))
                .andReturn().getResponse();
        var run = json.readTree(response.getContentAsString());
        var id = run.get("documentId").asText();
        var url = "/api/documents/" + id;
        api.perform(get(url + "/hierarchy")).andExpect(jsonPath("$.length()").value(3));
        api.perform(get(url + "/ingestion-runs")).andExpect(jsonPath("$[0].status").value("completed"));
        api.perform(get("/api/ingestion-runs/" + run.get("id").asText()))
                .andExpect(jsonPath("$.documentId").value(id));
        String body = "{\"query\":\"sleep\",\"documentId\":\"" + id + "\"}";
        api.perform(post("/api/search").contentType("application/json").content(body))
                .andExpect(jsonPath("$[0].filename").value("cats.pdf"));
        api.perform(post("/api/search/context").contentType("application/json").content(body))
                .andExpect(status().isOk()).andExpect(jsonPath("$.budget").value(2000))
                .andExpect(jsonPath("$.sources[0].citation").value("S1"))
                .andExpect(jsonPath("$.sources[0].documentId").value(id))
                .andExpect(jsonPath("$.sources[0].chunks[0].retrievalRank").value(1));
        api.perform(post("/api/search/context").contentType("application/json")
                .content("{\"query\":\"sleep\",\"budget\":0}")).andExpect(status().isBadRequest());
        api.perform(delete(url)).andExpect(status().isNoContent());
        api.perform(get(url + "/hierarchy")).andExpect(status().isNotFound());
        api.perform(post("/api/search").contentType("application/json").content(body))
                .andExpect(content().json("[]"));
    }

    @Test
    void validatesInputAndAllowsLocalFrontend() throws Exception {
        api.perform(multipart("/api/documents/upload").file("file", new byte[0]).param("title","bad"))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.detail").exists());
        api.perform(post("/api/documents").contentType("application/json").content("{\"title\":\" \"}"))
                .andExpect(status().isBadRequest());
        api.perform(options("/api/documents").header("Origin","http://localhost:5173")
                .header("Access-Control-Request-Method","GET"))
                .andExpect(header().string("Access-Control-Allow-Origin","http://localhost:5173"));
    }
}
