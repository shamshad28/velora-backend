package com.velora;

import io.zonky.test.db.postgres.embedded.EmbeddedPostgres;
import java.io.IOException;
import java.net.InetSocketAddress;
import java.net.Socket;
import java.nio.file.Path;
import java.util.Map;
import java.util.logging.Logger;
import org.springframework.context.ApplicationContextInitializer;
import org.springframework.context.ConfigurableApplicationContext;
import org.springframework.core.env.ConfigurableEnvironment;
import org.springframework.core.env.MapPropertySource;
import org.springframework.lang.NonNull;

/**
 * Starts an embedded PostgreSQL instance for local development when the configured
 * datasource targets localhost:5432 and no external PostgreSQL server is listening.
 */
final class LocalPostgresFallbackInitializer
        implements ApplicationContextInitializer<ConfigurableApplicationContext> {

    private static final Logger log = Logger.getLogger(LocalPostgresFallbackInitializer.class.getName());

    @Override
    @SuppressWarnings("resource") // EmbeddedPostgres is kept alive for the app lifetime and closed on JVM shutdown.
    public void initialize(@NonNull ConfigurableApplicationContext context) {
        ConfigurableEnvironment env = context.getEnvironment();
        String url = env.getProperty("spring.datasource.url", "");
        if (!targetsLocalPostgres(url) || isPortOpen("127.0.0.1", 5432, 300)) {
            return;
        }

        try {
            Path dataDir = Path.of("./.velora-pgdata").toAbsolutePath().normalize();
            EmbeddedPostgres pg = EmbeddedPostgres.builder()
                    .setDataDirectory(dataDir)
                    .setCleanDataDirectory(false)
                    .start();

            Runtime.getRuntime().addShutdownHook(new Thread(() -> {
                try {
                    pg.close();
                } catch (IOException ignored) {
                }
            }));

            Map<String, Object> overrides = Map.of(
                    "spring.datasource.url", pg.getJdbcUrl("postgres", "postgres"),
                    "spring.datasource.username", "postgres",
                    "spring.datasource.password", "postgres"
            );
            env.getPropertySources().addFirst(new MapPropertySource("veloraLocalPostgresFallback", overrides));
            log.info(() -> "No PostgreSQL on localhost:5432; started embedded PostgreSQL (data dir: " + dataDir + ")");
        } catch (IOException e) {
            throw new IllegalStateException("Failed to start local embedded PostgreSQL fallback", e);
        }
    }

    private static boolean targetsLocalPostgres(String url) {
        return url.startsWith("jdbc:postgresql://localhost:5432/")
                || url.startsWith("jdbc:postgresql://127.0.0.1:5432/");
    }

    private static boolean isPortOpen(String host, int port, int timeoutMs) {
        try (Socket socket = new Socket()) {
            socket.connect(new InetSocketAddress(host, port), timeoutMs);
            return true;
        } catch (IOException e) {
            return false;
        }
    }
}
