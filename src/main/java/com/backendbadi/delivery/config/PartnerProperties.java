package com.backendbadi.delivery.config;

import java.time.Duration;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Settings for the delivery partner's REST API (application.properties: partner.*).
 *
 * @param baseUrl        where the partner API lives
 * @param apiKey         sent as the X-Api-Key header on every request
 * @param connectTimeout how long to wait for a connection
 * @param readTimeout    how long to wait for an answer
 */
@ConfigurationProperties("partner")
public record PartnerProperties(String baseUrl, String apiKey, Duration connectTimeout, Duration readTimeout) {
}
