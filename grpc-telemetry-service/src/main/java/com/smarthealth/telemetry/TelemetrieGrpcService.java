package com.smarthealth.telemetry;

import com.smarthealth.grpc.*;
import io.grpc.stub.ServerCallStreamObserver;
import io.grpc.stub.StreamObserver;
import org.springframework.stereotype.Component;

import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;

/** Implementation du service gRPC defini dans telemetrie.proto. */
@Component
public class TelemetrieGrpcService extends TelemetrieServiceGrpc.TelemetrieServiceImplBase {

    private final DetecteurAlertes detecteur;

    /** derniere mesure recue pour chaque patient */
    private final Map<String, Mesure> dernieres = new ConcurrentHashMap<>();

    /** abonnes au flux d'alertes (server streaming) */
    private final List<StreamObserver<Alerte>> abonnes = new CopyOnWriteArrayList<>();

    public TelemetrieGrpcService(DetecteurAlertes detecteur) {
        this.detecteur = detecteur;
    }

    // ---------------------------------------------------------------- CLIENT STREAMING
    // Le capteur envoie des mesures en continu ; on renvoie un resume quand il termine.
    @Override
    public StreamObserver<Mesure> envoyerMesures(StreamObserver<ResumeEnvoi> reponse) {
        return new StreamObserver<>() {
            int nbMesures = 0;
            int nbAlertes = 0;

            @Override
            public void onNext(Mesure m) {
                nbMesures++;
                dernieres.put(m.getPatientId(), m);
                for (Alerte a : detecteur.analyser(m)) {
                    nbAlertes++;
                    diffuser(a);
                }
            }

            @Override
            public void onError(Throwable t) {
                System.out.println("Capteur deconnecte : " + t.getMessage());
            }

            @Override
            public void onCompleted() {
                reponse.onNext(ResumeEnvoi.newBuilder().setNombreMesures(nbMesures).setNombreAlertes(nbAlertes).build());
                reponse.onCompleted();
            }
        };
    }

    // ---------------------------------------------------------------- SERVER STREAMING
    // L'abonne recoit chaque nouvelle alerte tant qu'il reste connecte.
    @Override
    public void surveillerAlertes(Abonnement abonnement, StreamObserver<Alerte> flux) {
        System.out.println("Nouvel abonne aux alertes : " + abonnement.getAbonne());
        abonnes.add(flux);
        // retirer l'abonne quand il se deconnecte
        ((ServerCallStreamObserver<Alerte>) flux).setOnCancelHandler(() -> {
            abonnes.remove(flux);
            System.out.println("Abonne deconnecte : " + abonnement.getAbonne());
        });
    }

    // ---------------------------------------------------------------- UNARY
    @Override
    public void dernieresMesures(Vide requete, StreamObserver<ListeMesures> reponse) {
        reponse.onNext(ListeMesures.newBuilder()
                .addAllMesures(dernieres.values().stream()
                        .sorted(Comparator.comparing(Mesure::getPatientId)).toList())
                .build());
        reponse.onCompleted();
    }

    // ---------------------------------------------------------------- diffusion
    private void diffuser(Alerte a) {
        System.out.println("ALERTE " + a.getGravite() + " [" + a.getPatientId() + "] " + a.getType() + " : " + a.getMessage());
        for (StreamObserver<Alerte> abonne : abonnes) {
            try {
                synchronized (abonne) {   // un StreamObserver n'est pas thread-safe
                    abonne.onNext(a);
                }
            } catch (Exception e) {
                abonnes.remove(abonne);
            }
        }
    }
}
