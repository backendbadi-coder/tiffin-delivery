package com.backendbadi.delivery.client;

import java.util.List;

import com.backendbadi.delivery.exception.PartnerUnavailableException;
import com.backendbadi.delivery.model.PartnerBookingRequest;
import com.backendbadi.delivery.model.PartnerDelivery;
import com.backendbadi.delivery.model.Rider;

import io.micrometer.observation.annotation.Observed;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.stereotype.Component;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestClient;

/** Talks to the delivery partner's REST API using RestTemplate. */
@Component
public class DeliveryPartnerClient {

    private final RestClient partnerRestClient;

    public DeliveryPartnerClient(RestClient partnerRestClient) {
        this.partnerRestClient = partnerRestClient;
    }

    /** was: postForObject("/v1/deliveries", request, PartnerDelivery.class) */
    @Observed(name = "tiffin.delivery.booking",
             contextualName = "book-delivery",
             lowCardinalityKeyValues = { "partner", "quickrider" })
    public PartnerDelivery bookDelivery(PartnerBookingRequest request) {
        try {
            return partnerRestClient.post().uri("/v1/deliveries").body(request).retrieve().body(PartnerDelivery.class);
        }
        catch (ResourceAccessException ex) {   // timeout, connection refused, ...
            throw new PartnerUnavailableException("Partner API not reachable: " + ex.getMessage());
        }
    }

    @Observed(name = "tiffin.delivery.tracking",
             contextualName = "track-delivery",
             lowCardinalityKeyValues = { "partner", "quickrider" })
    /** was: getForObject("/v1/deliveries/{id}", PartnerDelivery.class, deliveryId) */
    public PartnerDelivery trackDelivery(String deliveryId) {
        try {
            return partnerRestClient.get().uri("/v1/deliveries/{id}", deliveryId).retrieve().body(PartnerDelivery.class);
        }
        catch (ResourceAccessException ex) {
            throw new PartnerUnavailableException("Partner API not reachable: " + ex.getMessage());
        }
    }

    @Observed(name = "tiffin.delivery.riders",
             contextualName = "available-riders",
             lowCardinalityKeyValues = { "partner", "quickrider" })
    /** was: exchange("/v1/riders", GET, null, new ParameterizedTypeReference<List<Rider>>(){}).getBody() */
    public List<Rider> availableRiders() {
        try {
            List<Rider> riders = partnerRestClient.get().uri("/v1/riders").retrieve().body(new ParameterizedTypeReference<List<Rider>>() {
            });
            return riders != null ? riders : List.of();
        }
        catch (ResourceAccessException ex) {
            throw new PartnerUnavailableException("Partner API not reachable: " + ex.getMessage());
        }
    }
}
