package esprit.canditature.dto;

import java.time.LocalDate;

public record ApplicationUpdateRequest(
        String motivation,
        LocalDate applicationDate
) {}