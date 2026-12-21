package com.smarthealth.soap.ws;

import com.smarthealth.soap.model.ComparaisonGaranties;
import com.smarthealth.soap.model.DroitsCNAM;
import com.smarthealth.soap.model.FeuilleDeSoins;
import jakarta.jws.WebMethod;
import jakarta.jws.WebParam;
import jakarta.jws.WebResult;
import jakarta.jws.WebService;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * Service SOAP "legacy" : Dossier Patient Informatise & Facturation Assurance (CNAM).
 * Approche Bottom-Up : le WSDL est genere a partir de cette classe.
 */
@WebService(serviceName = "DossierPatientService", targetNamespace = "http://smarthealth.com/dossier")
public class DossierPatientService {

    /** Un assure CNAM (donnees de demonstration). */
    record Assure(String nom, String matricule, String filiere, int taux, boolean droitsOuverts) {}

    /** Un acte de la nomenclature : lettre-cle, libelle, valeur de la lettre en dinars. */
    record Acte(String libelle, double valeurLettre) {}

    private static final Map<String, Assure> ASSURES = Map.of(
            "P001", new Assure("Ahmed Ben Salah", "CNAM-1958-002341", "PUBLIQUE", 80, true),
            "P002", new Assure("Fatma Trabelsi", "CNAM-1949-117820", "APCI", 100, true),   // affection lourde
            "P003", new Assure("Mohamed Gharbi", "CNAM-1987-554102", "REMBOURSEMENT", 50, true),
            "P004", new Assure("Sarra Jlassi", "CNAM-1995-300877", "PRIVEE", 0, false)     // droits expires
    );

    private static final Map<String, Acte> NOMENCLATURE = Map.of(
            "C", new Acte("Consultation medecin generaliste", 45.0),
            "CS", new Acte("Consultation medecin specialiste", 60.0),
            "V", new Acte("Visite a domicile", 60.0),
            "K", new Acte("Acte technique (coefficient K)", 3.5),
            "URG", new Acte("Prise en charge urgence", 120.0),
            "AMB", new Acte("Transport ambulance medicalise", 150.0)
    );

    private final List<FeuilleDeSoins> historique = new CopyOnWriteArrayList<>();
    private final AtomicInteger compteur = new AtomicInteger(0);

    public DossierPatientService() {
        // quelques actes deja enregistres
        historique.add(calculer("P001", "C", 1));
        historique.add(calculer("P002", "CS", 1));
        historique.add(calculer("P002", "K", 20));
        historique.add(calculer("P003", "V", 1));
    }

    // ------------------------------------------------------------------ operations

    @WebMethod(operationName = "verifierDroitsCNAM")
    @WebResult(name = "droits")
    public DroitsCNAM verifierDroitsCNAM(@WebParam(name = "patientId") String patientId,
                                         @WebParam(name = "codeActe") String codeActe) {
        DroitsCNAM d = new DroitsCNAM();
        d.patientId = patientId;
        d.codeActe = codeActe;
        Assure a = ASSURES.get(patientId);
        if (a == null) {
            d.couvert = false;
            d.message = "Patient inconnu de la CNAM";
            return d;
        }
        d.nomComplet = a.nom();
        d.matriculeCNAM = a.matricule();
        d.filiere = a.filiere();
        d.couvert = a.droitsOuverts();
        d.tauxRemboursement = a.droitsOuverts() ? a.taux() : 0;
        d.message = a.droitsOuverts()
                ? "Droits ouverts - prise en charge a " + a.taux() + " %"
                : "Droits expires - aucune prise en charge";
        return d;
    }

    @WebMethod(operationName = "emettreFeuilleDeSoins")
    @WebResult(name = "feuille")
    public FeuilleDeSoins emettreFeuilleDeSoins(@WebParam(name = "patientId") String patientId,
                                                @WebParam(name = "codeActe") String codeActe,
                                                @WebParam(name = "coefficient") int coefficient) {
        FeuilleDeSoins f = calculer(patientId, codeActe, coefficient);
        historique.add(f);
        return f;
    }

    @WebMethod(operationName = "consulterHistorique")
    @WebResult(name = "feuille")
    public List<FeuilleDeSoins> consulterHistorique(@WebParam(name = "patientId") String patientId) {
        return historique.stream().filter(f -> f.patientId.equals(patientId)).toList();
    }

    @WebMethod(operationName = "comparerGaranties")
    @WebResult(name = "comparaison")
    public ComparaisonGaranties comparerGaranties(@WebParam(name = "patientId") String patientId,
                                                  @WebParam(name = "codeActeA") String codeActeA,
                                                  @WebParam(name = "codeActeB") String codeActeB) {
        ComparaisonGaranties c = new ComparaisonGaranties();
        c.patientId = patientId;
        c.simulationA = calculer(patientId, codeActeA, 1);
        c.simulationB = calculer(patientId, codeActeB, 1);
        c.simulationA.numero = "SIMULATION";
        c.simulationB.numero = "SIMULATION";
        c.differencePartPatient = arrondi(c.simulationA.partPatient - c.simulationB.partPatient);
        c.conclusion = c.differencePartPatient > 0
                ? codeActeB + " coute moins cher au patient"
                : c.differencePartPatient < 0 ? codeActeA + " coute moins cher au patient" : "Meme reste a charge";
        return c;
    }

    // ------------------------------------------------------------------ calcul

    private FeuilleDeSoins calculer(String patientId, String codeActe, int coefficient) {
        Acte acte = NOMENCLATURE.getOrDefault(codeActe, new Acte("Acte inconnu", 0));
        Assure a = ASSURES.get(patientId);
        int taux = (a != null && a.droitsOuverts()) ? a.taux() : 0;
        int coef = Math.max(coefficient, 1);

        FeuilleDeSoins f = new FeuilleDeSoins();
        f.numero = String.format("FS-2026-%04d", compteur.incrementAndGet());
        f.patientId = patientId;
        f.codeActe = codeActe;
        f.libelleActe = acte.libelle();
        f.coefficient = coef;
        f.montantTotal = arrondi(acte.valeurLettre() * coef);
        f.tauxRemboursement = taux;
        f.partCNAM = arrondi(f.montantTotal * taux / 100.0);
        f.partPatient = arrondi(f.montantTotal - f.partCNAM);
        f.dateEmission = LocalDateTime.now().format(DateTimeFormatter.ISO_LOCAL_DATE_TIME);
        f.signature = "CERT-" + Integer.toHexString((f.numero + patientId + f.montantTotal).hashCode()).toUpperCase();
        return f;
    }

    private static double arrondi(double v) {
        return Math.round(v * 1000) / 1000.0;   // le dinar a 3 decimales (millimes)
    }
}
