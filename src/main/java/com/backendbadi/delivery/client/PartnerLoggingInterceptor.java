package com.backendbadi.delivery.client;

import java.io.IOException;

import com.backendbadi.delivery.exception.PartnerUnavailableException;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import org.springframework.http.HttpRequest;
import org.springframework.http.client.ClientHttpRequestExecution;
import org.springframework.http.client.ClientHttpRequestInterceptor;
import org.springframework.http.client.ClientHttpResponse;
import org.springframework.web.client.ResourceAccessException;

/** Logs every call to the partner API: method, URL, status and time taken. */
public class PartnerLoggingInterceptor implements ClientHttpRequestInterceptor {

    private static final Logger log = LoggerFactory.getLogger(PartnerLoggingInterceptor.class);

    @Override
    public ClientHttpResponse intercept(HttpRequest request, byte[] body, ClientHttpRequestExecution execution)
            throws IOException {
        long start = System.currentTimeMillis();
        ClientHttpResponse response;
        try {
            response = execution.execute(request, body);
        }
        catch (IOException | ResourceAccessException ex) {
            throw new PartnerUnavailableException("Partner API not reachable: " + ex.getMessage());
        }
        log.info("Partner API {} {} → {} ({} ms)", request.getMethod(), request.getURI(), response.getStatusCode(),
                System.currentTimeMillis() - start);
        return response;
    }
}
