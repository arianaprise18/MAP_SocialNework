package repository;

import domain.Prietenie;
import domain.Tuple;
import domain.validation.Validator;

import java.time.LocalDateTime;
import java.time.format.DateTimeParseException;

/**
 * File repository implementation for Prietenie with {@link Long} user IDs.
 */
public class PrietenieFileRepository extends AbstractFileRepository<Tuple<Long, Long>, Prietenie> {

    public PrietenieFileRepository(Validator<Prietenie> validator, String fileName) {
        super(validator, fileName);
    }

    @Override
    protected Prietenie extractEntity(String line) {
        String[] tokens = line.split(";", -1);
        if (tokens.length < 3) {
            throw new IllegalArgumentException("Campuri insuficiente pentru prietenie");
        }
        try {
            Long id1 = Long.parseLong(tokens[0].trim());
            Long id2 = Long.parseLong(tokens[1].trim());
            LocalDateTime friendsFrom = LocalDateTime.parse(tokens[2].trim());
            return new Prietenie(id1, id2, friendsFrom);
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException("ID-urile utilizatorilor din prietenie sunt invalide", e);
        } catch (DateTimeParseException e) {
            throw new IllegalArgumentException("Data prieteniei este invalida", e);
        }
    }

    @Override
    protected String createEntityAsString(Prietenie entity) {
        return entity.getIdUser1() + ";" + entity.getIdUser2() + ";" + entity.getFriendsFrom().toString();
    }
}