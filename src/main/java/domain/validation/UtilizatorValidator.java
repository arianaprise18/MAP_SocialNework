package domain.validation;

import domain.Utilizator;

/**
 * Validates {@link Utilizator} domain entities before persistence operations.
 */
public class UtilizatorValidator implements Validator<Utilizator> {

    /**
     * Validates a user's gmail, first name, and last name.
     *
     * @param entity the user entity to validate
     * @throws ValidationException if the user or any required field is invalid
     */
    @Override
    public void validate(Utilizator entity) {
        if (entity == null) {
            throw new ValidationException("Utilizatorul nu poate fi null!");
        }
        StringBuilder errors = new StringBuilder();
        if (entity.getGmail() == null || !entity.getGmail().trim().endsWith("@gmail.com")) {
            errors.append("Adresa de Gmail trebuie sa fie valida (@gmail.com)! ");
        }
        if (entity.getFirstName() == null || entity.getFirstName().trim().isEmpty()) {
            errors.append("Prenumele nu poate fi vid! ");
        }
        if (entity.getLastName() == null || entity.getLastName().trim().isEmpty()) {
            errors.append("Numele nu poate fi vid! ");
        }
        if (!errors.isEmpty()) {
            throw new ValidationException(errors.toString().trim());
        }
    }
}