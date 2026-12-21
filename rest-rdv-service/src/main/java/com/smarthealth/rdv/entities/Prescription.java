package com.smarthealth.rdv.entities;

import jakarta.persistence.*;

import java.time.LocalDate;

/** Une ligne d'ordonnance. */
@Entity
public class Prescription {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    private String patientId;
    private String medecin;
    private LocalDate date;
    private String medicament;
    private String posologie;

    public Prescription() {
    }

    public Prescription(String patientId, String medecin, LocalDate date, String medicament, String posologie) {
        this.patientId = patientId;
        this.medecin = medecin;
        this.date = date;
        this.medicament = medicament;
        this.posologie = posologie;
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public String getPatientId() { return patientId; }
    public void setPatientId(String patientId) { this.patientId = patientId; }
    public String getMedecin() { return medecin; }
    public void setMedecin(String medecin) { this.medecin = medecin; }
    public LocalDate getDate() { return date; }
    public void setDate(LocalDate date) { this.date = date; }
    public String getMedicament() { return medicament; }
    public void setMedicament(String medicament) { this.medicament = medicament; }
    public String getPosologie() { return posologie; }
    public void setPosologie(String posologie) { this.posologie = posologie; }
}
