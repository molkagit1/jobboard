package esprit.canditature.entity;

import jakarta.persistence.*;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.time.LocalDate;

@Entity
@Table(name = "applications",
        uniqueConstraints = @UniqueConstraint(
                name = "uk_candidate_job",
                columnNames = {"candidateId", "jobId"}))   // un candidat ne postule qu'une fois au même job
public class Application {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    // identifiant d'un candidat du microservice CANDIDAT (pas de @ManyToOne)
    @NotNull
    @Column(nullable = false)
    private Long candidateId;

    // identifiant d'un job du microservice JOB (pas de @ManyToOne)
    @NotNull
    @Column(nullable = false)
    private Long jobId;

    @NotBlank
    @Column(nullable = false, length = 1000)
    private String motivation;

    // facultative : date du jour par défaut
    private LocalDate applicationDate;

    @PrePersist
    void onCreate() {
        if (applicationDate == null) {
            applicationDate = LocalDate.now();
        }
    }

    public Application() {}

    public Application(Long candidateId, Long jobId, String motivation, LocalDate applicationDate) {
        this.candidateId = candidateId;
        this.jobId = jobId;
        this.motivation = motivation;
        this.applicationDate = applicationDate;
    }

    // ===== Getters / Setters =====
    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public Long getCandidateId() { return candidateId; }
    public void setCandidateId(Long candidateId) { this.candidateId = candidateId; }

    public Long getJobId() { return jobId; }
    public void setJobId(Long jobId) { this.jobId = jobId; }

    public String getMotivation() { return motivation; }
    public void setMotivation(String motivation) { this.motivation = motivation; }

    public LocalDate getApplicationDate() { return applicationDate; }
    public void setApplicationDate(LocalDate applicationDate) { this.applicationDate = applicationDate; }
}