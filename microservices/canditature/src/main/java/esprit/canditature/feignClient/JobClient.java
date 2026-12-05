package esprit.canditature.feignClient;

import esprit.canditature.dto.JobDto;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

// name = nom du service dans Eureka (aucune URL ni port en dur)
@FeignClient(name = "JOB")
public interface JobClient {

    // chemin exact du contrôleur de job
    @GetMapping("/api/jobs/{id}")
    JobDto findById(@PathVariable("id") Long id);
}