package com.backendbadi.delivery;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.backendbadi.delivery.client.DeliveryPartnerClient;
import com.backendbadi.delivery.controller.DeliveryController;
import com.backendbadi.delivery.exception.DeliveryNotFoundException;
import com.backendbadi.delivery.exception.PartnerUnavailableException;
import com.backendbadi.delivery.model.PartnerBookingRequest;
import com.backendbadi.delivery.model.PartnerDelivery;

import org.junit.jupiter.api.Test;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

/** Our own API, with the partner client mocked. */
@WebMvcTest(DeliveryController.class)
class DeliveryControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private DeliveryPartnerClient partnerClient;

    @Test
    void bookingReturns201WithLocation() throws Exception {
        given(partnerClient.bookDelivery(any(PartnerBookingRequest.class)))
                .willReturn(new PartnerDelivery("QR-101", 1L, "Raju", 25, "RIDER_ASSIGNED"));

        mockMvc.perform(post("/api/deliveries")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"orderId":1,"customerName":"Ravi","address":"Ameerpet, Hyderabad"}
                                """))
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", "/api/deliveries/QR-101"))
                .andExpect(jsonPath("$.riderName").value("Raju"));
    }

    @Test
    void invalidRequestReturns400() throws Exception {
        mockMvc.perform(post("/api/deliveries")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"orderId":null,"customerName":"","address":""}
                                """))
                .andExpect(status().isBadRequest());
    }

    @Test
    void unknownDeliveryReturns404() throws Exception {
        given(partnerClient.trackDelivery("QR-999"))
                .willThrow(new DeliveryNotFoundException("/partner-api/v1/deliveries/QR-999"));

        mockMvc.perform(get("/api/deliveries/QR-999"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.title").value("Delivery not found"));
    }

    @Test
    void partnerDownReturns503() throws Exception {
        given(partnerClient.availableRiders()).willThrow(new PartnerUnavailableException("Read timed out"));

        mockMvc.perform(get("/api/deliveries/riders"))
                .andExpect(status().isServiceUnavailable())
                .andExpect(jsonPath("$.title").value("Delivery partner unavailable"));
    }
}
