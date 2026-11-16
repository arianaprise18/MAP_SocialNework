package repository;

import domain.Utilizator;
import domain.validation.Validator;

public class UtilizatorFileRepository extends AbstractFileRepository<Long, Utilizator> {

    public UtilizatorFileRepository(Validator<Utilizator> validator, String fileName) {
        super(validator, fileName);
    }

    @Override
    protected Utilizator extractEntity(String line) {
        String[] tokens = line.split(";", -1);
        if (tokens.length < 4) {
            throw new IllegalArgumentException("Campuri insuficiente pe linie");
        }
        Long id = Long.parseLong(tokens[0].trim());
        String gmail = tokens[1].trim();
        String firstName = tokens[2].trim();
        String lastName = tokens[3].trim();
        Utilizator user = new Utilizator(gmail, firstName, lastName);
        user.setId(id);
        return user;
    }

    @Override
    protected String createEntityAsString(Utilizator entity) {
        return entity.getId() + ";" + entity.getGmail() + ";" + entity.getFirstName() + ";" + entity.getLastName();
    }
}