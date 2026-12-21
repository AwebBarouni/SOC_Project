package com.smarthealth.iot;

import com.smarthealth.grpc.Mesure;
import com.smarthealth.grpc.ResumeEnvoi;
import com.smarthealth.grpc.TelemetrieServiceGrpc;
import io.grpc.ManagedChannel;
import io.grpc.ManagedChannelBuilder;
import io.grpc.stub.StreamObserver;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.Bean;

import java.util.List;
import java.util.Random;

/**
 * Capteurs IoT virtuels : chaque patient a un capteur qui envoie ses constantes vitales
 * en CLIENT STREAMING gRPC. De temps en temps une valeur critique est generee.
 */
@SpringBootApplication
public class SimulateurApplication {

    @Value("${telemetrie.host}") String host;
    @Value("${telemetrie.port}") int port;
    @Value("${capteurs.patients}") List<String> patients;
    @Value("${capteurs.intervalle-ms}") long intervalle;
    @Value("${capteurs.probabilite-critique}") double probaCritique;

    private final Random random = new Random();

    public static void main(String[] args) {
        SpringApplication.run(SimulateurApplication.class, args);
    }

    @Bean
    CommandLineRunner demarrerCapteurs() {
        return args -> {
            ManagedChannel channel = ManagedChannelBuilder.forAddress(host, port).usePlaintext().build();
            TelemetrieServiceGrpc.TelemetrieServiceStub stub = TelemetrieServiceGrpc.newStub(channel);
            for (String patientId : patients) {
                new Thread(() -> capteur(stub, patientId), "capteur-" + patientId).start();
            }
        };
    }

    /** Boucle d'un capteur : ouvre un stream et envoie une mesure toutes les N ms. Se reconnecte si erreur. */
    private void capteur(TelemetrieServiceGrpc.TelemetrieServiceStub stub, String patientId) {
        while (true) {
            final boolean[] coupe = {false};
            StreamObserver<Mesure> flux = stub.envoyerMesures(new StreamObserver<ResumeEnvoi>() {
                @Override
                public void onNext(ResumeEnvoi r) {
                    System.out.println(patientId + " : " + r.getNombreMesures() + " mesures envoyees");
                }

                @Override
                public void onError(Throwable t) {
                    coupe[0] = true;
                }

                @Override
                public void onCompleted() {
                }
            });
            System.out.println("Capteur " + patientId + " connecte a " + host + ":" + port);
            try {
                while (!coupe[0]) {
                    Mesure m = mesurer(patientId);
                    flux.onNext(m);
                    Thread.sleep(intervalle);
                }
                System.out.println("Capteur " + patientId + " : connexion perdue, nouvel essai dans 5 s");
                Thread.sleep(5000);
            } catch (InterruptedException e) {
                flux.onCompleted();
                return;
            }
        }
    }

    /** Genere une mesure "normale" autour des valeurs habituelles du patient, ou une mesure critique. */
    private Mesure mesurer(String patientId) {
        int fcBase = switch (patientId) {
            case "P002" -> 95;
            case "P003" -> 88;
            case "P004" -> 72;
            default -> 80;
        };
        int fc = fcBase + random.nextInt(11) - 5;
        int spo2 = 94 + random.nextInt(5);
        double temp = Math.round((36.5 + random.nextDouble() * 0.8) * 10) / 10.0;
        boolean chute = false;

        if (random.nextDouble() < probaCritique) {
            switch (random.nextInt(4)) {
                case 0 -> fc = 150 + random.nextInt(30);      // tachycardie / crise cardiaque
                case 1 -> fc = 30 + random.nextInt(8);        // bradycardie
                case 2 -> spo2 = 80 + random.nextInt(8);      // detresse respiratoire
                default -> chute = true;                      // chute
            }
            System.out.println("!! Evenement critique simule pour " + patientId);
        }

        return Mesure.newBuilder()
                .setPatientId(patientId)
                .setFrequenceCardiaque(fc)
                .setSpo2(spo2)
                .setTemperature(temp)
                .setChuteDetectee(chute)
                .setHorodatage(System.currentTimeMillis())
                .build();
    }
}
