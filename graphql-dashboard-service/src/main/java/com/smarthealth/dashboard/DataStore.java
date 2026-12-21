package com.smarthealth.dashboard;

import com.smarthealth.dashboard.model.Models.*;
import org.springframework.stereotype.Component;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;

/** "Base de donnees" en memoire du tableau de bord. */
@Component
public class DataStore {

    public final Map<String, Patient> patients = new ConcurrentHashMap<>();
    public final List<ConstanteVitale> constantes = new CopyOnWriteArrayList<>();
    public final List<Alerte> alertes = new CopyOnWriteArrayList<>();
    public final List<Traitement> traitements = new CopyOnWriteArrayList<>();
    public final List<Soin> soins = new CopyOnWriteArrayList<>();
    public final List<Intervention> interventions = new CopyOnWriteArrayList<>();

    public static String maintenant() {
        return LocalDateTime.now().withNano(0).format(DateTimeFormatter.ISO_LOCAL_DATE_TIME);
    }

    public DataStore() {
        put(new Patient("P001", "Ben Salah", "Ahmed", 68, "Cardiologie", "Hypertension", NiveauRisque.MOYEN));
        put(new Patient("P002", "Trabelsi", "Fatma", 77, "Cardiologie", "Insuffisance cardiaque", NiveauRisque.ELEVE));
        put(new Patient("P003", "Gharbi", "Mohamed", 39, "Pneumologie", "BPCO", NiveauRisque.MOYEN));
        put(new Patient("P004", "Jlassi", "Sarra", 31, "Medecine generale", "Diabete type 1", NiveauRisque.FAIBLE));

        String t = maintenant();
        constantes.add(new ConstanteVitale("P001", 82, 97, 36.8, t));
        constantes.add(new ConstanteVitale("P002", 96, 94, 37.1, t));
        constantes.add(new ConstanteVitale("P003", 88, 92, 37.0, t));
        constantes.add(new ConstanteVitale("P004", 74, 99, 36.6, t));

        String d = LocalDate.now().minusDays(10).toString();
        traitements.add(new Traitement("P001", "Amlodipine 5 mg", "1 cp le matin", d));
        traitements.add(new Traitement("P002", "Bisoprolol 2.5 mg", "1 cp par jour", d));
        traitements.add(new Traitement("P002", "Furosemide 40 mg", "1 cp le matin", d));
        traitements.add(new Traitement("P003", "Salbutamol", "2 bouffees si besoin", d));
        traitements.add(new Traitement("P004", "Insuline rapide", "selon glycemie", d));

        soins.add(new Soin("P001", LocalDate.now().minusDays(30).toString(), "C", "Consultation de suivi tension"));
        soins.add(new Soin("P002", LocalDate.now().minusDays(15).toString(), "CS", "Echographie cardiaque"));
        soins.add(new Soin("P002", LocalDate.now().minusDays(3).toString(), "V", "Visite a domicile infirmiere"));
        soins.add(new Soin("P003", LocalDate.now().minusDays(7).toString(), "CS", "Spirometrie"));
    }

    private void put(Patient p) {
        patients.put(p.id(), p);
    }
}
