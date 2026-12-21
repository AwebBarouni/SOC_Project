package com.smarthealth.orchestrator.clients;

import com.smarthealth.grpc.*;
import com.smarthealth.orchestrator.workflow.WorkflowService;
import io.grpc.ManagedChannel;
import io.grpc.ManagedChannelBuilder;
import io.grpc.stub.StreamObserver;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;

/**
 * Client gRPC :
 *  - s'abonne au flux d'alertes (SERVER STREAMING) et declenche le workflow pour chaque alerte
 *  - lit les dernieres mesures (UNARY) pour le client web
 */
@Component
public class TelemetrieGrpcClient {

    private final ManagedChannel channel;
    private final WorkflowService workflow;
    private final ScheduledExecutorService reconnexion = Executors.newSingleThreadScheduledExecutor();
    private volatile boolean connecte = false;

    public TelemetrieGrpcClient(@Value("${telemetrie.host}") String host, @Value("${telemetrie.port}") int port,
                                WorkflowService workflow) {
        this.channel = ManagedChannelBuilder.forAddress(host, port).usePlaintext().build();
        this.workflow = workflow;
    }

    public boolean estConnecte() {
        return connecte;
    }

    /** Au demarrage de l'application : s'abonner aux alertes. */
    @EventListener(ApplicationReadyEvent.class)
    public void sAbonner() {
        TelemetrieServiceGrpc.newStub(channel).surveillerAlertes(
                Abonnement.newBuilder().setAbonne("orchestrateur").build(),
                new StreamObserver<>() {
                    @Override
                    public void onNext(Alerte alerte) {
                        connecte = true;
                        workflow.traiterAsync(alerte, "gRPC");
                    }

                    @Override
                    public void onError(Throwable t) {
                        connecte = false;
                        System.out.println("Flux d'alertes gRPC indisponible (" + t.getMessage() + "), nouvel essai dans 5 s");
                        reconnexion.schedule(TelemetrieGrpcClient.this::sAbonner, 5, TimeUnit.SECONDS);
                    }

                    @Override
                    public void onCompleted() {
                        connecte = false;
                        reconnexion.schedule(TelemetrieGrpcClient.this::sAbonner, 5, TimeUnit.SECONDS);
                    }
                });
        connecte = true;
    }

    /** UNARY : dernieres mesures de tous les patients. */
    public List<Mesure> dernieresMesures() {
        return TelemetrieServiceGrpc.newBlockingStub(channel)
                .withDeadlineAfter(2, TimeUnit.SECONDS)
                .dernieresMesures(Vide.getDefaultInstance())
                .getMesuresList();
    }
}
