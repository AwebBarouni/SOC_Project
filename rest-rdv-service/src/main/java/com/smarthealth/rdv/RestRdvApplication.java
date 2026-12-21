package com.smarthealth.rdv;

import com.smarthealth.rdv.entities.*;
import com.smarthealth.rdv.repositories.*;
import io.swagger.v3.oas.annotations.OpenAPIDefinition;
import io.swagger.v3.oas.annotations.info.Info;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.Bean;

import java.time.LocalDate;

@SpringBootApplication
@OpenAPIDefinition(info = @Info(title = "Portail Patient & Rendez-vous", version = "1.0",
        description = "Service REST du projet Smart Healthcare : patients, rendez-vous, creneaux, ordonnances"))
public class RestRdvApplication {

    public static void main(String[] args) {
        SpringApplication.run(RestRdvApplication.class, args);
    }

    /** Donnees de demonstration (memes identifiants patients P001..P004 dans tous les services). */
    @Bean
    CommandLineRunner seed(PatientRepository patients, RendezVousRepository rdvs, PrescriptionRepository prescriptions) {
        return args -> {
            patients.save(new Patient("P001", "Ben Salah", "Ahmed", "08123456", "+216 22 111 222", "ahmed.bensalah@mail.tn", "Ariana"));
            patients.save(new Patient("P002", "Trabelsi", "Fatma", "07456123", "+216 98 333 444", "fatma.trabelsi@mail.tn", "Tunis"));
            patients.save(new Patient("P003", "Gharbi", "Mohamed", "09887766", "+216 55 666 777", "m.gharbi@mail.tn", "Sousse"));
            patients.save(new Patient("P004", "Jlassi", "Sarra", "11223344", "+216 50 888 999", "sarra.jlassi@mail.tn", "Bizerte"));

            LocalDate demain = LocalDate.now().plusDays(1);
            rdvs.save(new RendezVous("P001", "Dr. Mansour", "Cardiologie", demain.atTime(9, 0), "Controle tension"));
            rdvs.save(new RendezVous("P002", "Dr. Mansour", "Cardiologie", demain.atTime(10, 30), "Suivi insuffisance cardiaque"));
            rdvs.save(new RendezVous("P003", "Dr. Kefi", "Pneumologie", demain.atTime(14, 0), "Suivi BPCO"));

            prescriptions.save(new Prescription("P001", "Dr. Mansour", LocalDate.now().minusDays(20), "Amlodipine 5 mg", "1 comprime le matin"));
            prescriptions.save(new Prescription("P002", "Dr. Mansour", LocalDate.now().minusDays(10), "Bisoprolol 2.5 mg", "1 comprime par jour"));
            prescriptions.save(new Prescription("P002", "Dr. Mansour", LocalDate.now().minusDays(10), "Furosemide 40 mg", "1 comprime le matin"));
            prescriptions.save(new Prescription("P003", "Dr. Kefi", LocalDate.now().minusDays(5), "Salbutamol inhalateur", "2 bouffees si besoin"));
        };
    }
}
