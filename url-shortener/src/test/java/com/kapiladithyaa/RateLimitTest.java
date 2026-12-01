package com.kapiladithyaa;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

@SpringBootTest(properties = "ratelimit.shorten.max=3")
@AutoConfigureMockMvc
class RateLimitTest {

    @Autowired
    private MockMvc mockMvc;

    @Test
    void fourthRequestReturns429() throws Exception {

        for (int i = 0; i < 3; i++) {

            mockMvc.perform(post("/shorten")
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(
                        "{\"url\":\"https://example.com/" + i + "\"}"
                    ))
                .andExpect(status().isCreated());
        }

        mockMvc.perform(post("/shorten")
                .contentType(MediaType.APPLICATION_JSON)
                .content(
                    "{\"url\":\"https://example.com/4\"}"
                ))
            .andExpect(status().isTooManyRequests())
            .andExpect(header().exists("Retry-After"));
    }
}