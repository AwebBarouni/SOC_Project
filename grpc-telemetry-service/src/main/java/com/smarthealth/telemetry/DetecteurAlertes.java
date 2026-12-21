package com.smarthealth.telemetry;

import com.smarthealth.grpc.Alerte;
import com.smarthealth.grpc.Gravite;
import com.smarthealth.grpc.Mesure;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/** Compare chaque mesure aux seuils critiques et produit des alertes. */
@Component
public class DetecteurAlertes {

    @Value("${seuil.fc.max}") int fcMax;
    @Value("${seuil.fc.min}") int fcMin;
    @Value("${seuil.spo2.min}") int spo2Min;
    @Value("${seuil.temperature.max}") double tempMax;
    @Value("${alerte.anti-rebond.secondes}") long antiRebond;

    /** derniere alerte envoyee pour "patient:type" (anti-rebond) */
    private final Map<String, Long> dernierEnvoi = new ConcurrentHashMap<>();

    public List<Alerte> analyser(Mesure m) {
        List<Alerte> alertes = new ArrayList<>();
        if (m.getFrequenceCardiaque() > fcMax)
            ajouter(alertes, m, "TACHYCARDIE", Gravite.CRITIQUE,
                    "Frequence cardiaque " + m.getFrequenceCardiaque() + " bpm (> " + fcMax + ") - suspicion de crise cardiaque");
        if (m.getFrequenceCardiaque() > 0 && m.getFrequenceCardiaque() < fcMin)
            ajouter(alertes, m, "BRADYCARDIE", Gravite.CRITIQUE,
                    "Frequence cardiaque " + m.getFrequenceCardiaque() + " bpm (< " + fcMin + ")");
        if (m.getSpo2() > 0 && m.getSpo2() < spo2Min)
            ajouter(alertes, m, "DETRESSE_RESPIRATOIRE", Gravite.CRITIQUE,
                    "SpO2 " + m.getSpo2() + " % (< " + spo2Min + " %)");
        if (m.getChuteDetectee())
            ajouter(alertes, m, "CHUTE", Gravite.CRITIQUE, "Chute detectee par l'accelerometre");
        if (m.getTemperature() > tempMax)
            ajouter(alertes, m, "FIEVRE", Gravite.ELEVEE, "Temperature " + m.getTemperature() + " C");
        return alertes;
    }

    private void ajouter(List<Alerte> liste, Mesure m, String type, Gravite g, String message) {
        String cle = m.getPatientId() + ":" + type;
        long maintenant = System.currentTimeMillis();
        Long dernier = dernierEnvoi.get(cle);
        if (dernier != null && maintenant - dernier < antiRebond * 1000) return;   // deja signale recemment
        dernierEnvoi.put(cle, maintenant);
        liste.add(Alerte.newBuilder()
                .setId(UUID.randomUUID().toString().substring(0, 8))
                .setPatientId(m.getPatientId())
                .setType(type)
                .setGravite(g)
                .setMessage(message)
                .setMesure(m)
                .setHorodatage(maintenant)
                .build());
    }
}
