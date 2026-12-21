package com.smarthealth.orchestrator.workflow;

import com.smarthealth.grpc.Alerte;
import com.smarthealth.grpc.Gravite;
import com.smarthealth.orchestrator.clients.DashboardGraphqlClient;
import com.smarthealth.orchestrator.clients.RdvRestClient;
import com.smarthealth.orchestrator.clients.SoapDossierClient;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentLinkedDeque;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.function.Function;
import java.util.function.Supplier;

/**
 * Le processus metier : prise en charge automatisee d'une alerte medicale a domicile.
 *
 *  1. gRPC    : reception de l'alerte temps reel (capteur IoT)
 *  2. SOAP    : verification des droits CNAM (couverture, taux)
 *  3. REST    : reservation d'un creneau d'urgence + ambulance si critique
 *  4. SOAP    : emission de la feuille de soins certifiee
 *  5. GraphQL : creation de la fiche d'intervention sur le tableau de bord du medecin
 */
@Service
public class WorkflowService {

    private final SoapDossierClient soap;
    private final RdvRestClient rest;
    private final DashboardGraphqlClient graphql;

    private final ExecutorService executor = Executors.newFixedThreadPool(4);
    private final ConcurrentLinkedDeque<WorkflowExecution> historique = new ConcurrentLinkedDeque<>();

    public WorkflowService(SoapDossierClient soap, RdvRestClient rest, DashboardGraphqlClient graphql) {
        this.soap = soap;
        this.rest = rest;
        this.graphql = graphql;
    }

    public List<WorkflowExecution> historique() {
        return new ArrayList<>(historique);
    }

    public void traiterAsync(Alerte alerte, String source) {
        executor.submit(() -> traiter(alerte, source));
    }

    public WorkflowExecution traiter(Alerte alerte, String source) {
        WorkflowExecution w = new WorkflowExecution();
        w.id = UUID.randomUUID().toString().substring(0, 8);
        w.patientId = alerte.getPatientId();
        w.typeAlerte = alerte.getType();
        w.gravite = alerte.getGravite().name();
        w.message = alerte.getMessage();
        w.source = source;
        w.ambulance = alerte.getGravite() == Gravite.CRITIQUE;
        historique.addFirst(w);
        while (historique.size() > 50) historique.removeLast();

        // Etape 1 : l'alerte vient d'arriver
        boolean viaCapteur = "gRPC".equals(source);
        w.etapes.add(new WorkflowExecution.Etape(1, viaCapteur ? "gRPC" : "Web",
                viaCapteur ? "Alerte temps reel recue du capteur" : "Alerte simulee depuis le client web",
                true, alerte.getType() + " (" + alerte.getGravite() + ") : " + alerte.getMessage(), 0));

        try {
            // Etape 2 : SOAP - droits CNAM
            SoapDossierClient.Droits droits = etape(w, 2, "SOAP", "Verification des droits CNAM",
                    () -> soap.verifierDroitsCNAM(w.patientId, "URG"),
                    d -> d.message());
            w.couvertCNAM = droits.couvert();
            w.tauxRemboursement = droits.taux();

            // Etape 3 : REST - creneau d'urgence (+ ambulance)
            Map<String, Object> rdv = etape(w, 3, "REST", "Reservation d'un creneau d'urgence",
                    () -> rest.reserverUrgence(w.patientId, w.typeAlerte + " - " + w.message, w.ambulance),
                    r -> "RDV #" + r.get("id") + " le " + r.get("dateHeure")
                            + (w.ambulance ? " - ambulance envoyee" : ""));
            w.rendezVousId = String.valueOf(rdv.get("id"));

            // Etape 4 : SOAP - feuille de soins
            SoapDossierClient.Feuille feuille = etape(w, 4, "SOAP", "Emission de la feuille de soins",
                    () -> soap.emettreFeuilleDeSoins(w.patientId, w.ambulance ? "AMB" : "URG", 1),
                    f -> f.numero() + " : total " + f.montantTotal() + " TND, CNAM " + f.partCNAM()
                            + " TND, patient " + f.partPatient() + " TND");
            w.numeroFeuilleSoins = feuille.numero();

            // Etape 5 : GraphQL - fiche d'intervention sur le tableau de bord
            Map<String, Object> input = new HashMap<>();
            input.put("patientId", w.patientId);
            input.put("typeAlerte", w.typeAlerte);
            input.put("gravite", w.gravite);
            input.put("message", w.message);
            input.put("couvertCNAM", w.couvertCNAM);
            input.put("tauxRemboursement", w.tauxRemboursement);
            input.put("numeroFeuilleSoins", w.numeroFeuilleSoins);
            input.put("rendezVousId", w.rendezVousId);
            input.put("ambulance", w.ambulance);
            Map<String, Object> fiche = etape(w, 5, "GraphQL", "Fiche d'intervention sur le tableau de bord",
                    () -> graphql.creerIntervention(input),
                    f -> {
                        @SuppressWarnings("unchecked")
                        Map<String, Object> p = (Map<String, Object>) f.get("patient");
                        return "Fiche " + f.get("id") + " creee - " + p.get("prenom") + " " + p.get("nom")
                                + " passe en risque " + p.get("niveauRisque");
                    });
            w.interventionId = String.valueOf(fiche.get("id"));

            w.statut = WorkflowExecution.Statut.TERMINE;
        } catch (Exception e) {
            w.statut = WorkflowExecution.Statut.ECHEC;
        }
        System.out.println("Workflow " + w.id + " [" + w.patientId + " " + w.typeAlerte + "] -> " + w.statut);
        return w;
    }

    /** Execute un appel, mesure sa duree et l'ajoute aux etapes (succes ou echec). */
    private <T> T etape(WorkflowExecution w, int numero, String protocole, String titre,
                        Supplier<T> appel, Function<T, String> resume) {
        long t0 = System.currentTimeMillis();
        try {
            T resultat = appel.get();
            w.etapes.add(new WorkflowExecution.Etape(numero, protocole, titre, true,
                    resume.apply(resultat), System.currentTimeMillis() - t0));
            return resultat;
        } catch (Exception e) {
            w.etapes.add(new WorkflowExecution.Etape(numero, protocole, titre, false,
                    "Erreur : " + e.getMessage(), System.currentTimeMillis() - t0));
            throw e;
        }
    }
}
