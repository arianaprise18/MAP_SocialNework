package domain.validation;

import domain.CererePrietenie;

/**
 * Validates {@link CererePrietenie} instances before saving or updating.
 */
public class CererePrietenieValidator implements Validator<CererePrietenie> {

    /**
     * Validates all required fields of a friend request.
     *
     * @param entity the friend request to validate
     * @throws ValidationException if one or more fields are invalid
     */
    @Override
    public void validate(CererePrietenie entity) throws ValidationException {
        if (entity == null) {
            throw new ValidationException("Cererea de prietenie nu poate fi null!");
        }
        StringBuilder errors = new StringBuilder();
        if (entity.getFrom() == null || entity.getFrom() <= 0) {
            errors.append("ID-ul expeditorului este invalid! ");
        }
        if (entity.getTo() == null || entity.getTo() <= 0) {
            errors.append("ID-ul destinatarului este invalid! ");
        }
        if (entity.getFrom() != null && entity.getFrom().equals(entity.getTo())) {
            errors.append("Nu puteti trimite o cerere de prietenie catre dumneavoastra! ");
        }
        if (entity.getStatus() == null) {
            errors.append("Statusul cererii nu poate fi null! ");
        }
        if (entity.getDate() == null) {
            errors.append("Data cererii nu poate fi null! ");
        }
        if (!errors.isEmpty()) {
            throw new ValidationException(errors.toString().trim());
        }
    }
}