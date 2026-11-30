package com.backendbadi.delivery;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.backendbadi.delivery.partner.FakePartnerApiController;

import org.junit.jupiter.api.Test;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.MockMvc;

/** The fake partner behaves like a real secured API. */
@WebMvcTest(FakePartnerApiController.class)
@TestPropertySource(properties = "fake-partner.api-key=test-key")
class FakePartnerApiControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Test
    void missingApiKeyIsRejected() throws Exception {
        mockMvc.perform(get("/partner-api/v1/riders")).andExpect(status().isUnauthorized());
    }

    @Test
    void bookingWithApiKeyAssignsARider() throws Exception {
        mockMvc.perform(post("/partner-api/v1/deliveries")
                        .header("X-Api-Key", "test-key")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"orderId":1,"customerName":"Ravi","address":"Ameerpet"}
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.deliveryId").value("QR-101"))
                .andExpect(jsonPath("$.status").value("RIDER_ASSIGNED"));
    }
}
