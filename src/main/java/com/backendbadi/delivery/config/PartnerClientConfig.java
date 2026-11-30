package com.backendbadi.delivery.config;

import com.backendbadi.delivery.client.PartnerErrorHandler;
import com.backendbadi.delivery.client.PartnerLoggingInterceptor;

import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.boot.restclient.RestTemplateBuilder;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.client.RestTemplate;

/**
 * The classic way: build a RestTemplate from Spring Boot's RestTemplateBuilder.
 * Everything the partner API needs is configured once, here.
 */
@Configuration(proxyBeanMethods = false)
@EnableConfigurationProperties(PartnerProperties.class)
public class PartnerClientConfig {

    @Bean
    RestTemplate partnerRestTemplate(RestTemplateBuilder builder, PartnerProperties partner) {
        return builder
                .baseUri(partner.baseUrl())                              // "/v1/deliveries" → full URL
                .defaultHeader("X-Api-Key", partner.apiKey())            // sent on every request
                .connectTimeout(partner.connectTimeout())
                .readTimeout(partner.readTimeout())
                .additionalInterceptors(new PartnerLoggingInterceptor()) // log every call
                .errorHandler(new PartnerErrorHandler())                 // 4xx/5xx → our exceptions
                .build();
    }
}
