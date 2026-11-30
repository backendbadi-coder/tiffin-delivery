package com.backendbadi.delivery.client;

import java.util.List;

import com.backendbadi.delivery.exception.PartnerUnavailableException;
import com.backendbadi.delivery.model.PartnerBookingRequest;
import com.backendbadi.delivery.model.PartnerDelivery;
import com.backendbadi.delivery.model.Rider;

import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.HttpMethod;
import org.springframework.stereotype.Component;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestTemplate;

/** Talks to the delivery partner's REST API using RestTemplate. */
@Component
public class DeliveryPartnerClient {

    private final RestTemplate partnerRestTemplate;

    public DeliveryPartnerClient(RestTemplate partnerRestTemplate) {
        this.partnerRestTemplate = partnerRestTemplate;
    }

    /** POST: ask the partner for a rider. */
    public PartnerDelivery bookDelivery(PartnerBookingRequest request) {
        try {
            return partnerRestTemplate.postForObject("/v1/deliveries", request, PartnerDelivery.class);
        }
        catch (ResourceAccessException ex) {   // timeout, connection refused, ...
            throw new PartnerUnavailableException("Partner API not reachable: " + ex.getMessage());
        }
    }

    /** GET with a URI variable: where is my delivery? */
    public PartnerDelivery trackDelivery(String deliveryId) {
        try {
            return partnerRestTemplate.getForObject("/v1/deliveries/{id}", PartnerDelivery.class, deliveryId);
        }
        catch (ResourceAccessException ex) {
            throw new PartnerUnavailableException("Partner API not reachable: " + ex.getMessage());
        }
    }

    /** GET a JSON array: needs exchange(...) + ParameterizedTypeReference with RestTemplate. */
    public List<Rider> availableRiders() {
        try {
            List<Rider> riders = partnerRestTemplate
                    .exchange("/v1/riders", HttpMethod.GET, null, new ParameterizedTypeReference<List<Rider>>() {
                    })
                    .getBody();
            return riders != null ? riders : List.of();
        }
        catch (ResourceAccessException ex) {
            throw new PartnerUnavailableException("Partner API not reachable: " + ex.getMessage());
        }
    }
}
