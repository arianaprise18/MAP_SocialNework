package repository;

import domain.Prietenie;
import domain.Tuple;
import domain.Utilizator;
import domain.validation.Validator;

import domain.CererePrietenie;
import java.io.IOException;
import java.io.InputStream;
import java.util.EnumMap;
import java.util.Map;
import java.util.Optional;
import java.util.Properties;
import java.util.function.Function;

public class RepositoryFactory {
    private final RepositoryType repoType;
    private final Properties properties = new Properties();

    private final Map<RepositoryType, Function<Validator<Utilizator>, Repository<Long, Utilizator>>> userCreators = new EnumMap<>(RepositoryType.class);
    private final Map<RepositoryType, Function<Validator<Prietenie>, Repository<Tuple<Long, Long>, Prietenie>>> friendshipCreators = new EnumMap<>(RepositoryType.class);

    public RepositoryFactory() {
        try (InputStream input = getClass().getClassLoader().getResourceAsStream("config.properties")) {
            if (input == null) {
                throw new RepositoryException("Fisierul config.properties nu a fost gasit in classpath!");
            }
            properties.load(input);
        } catch (IOException e) {
            throw new RepositoryException("Eroare la incarcarea fisierului config.properties", e);
        }

        String typeStr = getRequiredProperty("repository.type").toUpperCase();

        try {
            this.repoType = RepositoryType.valueOf(typeStr);
        } catch (IllegalArgumentException e) {
            throw new RepositoryException("Tip de repository necunoscut: " + typeStr, e);
        }

        initCreators();
    }

    private String getRequiredProperty(String key) {
        return Optional.ofNullable(properties.getProperty(key))
                .map(String::trim)
                .filter(val -> !val.isEmpty())
                .orElseThrow(() -> new RepositoryException("Proprietatea obligatorie lipseste sau este vida: " + key));
    }

    private void initCreators() {
        userCreators.put(RepositoryType.MEMORY, InMemoryRepository::new);
        userCreators.put(RepositoryType.FILE, val -> {
            String filePath = getRequiredProperty("file.utilizatori");
            return new UtilizatorFileRepository(val, filePath);
        });
        userCreators.put(RepositoryType.DATABASE, val -> {
            String url = getRequiredProperty("db.url");
            String user = getRequiredProperty("db.user");
            String password = getRequiredProperty("db.password");
            return new UtilizatorDbRepository(val, url, user, password);
        });

        friendshipCreators.put(RepositoryType.MEMORY, InMemoryRepository::new);
        friendshipCreators.put(RepositoryType.FILE, val -> {
            String filePath = getRequiredProperty("file.prietenii");
            return new PrietenieFileRepository(val, filePath);
        });
        friendshipCreators.put(RepositoryType.DATABASE, val -> {
            String url = getRequiredProperty("db.url");
            String user = getRequiredProperty("db.user");
            String password = getRequiredProperty("db.password");
            return new PrietenieDbRepository(val, url, user, password);
        });
    }

    public Repository<Long, Utilizator> createUtilizatorRepository(Validator<Utilizator> validator) {
        return Optional.ofNullable(userCreators.get(repoType))
                .map(creator -> creator.apply(validator))
                .orElseThrow(() -> new RepositoryException("Tip de persistenta nesuportat: " + repoType));
    }

    public Repository<Tuple<Long, Long>, Prietenie> createPrietenieRepository(Validator<Prietenie> validator) {
        return Optional.ofNullable(friendshipCreators.get(repoType))
                .map(creator -> creator.apply(validator))
                .orElseThrow(() -> new RepositoryException("Tip de persistenta nesuportat: " + repoType));
    }

    /**
     * Reads the configured page size from {@code config.properties}.
     *
     * @return the positive page size
     * @throws IllegalArgumentException if {@code page.size} is missing, not an integer, or &lt;= 0
     */
    public int getPageSize() {
        String raw = getRequiredProperty("page.size");
        try {
            int size = Integer.parseInt(raw);
            if (size <= 0) {
                throw new IllegalArgumentException("Proprietatea page.size trebuie sa fie > 0!");
            }
            return size;
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException("Proprietatea page.size trebuie sa fie un numar intreg valid!", e);
        }
    }

    /**
     * Creates a JDBC repository for {@link CererePrietenie} entities.
     *
     * @param validator validator for friend requests
     * @return configured {@link CererePrietenieDbRepository}
     */
    public Repository<Long, CererePrietenie> createCererePrietenieRepository(Validator<CererePrietenie> validator) {
        String type = getRequiredProperty("repository.type").toUpperCase();
        if (!"DATABASE".equals(type)) {
            throw new IllegalArgumentException("Cererile de prietenie necesita repository.type=DATABASE!");
        }
        String url = getRequiredProperty("db.url");
        String user = getRequiredProperty("db.user");
        String password = getRequiredProperty("db.password");
        return new CererePrietenieDbRepository(url, user, password, validator);
    }
}