package com.backendbadi.delivery.client;

import java.io.IOException;
import java.net.URI;

import com.backendbadi.delivery.exception.DeliveryNotFoundException;
import com.backendbadi.delivery.exception.PartnerUnavailableException;

import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.client.ClientHttpResponse;
import org.springframework.web.client.ResponseErrorHandler;

/**
 * RestTemplate-style error handling: turn the partner's 4xx/5xx answers into OUR exceptions,
 * so the rest of the app never deals with raw HTTP errors.
 */
public class PartnerErrorHandler implements ResponseErrorHandler {

    @Override
    public boolean hasError(ClientHttpResponse response) throws IOException {
        return response.getStatusCode().isError();
    }

    @Override
    public void handleError(URI url, HttpMethod method, ClientHttpResponse response) throws IOException {
        if (response.getStatusCode().isSameCodeAs(HttpStatus.NOT_FOUND)) {
            throw new DeliveryNotFoundException(url.getPath());
        }
        throw new PartnerUnavailableException("Partner API answered " + response.getStatusCode());
    }
}
