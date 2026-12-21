package com.smarthealth.orchestrator.web;

import com.smarthealth.grpc.Alerte;
import com.smarthealth.grpc.Gravite;
import com.smarthealth.grpc.Mesure;
import com.smarthealth.orchestrator.clients.TelemetrieGrpcClient;
import com.smarthealth.orchestrator.workflow.WorkflowExecution;
import com.smarthealth.orchestrator.workflow.WorkflowService;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * API REST de l'orchestrateur, utilisee par le client web (via la Gateway).
 * Le navigateur ne parle pas gRPC : c'est l'orchestrateur qui fait le pont.
 */
@RestController
@RequestMapping("/api")
public class OrchestratorController {

    private final WorkflowService workflow;
    private final TelemetrieGrpcClient telemetrie;

    public OrchestratorController(WorkflowService workflow, TelemetrieGrpcClient telemetrie) {
        this.workflow = workflow;
        this.telemetrie = telemetrie;
    }

    @GetMapping("/workflows")
    public List<WorkflowExecution> workflows() {
        return workflow.historique();
    }

    public record DemandeSimulation(String patientId, String type) {}

    /** Declencher le workflow a la main (demo) sans attendre une alerte du capteur. */
    @PostMapping("/workflows/simuler")
    public WorkflowExecution simuler(@RequestBody DemandeSimulation d) {
        String type = d.type() == null ? "TACHYCARDIE" : d.type();
        Alerte alerte = Alerte.newBuilder()
                .setId(UUID.randomUUID().toString().substring(0, 8))
                .setPatientId(d.patientId())
                .setType(type)
                .setGravite(Gravite.CRITIQUE)
                .setMessage("Alerte simulee depuis le client web")
                .setHorodatage(System.currentTimeMillis())
                .build();
        return workflow.traiter(alerte, "manuel");
    }

    /** Dernieres constantes vitales (appel gRPC unary vers le service de telemetrie). */
    @GetMapping("/telemetrie/mesures")
    public Map<String, Object> mesures() {
        try {
            List<Map<String, Object>> liste = telemetrie.dernieresMesures().stream()
                    .map(OrchestratorController::versMap).toList();
            return Map.of("connecte", true, "mesures", liste);
        } catch (Exception e) {
            return Map.of("connecte", false, "mesures", List.of(), "erreur", String.valueOf(e.getMessage()));
        }
    }

    private static Map<String, Object> versMap(Mesure m) {
        return Map.of(
                "patientId", m.getPatientId(),
                "frequenceCardiaque", m.getFrequenceCardiaque(),
                "spo2", m.getSpo2(),
                "temperature", m.getTemperature(),
                "chuteDetectee", m.getChuteDetectee(),
                "horodatage", m.getHorodatage());
    }
}
