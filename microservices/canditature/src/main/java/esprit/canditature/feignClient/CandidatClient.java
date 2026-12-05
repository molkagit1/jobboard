package esprit.canditature.feignClient;

import esprit.canditature.dto.Candidate;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

// name = nom du service dans Eureka (aucune URL ni port en dur)
@FeignClient(name = "CANDIDAT")
public interface CandidatClient {

    // chemin exact du contrôleur de candidat
    @GetMapping("/api/candidates/{id}")
    Candidate findById(@PathVariable("id") Long id);
}