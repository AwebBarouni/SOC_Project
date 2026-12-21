package com.smarthealth.telemetry;

import io.grpc.Server;
import io.grpc.ServerBuilder;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.Bean;

@SpringBootApplication
public class TelemetryApplication {

    public static void main(String[] args) {
        SpringApplication.run(TelemetryApplication.class, args);
    }

    /** Demarre le serveur gRPC (comme GrpcServer du TP4) et le garde en vie. */
    @Bean
    CommandLineRunner demarrerServeurGrpc(TelemetrieGrpcService service, @Value("${grpc.port}") int port) {
        return args -> {
            Server server = ServerBuilder.forPort(port).addService(service).build().start();
            System.out.println("Serveur gRPC de telemetrie demarre sur le port " + port);
            Thread t = new Thread(() -> {
                try {
                    server.awaitTermination();
                } catch (InterruptedException ignored) {
                }
            }, "grpc-await");
            t.setDaemon(false);   // empeche la JVM de s'arreter
            t.start();
        };
    }
}
