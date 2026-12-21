package com.smarthealth.orchestrator.clients;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

import java.util.Map;

/** Client du service REST (rendez-vous). */
@Component
public class RdvRestClient {

    private final RestClient http;

    public RdvRestClient(@Value("${services.rest.url}") String baseUrl) {
        this.http = RestClient.builder().baseUrl(baseUrl).build();
    }

    /** POST /api/rendezvous/urgence -> renvoie le rendez-vous cree (JSON -> Map). */
    @SuppressWarnings("unchecked")
    public Map<String, Object> reserverUrgence(String patientId, String motif, boolean ambulance) {
        return http.post().uri("/api/rendezvous/urgence")
                .body(Map.of("patientId", patientId, "motif", motif, "ambulance", ambulance))
                .retrieve()
                .body(Map.class);
    }
}
