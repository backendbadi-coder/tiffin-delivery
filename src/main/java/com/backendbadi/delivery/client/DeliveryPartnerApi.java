package com.backendbadi.delivery.client;

import java.util.List;

import com.backendbadi.delivery.model.PartnerBookingRequest;
import com.backendbadi.delivery.model.PartnerDelivery;
import com.backendbadi.delivery.model.Rider;

import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.service.annotation.GetExchange;
import org.springframework.web.service.annotation.HttpExchange;
import org.springframework.web.service.annotation.PostExchange;

/** The partner API as a Java interface. Spring generates the implementation. */
@HttpExchange("/v1")
public interface DeliveryPartnerApi {

  @PostExchange("/deliveries")
  PartnerDelivery bookDelivery(@RequestBody PartnerBookingRequest request);

  @GetExchange("/deliveries/{id}")
  PartnerDelivery trackDelivery(@PathVariable String id);

  @GetExchange("/riders")
  List<Rider> availableRiders();
}
