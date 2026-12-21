package com.smarthealth.rdv.entities;

import jakarta.persistence.*;

import java.time.LocalDateTime;

@Entity
public class RendezVous {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    private String patientId;
    private String medecin;
    private String specialite;
    private LocalDateTime dateHeure;
    private String motif;
    @Enumerated(EnumType.STRING)
    private StatutRdv statut = StatutRdv.PLANIFIE;
    private boolean ambulanceEnvoyee;

    public RendezVous() {
    }

    public RendezVous(String patientId, String medecin, String specialite, LocalDateTime dateHeure, String motif) {
        this.patientId = patientId;
        this.medecin = medecin;
        this.specialite = specialite;
        this.dateHeure = dateHeure;
        this.motif = motif;
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public String getPatientId() { return patientId; }
    public void setPatientId(String patientId) { this.patientId = patientId; }
    public String getMedecin() { return medecin; }
    public void setMedecin(String medecin) { this.medecin = medecin; }
    public String getSpecialite() { return specialite; }
    public void setSpecialite(String specialite) { this.specialite = specialite; }
    public LocalDateTime getDateHeure() { return dateHeure; }
    public void setDateHeure(LocalDateTime dateHeure) { this.dateHeure = dateHeure; }
    public String getMotif() { return motif; }
    public void setMotif(String motif) { this.motif = motif; }
    public StatutRdv getStatut() { return statut; }
    public void setStatut(StatutRdv statut) { this.statut = statut; }
    public boolean isAmbulanceEnvoyee() { return ambulanceEnvoyee; }
    public void setAmbulanceEnvoyee(boolean ambulanceEnvoyee) { this.ambulanceEnvoyee = ambulanceEnvoyee; }
}
