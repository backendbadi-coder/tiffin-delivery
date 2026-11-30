package com.backendbadi.delivery.model;

/** What we send to the partner API. */
public record PartnerBookingRequest(Long orderId, String customerName, String address) {
}
