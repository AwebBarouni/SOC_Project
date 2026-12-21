package com.smarthealth.orchestrator.clients;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

import java.util.Map;

/** Client du service GraphQL : une requete GraphQL = un POST JSON {query, variables}. */
@Component
public class DashboardGraphqlClient {

    private static final String MUTATION = """
            mutation($input: InterventionInput!) {
              creerIntervention(input: $input) { id horodatage patient { nom prenom niveauRisque } }
            }""";

    private final RestClient http = RestClient.create();
    private final String url;

    public DashboardGraphqlClient(@Value("${services.graphql.url}") String url) {
        this.url = url;
    }

    @SuppressWarnings("unchecked")
    public Map<String, Object> creerIntervention(Map<String, Object> input) {
        Map<String, Object> rep = http.post().uri(url)
                .body(Map.of("query", MUTATION, "variables", Map.of("input", input)))
                .retrieve()
                .body(Map.class);
        if (rep == null || rep.get("errors") != null) {
            throw new IllegalStateException("Erreur GraphQL : " + (rep == null ? "reponse vide" : rep.get("errors")));
        }
        return (Map<String, Object>) ((Map<String, Object>) rep.get("data")).get("creerIntervention");
    }
}
