package esprit.canditature.dto;

import esprit.canditature.entity.Application;

import java.time.LocalDate;

public record ApplicationResponse(Long id, Long candidateId, Long jobId,
                                  String motivation, LocalDate applicationDate) {

    public static ApplicationResponse from(Application a) {
        return new ApplicationResponse(a.getId(), a.getCandidateId(), a.getJobId(),
                a.getMotivation(), a.getApplicationDate());
    }
}