package esprit.canditature.controller;

import esprit.canditature.dto.*;
import esprit.canditature.service.ApplicationService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import java.net.URI;
import java.util.List;

@RestController
@RequestMapping("/mic3/candidature/applications")
public class ApplicationController {

    private final ApplicationService service;

    public ApplicationController(ApplicationService service) {
        this.service = service;
    }

    // GET /mic3/candidature/applications?candidateId=1&jobId=1  (filtres optionnels)
    @GetMapping
    public List<ApplicationResponse> findAll(
            @RequestParam(required = false) Long candidateId,
            @RequestParam(required = false) Long jobId) {
        return service.findAll(candidateId, jobId);
    }

    // GET /mic3/candidature/applications/{id}  -> enrichie avec candidat + job (2 appels Feign)
    @GetMapping("/{id}")
    public ApplicationDetailsResponse findById(@PathVariable Long id) {
        return service.findById(id);
    }

    // POST /mic3/candidature/applications  -> postuler (règles 1 à 5) -> 201 Created
    @PostMapping
    public ResponseEntity<ApplicationResponse> create(@Valid @RequestBody ApplicationRequest request) {
        ApplicationResponse created = service.create(request);
        URI location = ServletUriComponentsBuilder.fromCurrentRequest()
                .path("/{id}").buildAndExpand(created.id()).toUri();
        return ResponseEntity.created(location).body(created);
    }

    // PUT /mic3/candidature/applications/{id}  -> modifier la motivation ou la date
    @PutMapping("/{id}")
    public ApplicationResponse update(@PathVariable Long id,
                                      @RequestBody ApplicationUpdateRequest request) {
        return service.update(id, request);
    }

    // DELETE /mic3/candidature/applications/{id}  -> retirer une candidature -> 204 No Content
    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable Long id) {
        service.delete(id);
    }
}