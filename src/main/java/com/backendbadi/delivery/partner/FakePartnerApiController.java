package com.backendbadi.delivery.partner;

import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;

import com.backendbadi.delivery.model.PartnerBookingRequest;
import com.backendbadi.delivery.model.PartnerDelivery;
import com.backendbadi.delivery.model.Rider;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * PRETEND THIS IS ANOTHER COMPANY'S SERVER ("QuickRider Partner API", a made-up name).
 * It lives in the same app only so the demo needs nothing else running.
 * Our code never calls this class directly: it calls it over HTTP, like any external API.
 *
 * Demo tricks:
 *  - wrong/missing X-Api-Key → 401
 *  - unknown delivery id     → 404
 *  - address containing "far away" → answers after 3 s (longer than our 2 s read timeout) → we return 503
 */
@RestController
@RequestMapping("/partner-api/v1")
public class FakePartnerApiController {

    private static final List<Rider> RIDERS = List.of(
            new Rider("Raju", "Ameerpet", true),
            new Rider("Suresh", "Kukatpally", true),
            new Rider("Lakshmi", "Madhapur", false));

    private final Map<String, PartnerDelivery> deliveries = new ConcurrentHashMap<>();

    private final AtomicInteger sequence = new AtomicInteger(100);

    private final String expectedApiKey;

    public FakePartnerApiController(@Value("${fake-partner.api-key}") String expectedApiKey) {
        this.expectedApiKey = expectedApiKey;
    }

    @PostMapping("/deliveries")
    public ResponseEntity<PartnerDelivery> book(@RequestHeader(name = "X-Api-Key", required = false) String apiKey,
            @RequestBody PartnerBookingRequest request) throws InterruptedException {
        if (!expectedApiKey.equals(apiKey)) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
        }
        if (request.address() != null && request.address().toLowerCase().contains("far away")) {
            Thread.sleep(3000);   // slow partner: triggers our read timeout
        }
        String id = "QR-" + sequence.incrementAndGet();
        PartnerDelivery delivery = new PartnerDelivery(id, request.orderId(), "Raju", 25, "RIDER_ASSIGNED");
        deliveries.put(id, delivery);
        return ResponseEntity.status(HttpStatus.CREATED).body(delivery);
    }

    @GetMapping("/deliveries/{id}")
    public ResponseEntity<PartnerDelivery> track(@RequestHeader(name = "X-Api-Key", required = false) String apiKey,
            @PathVariable String id) {
        if (!expectedApiKey.equals(apiKey)) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
        }
        PartnerDelivery delivery = deliveries.get(id);
        return delivery != null ? ResponseEntity.ok(delivery) : ResponseEntity.notFound().build();
    }

    @GetMapping("/riders")
    public ResponseEntity<List<Rider>> riders(@RequestHeader(name = "X-Api-Key", required = false) String apiKey) {
        if (!expectedApiKey.equals(apiKey)) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
        }
        return ResponseEntity.ok(RIDERS);
    }
}
