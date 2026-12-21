package com.smarthealth.rdv.web;

import com.smarthealth.rdv.entities.Patient;
import com.smarthealth.rdv.entities.Prescription;
import com.smarthealth.rdv.entities.RendezVous;
import com.smarthealth.rdv.repositories.PatientRepository;
import com.smarthealth.rdv.repositories.PrescriptionRepository;
import com.smarthealth.rdv.repositories.RendezVousRepository;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@RestController
@RequestMapping("/api/patients")
@Tag(name = "Patients", description = "Profil patient, historique des ordonnances et des rendez-vous")
public class PatientController {

    private final PatientRepository patients;
    private final PrescriptionRepository prescriptions;
    private final RendezVousRepository rdvs;

    public PatientController(PatientRepository patients, PrescriptionRepository prescriptions, RendezVousRepository rdvs) {
        this.patients = patients;
        this.prescriptions = prescriptions;
        this.rdvs = rdvs;
    }

    @GetMapping
    @Operation(summary = "Lister les patients")
    public List<Patient> lister() {
        return patients.findAll();
    }

    @GetMapping("/{id}")
    @Operation(summary = "Consulter le profil d'un patient")
    public Patient consulter(@PathVariable String id) {
        return patients.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Patient " + id + " introuvable"));
    }

    @PutMapping("/{id}")
    @Operation(summary = "Mettre a jour le profil / les coordonnees du patient")
    public Patient mettreAJour(@PathVariable String id, @RequestBody Patient p) {
        consulter(id);   // 404 si inexistant
        p.setId(id);
        return patients.save(p);
    }

    @GetMapping("/{id}/prescriptions")
    @Operation(summary = "Historique des prescriptions / ordonnances du patient")
    public List<Prescription> prescriptions(@PathVariable String id) {
        return prescriptions.findByPatientIdOrderByDateDesc(id);
    }

    @GetMapping("/{id}/rendezvous")
    @Operation(summary = "Rendez-vous du patient")
    public List<RendezVous> rendezVous(@PathVariable String id) {
        return rdvs.findByPatientIdOrderByDateHeureDesc(id);
    }
}
