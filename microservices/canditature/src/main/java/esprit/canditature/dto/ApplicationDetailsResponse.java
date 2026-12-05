package esprit.canditature.dto;

import esprit.canditature.entity.Application;

import java.time.LocalDate;

public record ApplicationDetailsResponse(Long id, String motivation, LocalDate applicationDate,
                                         Candidate candidate, JobDto job) {

    public static ApplicationDetailsResponse from(Application a, Candidate candidate, JobDto job) {
        return new ApplicationDetailsResponse(a.getId(), a.getMotivation(), a.getApplicationDate(),
                candidate, job);
    }
}