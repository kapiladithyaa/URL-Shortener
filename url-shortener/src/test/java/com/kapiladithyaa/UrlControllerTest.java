package com.kapiladithyaa;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;
import java.time.Instant;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class UrlControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private UrlStore store;

    @Autowired
    private UrlMappingRepository repository;

    @Test
    void shortenReturns201() throws Exception {
        mockMvc.perform(post("/shorten")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"url\":\"https://www.google.com\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.code").exists())
                .andExpect(jsonPath("$.shortUrl").exists());
    }

    @Test
    void shortenInvalidUrlReturns400() throws Exception {
        mockMvc.perform(post("/shorten")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"url\":\"hello\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").exists());
    }

    @Test
    void redirectReturns302() throws Exception {
        String code = store.shorten("https://github.com");

        mockMvc.perform(get("/" + code))
                .andExpect(status().isFound())
                .andExpect(header().string(
                        "Location",
                        "https://github.com"));
    }

    @Test
    void unknownCodeReturns404() throws Exception {
        mockMvc.perform(get("/doesnotexist"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.error").exists());
    }

    @Test
    void clicksAreCounted() throws Exception {
        String code = store.shorten("https://example.com");

        mockMvc.perform(get("/" + code));
        mockMvc.perform(get("/" + code));

        mockMvc.perform(get("/stats/" + code))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.clickCount").value(2));
    }

    @Test
    void customAliasWorks() throws Exception {
        mockMvc.perform(post("/shorten")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"url\":\"https://example.com\",\"customAlias\":\"my-link\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.code").value("my-link"));

        mockMvc.perform(get("/my-link"))
                .andExpect(status().isFound())
                .andExpect(header().string(
                        "Location",
                        "https://example.com"));
    }

    @Test
    void duplicateAliasReturns409() throws Exception {
        String body = "{\"url\":\"https://example.com\",\"customAlias\":\"taken\"}";

        mockMvc.perform(post("/shorten")
                .contentType(MediaType.APPLICATION_JSON)
                .content(body))
                .andExpect(status().isCreated());

        mockMvc.perform(post("/shorten")
                .contentType(MediaType.APPLICATION_JSON)
                .content(body))
                .andExpect(status().isConflict());
    }

    @Test
    void reservedAliasReturns400() throws Exception {
        mockMvc.perform(post("/shorten")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"url\":\"https://example.com\",\"customAlias\":\"stats\"}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void expiredLinkReturns410() throws Exception {
        String code = store.shorten(
                "https://example.org",
                null,
                1);

        UrlMapping mapping = repository.findByCode(code).orElseThrow();

        mapping.setExpiresAt(
                Instant.now().minusSeconds(10));

        mockMvc.perform(get("/" + code))
                .andExpect(status().isGone());
    }
}
