package esprit.canditature.dto;

public record Candidate(Long id, String firstname, String lastname,
                        String email, Address address) {}