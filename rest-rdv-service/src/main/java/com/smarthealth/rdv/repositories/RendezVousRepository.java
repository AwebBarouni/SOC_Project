package com.smarthealth.rdv.repositories;

import com.smarthealth.rdv.entities.RendezVous;
import com.smarthealth.rdv.entities.StatutRdv;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDateTime;
import java.util.List;

public interface RendezVousRepository extends JpaRepository<RendezVous, Long> {
    List<RendezVous> findByPatientIdOrderByDateHeureDesc(String patientId);

    List<RendezVous> findByDateHeureBetweenAndStatutNot(LocalDateTime debut, LocalDateTime fin, StatutRdv statut);
}
