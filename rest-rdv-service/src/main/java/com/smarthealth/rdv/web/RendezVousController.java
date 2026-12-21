package com.smarthealth.rdv.web;

import com.smarthealth.rdv.entities.RendezVous;
import com.smarthealth.rdv.entities.StatutRdv;
import com.smarthealth.rdv.repositories.PatientRepository;
import com.smarthealth.rdv.repositories.RendezVousRepository;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api")
@Tag(name = "Rendez-vous", description = "Creneaux disponibles et CRUD des rendez-vous")
public class RendezVousController {

    private final RendezVousRepository rdvs;
    private final PatientRepository patients;

    public RendezVousController(RendezVousRepository rdvs, PatientRepository patients) {
        this.rdvs = rdvs;
        this.patients = patients;
    }

    // ------------------------------------------------------------ creneaux

    @GetMapping("/creneaux")
    @Operation(summary = "Creneaux libres d'une journee (08h00-17h00, toutes les 30 min)")
    public List<LocalDateTime> creneauxLibres(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date) {
        LocalDate jour = date != null ? date : LocalDate.now().plusDays(1);
        Set<LocalDateTime> pris = rdvs.findByDateHeureBetweenAndStatutNot(
                        jour.atStartOfDay(), jour.plusDays(1).atStartOfDay(), StatutRdv.ANNULE)
                .stream().map(RendezVous::getDateHeure).collect(Collectors.toSet());
        List<LocalDateTime> libres = new ArrayList<>();
        for (LocalDateTime t = jour.atTime(8, 0); t.isBefore(jour.atTime(17, 0)); t = t.plusMinutes(30)) {
            if (!pris.contains(t) && t.isAfter(LocalDateTime.now())) libres.add(t);
        }
        return libres;
    }

    // ------------------------------------------------------------ CRUD

    @GetMapping("/rendezvous")
    @Operation(summary = "Lister tous les rendez-vous")
    public List<RendezVous> lister() {
        return rdvs.findAll();
    }

    @GetMapping("/rendezvous/{id}")
    @Operation(summary = "Consulter un rendez-vous")
    public RendezVous consulter(@PathVariable Long id) {
        return rdvs.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Rendez-vous " + id + " introuvable"));
    }

    @PostMapping("/rendezvous")
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Prendre un rendez-vous")
    public RendezVous creer(@RequestBody RendezVous r) {
        verifierPatient(r.getPatientId());
        r.setId(null);
        r.setStatut(StatutRdv.PLANIFIE);
        return rdvs.save(r);
    }

    @PutMapping("/rendezvous/{id}")
    @Operation(summary = "Modifier un rendez-vous (date, medecin, motif...)")
    public RendezVous modifier(@PathVariable Long id, @RequestBody RendezVous r) {
        RendezVous existant = consulter(id);
        if (r.getDateHeure() != null) existant.setDateHeure(r.getDateHeure());
        if (r.getMedecin() != null) existant.setMedecin(r.getMedecin());
        if (r.getSpecialite() != null) existant.setSpecialite(r.getSpecialite());
        if (r.getMotif() != null) existant.setMotif(r.getMotif());
        existant.setStatut(StatutRdv.MODIFIE);
        return rdvs.save(existant);
    }

    @DeleteMapping("/rendezvous/{id}")
    @Operation(summary = "Annuler un rendez-vous")
    public RendezVous annuler(@PathVariable Long id) {
        RendezVous r = consulter(id);
        r.setStatut(StatutRdv.ANNULE);
        return rdvs.save(r);
    }

    // ------------------------------------------------------------ urgence (utilise par l'orchestrateur)

    public record DemandeUrgence(String patientId, String motif, boolean ambulance) {}

    @PostMapping("/rendezvous/urgence")
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Reserver immediatement un creneau d'urgence (et envoyer une ambulance si demande)")
    public RendezVous urgence(@RequestBody DemandeUrgence d) {
        verifierPatient(d.patientId());
        // prochain quart d'heure
        LocalDateTime maintenant = LocalDateTime.now().truncatedTo(ChronoUnit.MINUTES);
        LocalDateTime creneau = maintenant.plusMinutes(15 - maintenant.getMinute() % 15);

        RendezVous r = new RendezVous(d.patientId(), "Medecin de garde", "Urgences", creneau, d.motif());
        r.setStatut(StatutRdv.URGENCE);
        r.setAmbulanceEnvoyee(d.ambulance());
        return rdvs.save(r);
    }

    private void verifierPatient(String patientId) {
        if (patientId == null || !patients.existsById(patientId)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Patient inconnu : " + patientId);
        }
    }
}
