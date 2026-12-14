package com.velora;

import java.util.TimeZone;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

@SpringBootApplication
public class VeloraApplication {

    static {
        normalizeTimeZone();
    }

    /** PostgreSQL tzdata rejects the legacy Windows JVM ID "Asia/Calcutta"; map it to "Asia/Kolkata". */
    public static void normalizeTimeZone() {
        if ("Asia/Calcutta".equals(TimeZone.getDefault().getID())) {
            TimeZone.setDefault(TimeZone.getTimeZone("Asia/Kolkata"));
        }
    }

    public static void main(String[] args) {
        SpringApplication app = new SpringApplication(VeloraApplication.class);
        app.addInitializers(new LocalPostgresFallbackInitializer());
        app.run(args);
    }
}
