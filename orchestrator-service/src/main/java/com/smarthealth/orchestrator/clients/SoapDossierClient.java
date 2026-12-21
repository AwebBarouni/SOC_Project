package com.smarthealth.orchestrator.clients;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.w3c.dom.Document;
import org.xml.sax.InputSource;

import javax.xml.parsers.DocumentBuilderFactory;
import java.io.StringReader;

/**
 * Client du service SOAP. On construit l'enveloppe SOAP a la main (c'est juste du XML envoye en POST)
 * et on lit la reponse avec un parseur DOM : simple et on voit exactement ce qui circule.
 */
@Component
public class SoapDossierClient {

    public record Droits(boolean couvert, int taux, String message) {}

    public record Feuille(String numero, double montantTotal, double partCNAM, double partPatient) {}

    private final RestClient http = RestClient.create();
    private final String url;

    public SoapDossierClient(@Value("${services.soap.url}") String url) {
        this.url = url;
    }

    public Droits verifierDroitsCNAM(String patientId, String codeActe) {
        Document rep = appeler("<d:verifierDroitsCNAM><patientId>" + patientId + "</patientId><codeActe>"
                + codeActe + "</codeActe></d:verifierDroitsCNAM>");
        return new Droits(Boolean.parseBoolean(texte(rep, "couvert")),
                Integer.parseInt(texte(rep, "tauxRemboursement")), texte(rep, "message"));
    }

    public Feuille emettreFeuilleDeSoins(String patientId, String codeActe, int coefficient) {
        Document rep = appeler("<d:emettreFeuilleDeSoins><patientId>" + patientId + "</patientId><codeActe>"
                + codeActe + "</codeActe><coefficient>" + coefficient + "</coefficient></d:emettreFeuilleDeSoins>");
        return new Feuille(texte(rep, "numero"), Double.parseDouble(texte(rep, "montantTotal")),
                Double.parseDouble(texte(rep, "partCNAM")), Double.parseDouble(texte(rep, "partPatient")));
    }

    // ------------------------------------------------------------------

    private Document appeler(String corps) {
        String enveloppe = """
                <soapenv:Envelope xmlns:soapenv="http://schemas.xmlsoap.org/soap/envelope/" xmlns:d="http://smarthealth.com/dossier">
                  <soapenv:Body>%s</soapenv:Body>
                </soapenv:Envelope>""".formatted(corps);
        String xml = http.post().uri(url)
                .contentType(MediaType.TEXT_XML)
                .body(enveloppe)
                .retrieve()
                .body(String.class);
        try {
            DocumentBuilderFactory f = DocumentBuilderFactory.newInstance();
            f.setNamespaceAware(true);
            return f.newDocumentBuilder().parse(new InputSource(new StringReader(xml)));
        } catch (Exception e) {
            throw new IllegalStateException("Reponse SOAP illisible", e);
        }
    }

    private static String texte(Document doc, String balise) {
        var n = doc.getElementsByTagNameNS("*", balise);
        return n.getLength() > 0 ? n.item(0).getTextContent() : "";
    }
}
