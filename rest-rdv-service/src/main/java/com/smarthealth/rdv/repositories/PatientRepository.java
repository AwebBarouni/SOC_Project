package com.smarthealth.rdv.repositories;

import com.smarthealth.rdv.entities.Patient;
import org.springframework.data.jpa.repository.JpaRepository;

public interface PatientRepository extends JpaRepository<Patient, String> {
}
