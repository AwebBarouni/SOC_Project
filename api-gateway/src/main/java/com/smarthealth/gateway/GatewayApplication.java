package com.smarthealth.gateway;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cloud.gateway.route.RouteLocator;
import org.springframework.cloud.gateway.route.builder.RouteLocatorBuilder;
import org.springframework.context.annotation.Bean;

@SpringBootApplication
public class GatewayApplication {

    public static void main(String[] args) {
        SpringApplication.run(GatewayApplication.class, args);
    }

    /**
     * Table de routage : chaque chemin est redirige vers le bon microservice.
     * Le client web (servi par la gateway elle-meme) n'appelle QUE la gateway.
     */
    @Bean
    RouteLocator routes(RouteLocatorBuilder builder,
                        @Value("${routes.soap}") String soap,
                        @Value("${routes.rest}") String rest,
                        @Value("${routes.graphql}") String graphql,
                        @Value("${routes.orchestrateur}") String orchestrateur) {
        return builder.routes()
                // SOAP : dossier patient & assurance CNAM
                .route("soap-dossier", r -> r.path("/ws/**").uri(soap))
                // REST : portail patient & rendez-vous (+ documentation OpenAPI)
                .route("rest-rdv", r -> r.path("/api/patients", "/api/patients/**",
                        "/api/rendezvous", "/api/rendezvous/**", "/api/creneaux",
                        "/v3/api-docs", "/v3/api-docs/**", "/swagger-ui.html", "/swagger-ui/**").uri(rest))
                // GraphQL : tableau de bord medical
                .route("graphql-dashboard", r -> r.path("/graphql", "/graphiql", "/graphiql/**").uri(graphql))
                // Orchestrateur : workflows + pont vers la telemetrie gRPC
                .route("orchestrateur", r -> r.path("/api/workflows", "/api/workflows/**",
                        "/api/telemetrie/**").uri(orchestrateur))
                .build();
    }
}
