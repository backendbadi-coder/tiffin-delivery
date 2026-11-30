package com.backendbadi.delivery.client;

import java.io.IOException;

import com.backendbadi.delivery.exception.DeliveryNotFoundException;
import com.backendbadi.delivery.exception.PartnerUnavailableException;

import org.springframework.http.HttpRequest;
import org.springframework.http.HttpStatus;
import org.springframework.http.client.ClientHttpResponse;
import org.springframework.web.client.RestClient;

/**
 * RestTemplate-style error handling: turn the partner's 4xx/5xx answers into OUR exceptions,
 * so the rest of the app never deals with raw HTTP errors.
 */
public class PartnerErrorHandler implements RestClient.ResponseSpec.ErrorHandler {

    @Override
    public void handle(HttpRequest request, ClientHttpResponse response) throws IOException {
        if (response.getStatusCode().isSameCodeAs(HttpStatus.NOT_FOUND)) {
            throw new DeliveryNotFoundException(request.getURI().getPath());
        }
        throw new PartnerUnavailableException("Partner API answered " + response.getStatusCode());
    }
}
