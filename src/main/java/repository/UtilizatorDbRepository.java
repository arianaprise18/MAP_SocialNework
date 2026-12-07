package repository;

import domain.Utilizator;
import domain.validation.Validator;
import util.paging.Page;
import util.paging.Pageable;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * JDBC Repository implementation for {@link Utilizator} entities backed by PostgreSQL,
 * supporting paginated retrieval.
 */
public class UtilizatorDbRepository implements PagingRepository<Long, Utilizator> {
    private final String url;
    private final String username;
    private final String password;
    private final Validator<Utilizator> validator;

    public UtilizatorDbRepository(Validator<Utilizator> validator, String url, String username, String password) {
        this.validator = validator;
        this.url = url;
        this.username = username;
        this.password = password;
    }

    @Override
    public Optional<Utilizator> findOne(Long id) {
        if (id == null) {
            throw new IllegalArgumentException("ID must not be null!");
        }
        String sql = "SELECT id, gmail, first_name, last_name FROM users WHERE id = ?";
        try (Connection connection = DriverManager.getConnection(url, username, password);
             PreparedStatement ps = connection.prepareStatement(sql)) {

            ps.setLong(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    Utilizator user = new Utilizator(
                            rs.getString("gmail"),
                            rs.getString("first_name"),
                            rs.getString("last_name")
                    );
                    user.setId(rs.getLong("id"));
                    return Optional.of(user);
                }
            }
            return Optional.empty();
        } catch (SQLException e) {
            throw new RepositoryException("Database error while finding user: " + e.getMessage(), e);
        }
    }

    @Override
    public Iterable<Utilizator> findAll() {
        List<Utilizator> users = new ArrayList<>();
        String sql = "SELECT id, gmail, first_name, last_name FROM users ORDER BY id";
        try (Connection connection = DriverManager.getConnection(url, username, password);
             PreparedStatement ps = connection.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {

            while (rs.next()) {
                Utilizator user = new Utilizator(
                        rs.getString("gmail"),
                        rs.getString("first_name"),
                        rs.getString("last_name")
                );
                user.setId(rs.getLong("id"));
                users.add(user);
            }
            return users;
        } catch (SQLException e) {
            throw new RepositoryException("Database error while retrieving users: " + e.getMessage(), e);
        }
    }

    private int count(Connection connection) throws SQLException {
        String sql = "SELECT COUNT(*) AS total FROM users";
        try (PreparedStatement ps = connection.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            return rs.next() ? rs.getInt("total") : 0;
        }
    }

    private List<Utilizator> findAllOnPage(Connection connection, Pageable pageable) throws SQLException {
        List<Utilizator> usersOnPage = new ArrayList<>();
        String sql = "SELECT id, gmail, first_name, last_name FROM users ORDER BY id LIMIT ? OFFSET ?";
        try (PreparedStatement ps = connection.prepareStatement(sql)) {
            ps.setInt(1, pageable.getPageSize());
            ps.setInt(2, pageable.getPageSize() * pageable.getPageNumber());
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    Utilizator user = new Utilizator(
                            rs.getString("gmail"),
                            rs.getString("first_name"),
                            rs.getString("last_name")
                    );
                    user.setId(rs.getLong("id"));
                    usersOnPage.add(user);
                }
            }
        }
        return usersOnPage;
    }

    /**
     * Retrieves a page of users ordered by ID using SQL {@code LIMIT} and {@code OFFSET}.
     *
     * @param pageable pagination parameters (pageNumber and pageSize)
     * @return a {@link Page} of {@link Utilizator} entities and total user count
     * @throws IllegalArgumentException if pageable is null or has invalid values
     * @throws RepositoryException      if a database access error occurs
     */
    @Override
    public Page<Utilizator> findAllOnPage(Pageable pageable) {
        if (pageable == null || pageable.getPageNumber() < 0 || pageable.getPageSize() <= 0) {
            throw new IllegalArgumentException("Invalid pagination parameters!");
        }
        try (Connection connection = DriverManager.getConnection(url, username, password)) {
            int totalUsers = count(connection);
            List<Utilizator> usersOnPage = totalUsers > 0
                    ? findAllOnPage(connection, pageable)
                    : new ArrayList<>();
            return new Page<>(usersOnPage, totalUsers);
        } catch (SQLException e) {
            throw new RepositoryException("Database error while retrieving paginated users: " + e.getMessage(), e);
        }
    }

    @Override
    public Optional<Utilizator> save(Utilizator entity) {
        if (entity == null) {
            throw new IllegalArgumentException("Entity must not be null!");
        }
        validator.validate(entity);

        String sql = "INSERT INTO users (gmail, first_name, last_name) VALUES (?, ?, ?)";
        try (Connection connection = DriverManager.getConnection(url, username, password);
             PreparedStatement ps = connection.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {

            ps.setString(1, entity.getGmail());
            ps.setString(2, entity.getFirstName());
            ps.setString(3, entity.getLastName());
            ps.executeUpdate();

            try (ResultSet generatedKeys = ps.getGeneratedKeys()) {
                if (generatedKeys.next()) {
                    entity.setId(generatedKeys.getLong(1));
                }
            }
            return Optional.empty();
        } catch (SQLException e) {
            throw new RepositoryException("Database error while saving user: " + e.getMessage(), e);
        }
    }

    @Override
    public Optional<Utilizator> delete(Long id) {
        if (id == null) {
            throw new IllegalArgumentException("ID must not be null!");
        }
        Optional<Utilizator> found = findOne(id);
        if (found.isEmpty()) {
            return Optional.empty();
        }

        String sql = "DELETE FROM users WHERE id = ?";
        try (Connection connection = DriverManager.getConnection(url, username, password);
             PreparedStatement ps = connection.prepareStatement(sql)) {

            ps.setLong(1, id);
            ps.executeUpdate();
            return found;
        } catch (SQLException e) {
            throw new RepositoryException("Database error while deleting user: " + e.getMessage(), e);
        }
    }

    @Override
    public Optional<Utilizator> update(Utilizator entity) {
        if (entity == null) {
            throw new IllegalArgumentException("Utilizatorul nu poate fi null!");
        }
        if (entity.getId() == null) {
            throw new IllegalArgumentException("ID-ul utilizatorului nu poate fi null!");
        }
        validator.validate(entity);
        String sql = "UPDATE users SET gmail = ?, first_name = ?, last_name = ? WHERE id = ?";
        try (Connection connection = DriverManager.getConnection(url, username, password);
             PreparedStatement ps = connection.prepareStatement(sql)) {
            ps.setString(1, entity.getGmail());
            ps.setString(2, entity.getFirstName());
            ps.setString(3, entity.getLastName());
            ps.setLong(4, entity.getId());
            int affected = ps.executeUpdate();
            if (affected == 0) {
                return Optional.of(entity);
            }
            return Optional.empty();
        } catch (SQLException e) {
            if ("23505".equals(e.getSQLState())) {
                throw new RepositoryException("Exista deja un utilizator cu adresa de Gmail: " + entity.getGmail(), e);
            }
            throw new RepositoryException("Eroare la actualizarea utilizatorului: " + e.getMessage(), e);
        }
    }
}