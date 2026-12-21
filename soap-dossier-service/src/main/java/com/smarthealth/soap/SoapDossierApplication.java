package com.smarthealth.soap;

import com.smarthealth.soap.ws.DossierPatientService;
import jakarta.xml.ws.Endpoint;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.Bean;

@SpringBootApplication
public class SoapDossierApplication {

    public static void main(String[] args) {
        SpringApplication.run(SoapDossierApplication.class, args);
    }

    /** Au demarrage : publier le Web Service SOAP (meme principe que ServerJWS du TP1). */
    @Bean
    CommandLineRunner publier(@Value("${soap.url}") String url) {
        return args -> {
            Endpoint.publish(url, new DossierPatientService());
            System.out.println("Service SOAP publie sur " + url + "   (WSDL : " + url + "?wsdl)");
        };
    }
}
