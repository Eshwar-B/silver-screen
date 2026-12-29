package com.bookmyshow;

import com.bookmyshow.support.IntegrationTest;
import org.junit.jupiter.api.Test;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** The description of the API can be read without a login (plan step 8.1). */
class ApiDocsTests extends IntegrationTest {

    @Test
    void describesTheApi() throws Exception {
        mvc.perform(get("/v3/api-docs")).andExpect(status().isOk())
                .andExpect(jsonPath("$.info.title").value("Silver Screen API"))
                .andExpect(jsonPath("$.servers[0].url").value("/"))
                .andExpect(jsonPath("$.paths['/bookings'].post").exists())
                .andExpect(jsonPath("$.paths['/admin/sales'].get").exists())
                .andExpect(jsonPath("$.components.securitySchemes.login").exists());
    }

    @Test
    void hasAPageToReadIt() throws Exception {
        mvc.perform(get("/swagger-ui.html")).andExpect(status().is3xxRedirection());
        mvc.perform(get("/swagger-ui/index.html")).andExpect(status().isOk());
    }
}
