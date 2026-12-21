package com.smarthealth.dashboard.model;

/**
 * Les types du tableau de bord (un record par type GraphQL).
 * Les records imbriques sont accessibles via Models.Patient, Models.Alerte ...
 */
public final class Models {

    private Models() {
    }

    /** Tout ce qui appartient a un patient. */
    public interface AvecPatient {
        String patientId();
    }

    public enum NiveauRisque { FAIBLE, MOYEN, ELEVE, CRITIQUE }

    public record Patient(String id, String nom, String prenom, int age, String service,
                          String pathologie, NiveauRisque niveauRisque) {
        public Patient avecRisque(NiveauRisque r) {
            return new Patient(id, nom, prenom, age, service, pathologie, r);
        }
    }

    public record ConstanteVitale(String patientId, int frequenceCardiaque, int spo2,
                                  double temperature, String horodatage) implements AvecPatient {}

    public record Alerte(String patientId, String type, String gravite, String message, String horodatage) implements AvecPatient {}

    public record Traitement(String patientId, String medicament, String posologie, String depuis) implements AvecPatient {}

    public record Soin(String patientId, String date, String acte, String description) implements AvecPatient {}

    public record Intervention(String id, String patientId, String typeAlerte, String gravite, String message,
                               boolean couvertCNAM, int tauxRemboursement, String numeroFeuilleSoins,
                               String rendezVousId, boolean ambulance, String horodatage) implements AvecPatient {}

    public record InterventionInput(String patientId, String typeAlerte, String gravite, String message,
                                    boolean couvertCNAM, int tauxRemboursement, String numeroFeuilleSoins,
                                    String rendezVousId, boolean ambulance) {}
}
