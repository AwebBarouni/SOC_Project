package com.smarthealth.orchestrator.workflow;

import java.time.LocalDateTime;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.List;

/** Trace d'une execution du workflow "prise en charge d'une alerte". Serialisee en JSON pour le client web. */
public class WorkflowExecution {

    public enum Statut { EN_COURS, TERMINE, ECHEC }

    /** Une etape du workflow = un appel a un service. */
    public record Etape(int numero, String protocole, String titre, boolean succes, String detail, long dureeMs) {}

    public String id;
    public String patientId;
    public String typeAlerte;
    public String gravite;
    public String message;
    public String source;              // "gRPC" (capteur) ou "manuel" (bouton du client web)
    public LocalDateTime debut = LocalDateTime.now().withNano(0);
    public Statut statut = Statut.EN_COURS;
    public final List<Etape> etapes = new CopyOnWriteArrayList<>();

    // resultats utiles a afficher
    public Boolean couvertCNAM;
    public Integer tauxRemboursement;
    public String numeroFeuilleSoins;
    public String rendezVousId;
    public boolean ambulance;
    public String interventionId;
}
