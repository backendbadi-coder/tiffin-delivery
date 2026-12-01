package com.backendbadi.delivery.config;

import java.time.Duration;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Settings for the delivery partner's REST API (application.properties: partner.*).
 *
 * @param baseUrl        where the partner API lives
 * @param apiKey         sent as the X-Api-Key header on every request
 */
@ConfigurationProperties("partner")
public record PartnerProperties(String baseUrl, String apiKey) {
}
