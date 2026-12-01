package com.backendbadi.delivery;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.content;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.header;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withException;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withServerError;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withStatus;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

import java.net.SocketTimeoutException;
import java.util.List;

import com.backendbadi.delivery.client.DeliveryPartnerApi;
import com.backendbadi.delivery.config.PartnerClientConfig;
import com.backendbadi.delivery.exception.DeliveryNotFoundException;
import com.backendbadi.delivery.exception.PartnerUnavailableException;
import com.backendbadi.delivery.model.PartnerBookingRequest;
import com.backendbadi.delivery.model.PartnerDelivery;
import com.backendbadi.delivery.model.Rider;

import org.junit.jupiter.api.Test;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.restclient.test.MockServerRestClientCustomizer;
import org.springframework.boot.restclient.test.autoconfigure.RestClientTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.support.RestClientHttpServiceGroupConfigurer;

/**
 * Tests the HTTP client WITHOUT a real partner: MockRestServiceServer pretends to be the partner API.
 * This test stays the same when we move from RestTemplate to RestClient.
 */
@RestClientTest(DeliveryPartnerApi.class)
@Import({ PartnerClientConfig.class, DeliveryPartnerClientTest.MockServerConfiguration.class })
@TestPropertySource(properties = {
        "spring.http.serviceclient.partner.base-url=http://partner.test",
        "spring.http.serviceclient.partner.default-header[X-Api-Key]=test-key" })
class DeliveryPartnerClientTest {

    private static final String PARTNER_URL = "http://partner.test";

    @Autowired
    private DeliveryPartnerApi api;

    @Autowired
    private MockRestServiceServer partner;

    @Test
    void booksADeliveryWithApiKeyAndJsonBody() {
        partner.expect(requestTo(PARTNER_URL + "/v1/deliveries"))
                .andExpect(method(HttpMethod.POST))
                .andExpect(header("X-Api-Key", "test-key"))
                .andExpect(content().json("""
                        {"orderId":1,"customerName":"Ravi","address":"Ameerpet, Hyderabad"}
                        """))
                .andRespond(withStatus(HttpStatus.CREATED).contentType(MediaType.APPLICATION_JSON).body("""
                        {"deliveryId":"QR-101","orderId":1,"riderName":"Raju","etaMinutes":25,"status":"RIDER_ASSIGNED"}
                        """));

        PartnerDelivery delivery = api.bookDelivery(new PartnerBookingRequest(1L, "Ravi", "Ameerpet, Hyderabad"));

        assertThat(delivery.deliveryId()).isEqualTo("QR-101");
        assertThat(delivery.riderName()).isEqualTo("Raju");
        partner.verify();
    }

    @Test
    void unknownDeliveryBecomesDeliveryNotFound() {
        partner.expect(requestTo(PARTNER_URL + "/v1/deliveries/QR-999"))
                .andRespond(withStatus(HttpStatus.NOT_FOUND));

        assertThatThrownBy(() -> api.trackDelivery("QR-999")).isInstanceOf(DeliveryNotFoundException.class);
    }

    @Test
    void partnerServerErrorBecomesPartnerUnavailable() {
        partner.expect(requestTo(PARTNER_URL + "/v1/deliveries/QR-101")).andRespond(withServerError());

        assertThatThrownBy(() -> api.trackDelivery("QR-101")).isInstanceOf(PartnerUnavailableException.class);
    }

    @Test
    void timeoutBecomesPartnerUnavailable() {
        partner.expect(requestTo(PARTNER_URL + "/v1/riders"))
                .andRespond(withException(new SocketTimeoutException("Read timed out")));

        assertThatThrownBy(() -> api.availableRiders()).isInstanceOf(PartnerUnavailableException.class);
    }

    @Test
    void readsAJsonArrayOfRiders() {
        partner.expect(requestTo(PARTNER_URL + "/v1/riders")).andRespond(withSuccess("""
                [{"name":"Raju","area":"Ameerpet","available":true},
                 {"name":"Suresh","area":"Kukatpally","available":true},
                 {"name":"Lakshmi","area":"Madhapur","available":false}]
                """, MediaType.APPLICATION_JSON));

        List<Rider> riders = api.availableRiders();

        assertThat(riders).extracting(Rider::name).containsExactly("Raju", "Suresh", "Lakshmi");
    }

    @TestConfiguration(proxyBeanMethods = false)
    static class MockServerConfiguration {

        @Bean
        RestClientHttpServiceGroupConfigurer mockServerConfigurer(MockServerRestClientCustomizer customizer) {
            return groups -> groups.filterByName("partner")
                    .forEachClient((group, builder) -> {
                        builder.baseUrl(PARTNER_URL).defaultHeader("X-Api-Key", "test-key");
                        customizer.customize(builder);
                    });
        }
    }
}
