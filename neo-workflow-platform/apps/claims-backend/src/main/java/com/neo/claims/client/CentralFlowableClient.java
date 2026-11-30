package com.neo.claims.client;

import com.neo.contracts.dto.StartProcessRequest;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

import java.util.Map;

@Component
public class CentralFlowableClient {

    private final RestClient restClient;

    public CentralFlowableClient(
            @Value("${neo.flowable.base-url:http://flowable-central:8080}") String baseUrl,
            RestClient.Builder builder) {
        this.restClient = builder.baseUrl(baseUrl).build();
    }

    public Map<String, Object> startProcess(String authorizationHeader, StartProcessRequest request) {
        return restClient.post()
                .uri("/api/v1/workflows/start")
                .header(HttpHeaders.AUTHORIZATION, authorizationHeader)
                .contentType(MediaType.APPLICATION_JSON)
                .body(request)
                .retrieve()
                .body(new ParameterizedTypeReference<>() {
                });
    }
}
