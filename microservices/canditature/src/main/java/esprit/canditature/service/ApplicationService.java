package esprit.canditature.service;

import esprit.canditature.dto.*;
import esprit.canditature.entity.Application;
import esprit.canditature.exception.BadRequestException;
import esprit.canditature.exception.ConflictException;
import esprit.canditature.exception.ResourceNotFoundException;
import esprit.canditature.feignClient.CandidatClient;
import esprit.canditature.feignClient.JobClient;
import esprit.canditature.repository.ApplicationRepository;
import feign.FeignException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;

@Service
public class ApplicationService {

    private final ApplicationRepository repository;
    private final CandidatClient candidatClient;
    private final JobClient jobClient;

    public ApplicationService(ApplicationRepository repository,
                              CandidatClient candidatClient,
                              JobClient jobClient) {
        this.repository = repository;
        this.candidatClient = candidatClient;
        this.jobClient = jobClient;
    }

    // =====================================================================
    // GET /applications  (filtres optionnels candidateId, jobId)
    // =====================================================================
    @Transactional(readOnly = true)
    public List<ApplicationResponse> findAll(Long candidateId, Long jobId) {
        List<Application> list;
        if (candidateId != null && jobId != null) {
            list = repository.findByCandidateIdAndJobId(candidateId, jobId);
        } else if (candidateId != null) {
            list = repository.findByCandidateId(candidateId);
        } else if (jobId != null) {
            list = repository.findByJobId(jobId);
        } else {
            list = repository.findAll();
        }
        return list.stream().map(ApplicationResponse::from).toList();
    }

    // =====================================================================
    // GET /applications/{id}  -> candidature enrichie (2 appels Feign)
    // =====================================================================
    @Transactional(readOnly = true)
    public ApplicationDetailsResponse findById(Long id) {
        Application application = getOrThrow(id);
        Candidate candidate = fetchCandidate(application.getCandidateId()); // appel Feign n°1
        JobDto job = fetchJob(application.getJobId());                      // appel Feign n°2
        return ApplicationDetailsResponse.from(application, candidate, job);
    }

    // =====================================================================
    // POST /applications  -> postuler (règles 1 à 5)
    // =====================================================================
    @Transactional
    public ApplicationResponse create(ApplicationRequest request) {

        // Règle 1 : le candidat doit exister (appel CandidatClient), sinon 404
        fetchCandidate(request.candidateId());

        // Règle 2 : le job doit exister (appel JobClient), sinon 404
        JobDto job = fetchJob(request.jobId());

        // Règle 3 : le job doit être disponible, sinon 409
        if (!Boolean.TRUE.equals(job.available())) {
            throw new ConflictException("Le job " + job.id() + " n'est plus disponible (fermé)");
        }

        // Règle 4 : un candidat ne peut postuler qu'une seule fois au même job, sinon 409
        if (repository.existsByCandidateIdAndJobId(request.candidateId(), request.jobId())) {
            throw new ConflictException("Le candidat " + request.candidateId()
                    + " a déjà postulé au job " + request.jobId());
        }

        // Règle 5 : applicationDate ne peut pas être dans le futur, sinon 400
        checkDateNotInFuture(request.applicationDate());

        Application application = new Application(
                request.candidateId(),
                request.jobId(),
                request.motivation(),
                request.applicationDate()   // null -> date du jour (@PrePersist)
        );
        return ApplicationResponse.from(repository.save(application));
    }

    // =====================================================================
    // PUT /applications/{id}  -> modifier la motivation ou la date
    // =====================================================================
    @Transactional
    public ApplicationResponse update(Long id, ApplicationUpdateRequest request) {
        Application application = getOrThrow(id);

        if (request.motivation() != null) {
            if (request.motivation().isBlank()) {
                throw new BadRequestException("La motivation ne peut pas être vide");
            }
            application.setMotivation(request.motivation());
        }
        if (request.applicationDate() != null) {
            checkDateNotInFuture(request.applicationDate());   // règle 5
            application.setApplicationDate(request.applicationDate());
        }
        return ApplicationResponse.from(repository.save(application));
    }

    // =====================================================================
    // DELETE /applications/{id}  -> retirer une candidature
    // =====================================================================
    @Transactional
    public void delete(Long id) {
        Application application = getOrThrow(id);
        repository.delete(application);
    }

    // =====================================================================
    // Méthodes utilitaires
    // =====================================================================
    private Application getOrThrow(Long id) {
        return repository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Candidature " + id + " introuvable"));
    }

    // Appel Feign vers CANDIDAT : 404 distant -> 404 métier avec un message clair
    private Candidate fetchCandidate(Long candidateId) {
        try {
            return candidatClient.findById(candidateId);
        } catch (FeignException.NotFound e) {
            throw new ResourceNotFoundException("Candidat " + candidateId + " introuvable");
        }
    }

    // Appel Feign vers JOB : 404 distant -> 404 métier avec un message clair
    private JobDto fetchJob(Long jobId) {
        try {
            return jobClient.findById(jobId);
        } catch (FeignException.NotFound e) {
            throw new ResourceNotFoundException("Job " + jobId + " introuvable");
        }
    }

    private void checkDateNotInFuture(LocalDate date) {
        if (date != null && date.isAfter(LocalDate.now())) {
            throw new BadRequestException("applicationDate (" + date + ") ne peut pas être dans le futur");
        }
    }
}