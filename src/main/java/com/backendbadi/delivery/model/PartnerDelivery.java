package com.backendbadi.delivery.model;

/** What the partner API answers for a delivery. */
public record PartnerDelivery(String deliveryId, Long orderId, String riderName, int etaMinutes, String status) {
}
