package fr.suivicandidatures;

import java.time.Clock;
import java.time.ZoneId;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.Bean;

@SpringBootApplication
public class SuiviCandidaturesApplication {

    public static void main(String[] args) {
        SpringApplication.run(SuiviCandidaturesApplication.class, args);
    }

    /** « Aujourd'hui » dépend du fuseau : une relance est due selon la date en France. */
    @Bean
    Clock clock() {
        return Clock.system(ZoneId.of("Europe/Paris"));
    }
}
