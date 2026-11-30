package com.backendbadi.delivery.controller;

import java.net.URI;
import java.util.List;

import com.backendbadi.delivery.client.DeliveryPartnerApi;
import com.backendbadi.delivery.client.DeliveryPartnerClient;
import com.backendbadi.delivery.model.DeliveryRequest;
import com.backendbadi.delivery.model.PartnerBookingRequest;
import com.backendbadi.delivery.model.PartnerDelivery;
import com.backendbadi.delivery.model.Rider;

import jakarta.validation.Valid;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** OUR API. Every call goes on to the partner API through DeliveryPartnerClient. */
@RestController
@RequestMapping("/api/deliveries")
public class DeliveryController {

    private final DeliveryPartnerApi partnerClientApi;

    public DeliveryController(DeliveryPartnerApi partnerClient) {
        this.partnerClientApi = partnerClient;
    }

    @PostMapping
    public ResponseEntity<PartnerDelivery> book(@Valid @RequestBody DeliveryRequest request) {
        PartnerDelivery delivery = partnerClientApi.bookDelivery(
                new PartnerBookingRequest(request.orderId(), request.customerName().trim(), request.address().trim()));
        return ResponseEntity.created(URI.create("/api/deliveries/" + delivery.deliveryId())).body(delivery);
    }

    @GetMapping("/{deliveryId}")
    public PartnerDelivery track(@PathVariable String deliveryId) {
        return partnerClientApi.trackDelivery(deliveryId);
    }

    @GetMapping("/riders")
    public List<Rider> riders() {
        return partnerClientApi.availableRiders();
    }
}
