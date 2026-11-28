package tn.esprit.gateway;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import reactor.core.publisher.Mono;

import java.time.LocalDateTime;
import java.util.Map;

@RestController
public class FallbackController {

    // @RequestMapping (et non @GetMapping) pour couvrir GET, POST, PUT, DELETE
    @RequestMapping("/fallback/candidat")
    public Mono<ResponseEntity<Map<String, Object>>> candidatFallback() {
        return Mono.just(ResponseEntity
                .status(HttpStatus.SERVICE_UNAVAILABLE)   // 503 : service indisponible
                .body(Map.of(
                        "message", "Service Candidat temporairement indisponible",
                        "degraded", true,
                        "timestamp", LocalDateTime.now().toString())));
    }
}