package com.backendbadi.delivery.config;

import com.backendbadi.delivery.client.PartnerErrorHandler;
import com.backendbadi.delivery.client.PartnerLoggingInterceptor;

import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpStatusCode;
import org.springframework.web.client.support.RestClientHttpServiceGroupConfigurer;

/** The modern way: build a RestClient from Spring Boot's RestClient.Builder. */
@Configuration(proxyBeanMethods = false)
@EnableConfigurationProperties(PartnerProperties.class)
public class PartnerClientConfig {

    @Bean
    RestClientHttpServiceGroupConfigurer partnerGroupConfigurer() {
        return groups -> groups.filterByName("partner")
            .forEachClient((group, builder) -> builder
            .requestInterceptor(new PartnerLoggingInterceptor())
            .defaultStatusHandler(HttpStatusCode::isError, new PartnerErrorHandler()));
    }
}
