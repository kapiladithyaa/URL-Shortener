package com.kapiladithyaa;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class DashboardTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private UrlStore store;

    @Test
    void summaryHasCounts() throws Exception {

        store.shorten("https://dash.example.com");

        mockMvc.perform(get("/dashboard/summary"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalLinks").exists())
                .andExpect(jsonPath("$.cache.hits").exists());
    }

    @Test
    void linksListContainsNewLink() throws Exception {

        store.shorten("https://dash2.example.com");

        mockMvc.perform(get("/dashboard/links"))
                .andExpect(status().isOk())
                .andExpect(
                        jsonPath("$[0].longUrl")
                                .value("https://dash2.example.com")
                );
    }
}