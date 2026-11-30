package com.backendbadi.delivery.config;

import com.backendbadi.delivery.client.PartnerErrorHandler;
import com.backendbadi.delivery.client.PartnerLoggingInterceptor;

import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpStatusCode;
import org.springframework.web.client.RestClient;

/** The modern way: build a RestClient from Spring Boot's RestClient.Builder. */
@Configuration(proxyBeanMethods = false)
@EnableConfigurationProperties(PartnerProperties.class)
public class PartnerClientConfig {

    @Bean
    RestClient partnerRestTemplate(RestClient.Builder builder, PartnerProperties partner) {
        return builder
            .baseUrl(partner.baseUrl())                                          // was baseUri(...)
            .defaultHeader("X-Api-Key", partner.apiKey())                        // same
            .requestInterceptor(new PartnerLoggingInterceptor())                 // was additionalInterceptors(...)
            .defaultStatusHandler(HttpStatusCode::isError, new PartnerErrorHandler()) // was errorHandler(...)
            .build();
    }
}
