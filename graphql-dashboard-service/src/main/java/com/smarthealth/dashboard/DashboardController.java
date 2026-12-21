package com.smarthealth.dashboard;

import com.smarthealth.dashboard.model.Models.*;
import org.springframework.graphql.data.method.annotation.Argument;
import org.springframework.graphql.data.method.annotation.MutationMapping;
import org.springframework.graphql.data.method.annotation.QueryMapping;
import org.springframework.graphql.data.method.annotation.SchemaMapping;
import org.springframework.stereotype.Controller;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.UUID;

/** Controleur GraphQL du tableau de bord medical. */
@Controller
public class DashboardController {

    private final DataStore db;

    public DashboardController(DataStore db) {
        this.db = db;
    }

    // ===================================================== Queries

    @QueryMapping
    public Patient patient(@Argument String id) {
        return db.patients.get(id);
    }

    /** Filtrage dynamique : un filtre null est ignore. */
    @QueryMapping
    public List<Patient> patients(@Argument String service, @Argument String pathologie,
                                  @Argument NiveauRisque niveauRisque) {
        return db.patients.values().stream()
                .filter(p -> service == null || p.service().equalsIgnoreCase(service))
                .filter(p -> pathologie == null || p.pathologie().toLowerCase().contains(pathologie.toLowerCase()))
                .filter(p -> niveauRisque == null || p.niveauRisque() == niveauRisque)
                .sorted(Comparator.comparing(Patient::id))
                .toList();
    }

    @QueryMapping
    public List<Intervention> interventions(@Argument int limit) {
        return dernier(db.interventions, limit);
    }

    // ===================================================== champs calcules de Patient
    // ils ne sont executes QUE si le client les demande dans sa requete

    @SchemaMapping
    public ConstanteVitale derniereConstante(Patient p) {
        List<ConstanteVitale> l = filtrer(db.constantes, p.id());
        return l.isEmpty() ? null : l.get(l.size() - 1);
    }

    @SchemaMapping
    public List<ConstanteVitale> constantes(Patient p, @Argument int derniers) {
        return dernier(filtrer(db.constantes, p.id()), derniers);
    }

    @SchemaMapping
    public List<Alerte> alertes(Patient p, @Argument int derniers) {
        return dernier(filtrer(db.alertes, p.id()), derniers);
    }

    @SchemaMapping
    public List<Traitement> traitements(Patient p) {
        return filtrer(db.traitements, p.id());
    }

    @SchemaMapping
    public List<Soin> historiqueSoins(Patient p, @Argument int limit) {
        return dernier(filtrer(db.soins, p.id()), limit);
    }

    @SchemaMapping(typeName = "Patient", field = "interventions")
    public List<Intervention> interventionsDuPatient(Patient p) {
        return filtrer(db.interventions, p.id());
    }

    @SchemaMapping(typeName = "Intervention", field = "patient")
    public Patient patientDeIntervention(Intervention i) {
        return db.patients.get(i.patientId());
    }

    // ===================================================== Mutations

    @MutationMapping
    public Intervention creerIntervention(@Argument InterventionInput input) {
        String now = DataStore.maintenant();
        Intervention i = new Intervention(UUID.randomUUID().toString().substring(0, 8), input.patientId(),
                input.typeAlerte(), input.gravite(), input.message(), input.couvertCNAM(),
                input.tauxRemboursement(), input.numeroFeuilleSoins(), input.rendezVousId(),
                input.ambulance(), now);
        db.interventions.add(i);
        // on enrichit aussi le dossier : nouvelle alerte + soin + niveau de risque
        db.alertes.add(new Alerte(input.patientId(), input.typeAlerte(), input.gravite(), input.message(), now));
        db.soins.add(new Soin(input.patientId(), now.substring(0, 10), "URG",
                "Prise en charge urgence (" + input.typeAlerte() + ")"));
        Patient p = db.patients.get(input.patientId());
        if (p != null && "CRITIQUE".equals(input.gravite())) {
            db.patients.put(p.id(), p.avecRisque(NiveauRisque.CRITIQUE));
        }
        return i;
    }

    @MutationMapping
    public ConstanteVitale ajouterConstantes(@Argument String patientId, @Argument int frequenceCardiaque,
                                             @Argument int spo2, @Argument double temperature) {
        ConstanteVitale c = new ConstanteVitale(patientId, frequenceCardiaque, spo2, temperature, DataStore.maintenant());
        db.constantes.add(c);
        return c;
    }

    // ===================================================== utilitaires

    /** Garde les elements qui appartiennent au patient. */
    private static <T extends AvecPatient> List<T> filtrer(List<T> liste, String patientId) {
        return liste.stream().filter(x -> patientId.equals(x.patientId())).toList();
    }

    /** Les n derniers elements, le plus recent en premier. */
    private static <T> List<T> dernier(List<T> liste, int n) {
        int debut = Math.max(0, liste.size() - n);
        List<T> sub = new ArrayList<>(liste.subList(debut, liste.size()));
        Collections.reverse(sub);
        return sub;
    }
}
