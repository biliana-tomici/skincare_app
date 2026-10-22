package com.skincareai;

import java.io.IOException;
import java.nio.file.Path;

import org.springframework.boot.SpringApplication;

import io.zonky.test.db.postgres.embedded.EmbeddedPostgres;

/**
 * Runs the backend against an embedded PostgreSQL, for local development without Docker or a database server:
 * {@code ./mvnw spring-boot:test-run}. Data is kept in {@code target/dev-postgres} until {@code mvn clean}.
 */
public class LocalDevApplication {

    public static void main(String[] args) throws IOException {
        Path dataDir = Path.of("target", "dev-postgres").toAbsolutePath();
        EmbeddedPostgres postgres = EmbeddedPostgres.builder()
                .setDataDirectory(dataDir)
                .setCleanDataDirectory(false)
                .setPort(54329)
                .start();
        Runtime.getRuntime().addShutdownHook(new Thread(() -> {
            try {
                postgres.close();
            } catch (IOException ignored) {
                // shutting down anyway
            }
        }));

        System.setProperty("spring.datasource.url", postgres.getJdbcUrl("postgres", "postgres"));
        System.setProperty("spring.datasource.username", "postgres");
        System.setProperty("spring.datasource.password", "");
        SpringApplication.run(SkincareApplication.class, args);
    }
}
