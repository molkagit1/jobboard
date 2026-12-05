package esprit.canditature.dto;

public record Address(Long id, String street, String houseNumber,
                      String zipCode, Long candidateId) {}