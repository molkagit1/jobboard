package tn.esprit.gateway;

import io.github.resilience4j.circuitbreaker.CircuitBreakerConfig;
import io.github.resilience4j.timelimiter.TimeLimiterConfig;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.cloud.circuitbreaker.resilience4j.ReactiveResilience4JCircuitBreakerFactory;
import org.springframework.cloud.client.circuitbreaker.Customizer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.time.Duration;

@Configuration
public class CircuitBreakerConfiguration {

    private static final Logger log = LoggerFactory.getLogger(CircuitBreakerConfiguration.class);

    @Bean
    public Customizer<ReactiveResilience4JCircuitBreakerFactory> candidatCircuitBreaker() {
        return factory -> {

            // 1) Réglages du circuit "candidatCB" (même nom que dans application.properties)
            factory.configure(builder -> builder
                            .circuitBreakerConfig(CircuitBreakerConfig.custom()
                                    .slidingWindowSize(5)                            // on observe les 5 derniers appels
                                    .minimumNumberOfCalls(3)                         // au moins 3 appels avant de décider
                                    .failureRateThreshold(50)                        // >= 50 % d'échecs -> OPEN
                                    .waitDurationInOpenState(Duration.ofSeconds(10)) // reste OPEN pendant 10 s
                                    .permittedNumberOfCallsInHalfOpenState(2)        // 2 appels de test en HALF_OPEN
                                    .build())
                            .timeLimiterConfig(TimeLimiterConfig.custom()
                                    .timeoutDuration(Duration.ofSeconds(3))          // réponse > 3 s = échec
                                    .build()),
                    "candidatCB");

            // 2) Afficher chaque changement d'état dans la console
            factory.addCircuitBreakerCustomizer(cb -> cb.getEventPublisher()
                            .onStateTransition(e -> log.warn(">>> CircuitBreaker [{}] : {}",
                                    e.getCircuitBreakerName(), e.getStateTransition())),
                    "candidatCB");
        };
    }
}