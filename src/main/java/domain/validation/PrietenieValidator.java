package domain.validation;

import domain.Prietenie;

/**
 * Validates {@link Prietenie} domain entities.
 */
public class PrietenieValidator implements Validator<Prietenie> {

    /**
     * Validates that both user IDs in a friendship are non-null and distinct.
     *
     * @param entity the friendship entity to validate
     * @throws ValidationException if the friendship IDs are missing or identical
     */
    @Override
    public void validate(Prietenie entity) {
        if (entity == null) {
            throw new ValidationException("Prietenia nu poate fi null!");
        }
        if (entity.getIdUser1() == null || entity.getIdUser2() == null) {
            throw new ValidationException("ID-urile utilizatorilor nu pot fi null!");
        }
        if (entity.getIdUser1().equals(entity.getIdUser2())) {
            throw new ValidationException("Un utilizator nu poate fi prieten cu el insusi!");
        }
        if (entity.getFriendsFrom() == null) {
            throw new ValidationException("Data prieteniei nu poate fi null!");
        }
    }
}