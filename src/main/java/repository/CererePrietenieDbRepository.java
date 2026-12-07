package repository;

import domain.CererePrietenie;
import domain.StatusCerere;
import domain.validation.Validator;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Timestamp;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * JDBC repository storing {@link CererePrietenie} entities in the {@code friend_requests} table.
 */
public class CererePrietenieDbRepository implements Repository<Long, CererePrietenie> {
    private final String url;
    private final String username;
    private final String password;
    private final Validator<CererePrietenie> validator;

    /**
     * Constructs the JDBC friend request repository.
     *
     * @param url       PostgreSQL JDBC URL
     * @param username  database user
     * @param password  database password
     * @param validator validator for friend requests
     */
    public CererePrietenieDbRepository(String url, String username, String password,
                                       Validator<CererePrietenie> validator) {
        this.url = url;
        this.username = username;
        this.password = password;
        this.validator = validator;
    }

    private CererePrietenie extractEntity(ResultSet rs) throws SQLException {
        CererePrietenie cerere = new CererePrietenie(
                rs.getLong("from_id"),
                rs.getLong("to_id"),
                StatusCerere.valueOf(rs.getString("status")),
                rs.getTimestamp("date").toLocalDateTime()
        );
        cerere.setId(rs.getLong("id"));
        return cerere;
    }

    @Override
    public Optional<CererePrietenie> findOne(Long id) {
        if (id == null) {
            throw new IllegalArgumentException("ID-ul cererii nu poate fi null!");
        }
        String sql = "SELECT id, from_id, to_id, status, date FROM friend_requests WHERE id = ?";
        try (Connection connection = DriverManager.getConnection(url, username, password);
             PreparedStatement ps = connection.prepareStatement(sql)) {
            ps.setLong(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return Optional.of(extractEntity(rs));
                }
                return Optional.empty();
            }
        } catch (SQLException e) {
            throw new RepositoryException("Eroare la cautarea cererii de prietenie: " + e.getMessage(), e);
        }
    }

    @Override
    public Iterable<CererePrietenie> findAll() {
        List<CererePrietenie> requests = new ArrayList<>();
        String sql = "SELECT id, from_id, to_id, status, date FROM friend_requests ORDER BY date DESC, id DESC";
        try (Connection connection = DriverManager.getConnection(url, username, password);
             PreparedStatement ps = connection.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                requests.add(extractEntity(rs));
            }
            return requests;
        } catch (SQLException e) {
            throw new RepositoryException("Eroare la incarcarea cererilor de prietenie: " + e.getMessage(), e);
        }
    }

    /**
     * Returns all friend requests received by the given user, ordered newest first.
     *
     * @param toUserId recipient user ID
     * @return list of received friend requests
     */
    public List<CererePrietenie> findReceivedByUser(Long toUserId) {
        if (toUserId == null) {
            throw new IllegalArgumentException("ID-ul utilizatorului nu poate fi null!");
        }
        List<CererePrietenie> requests = new ArrayList<>();
        String sql = "SELECT id, from_id, to_id, status, date FROM friend_requests WHERE to_id = ? ORDER BY date DESC, id DESC";
        try (Connection connection = DriverManager.getConnection(url, username, password);
             PreparedStatement ps = connection.prepareStatement(sql)) {
            ps.setLong(1, toUserId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    requests.add(extractEntity(rs));
                }
            }
            return requests;
        } catch (SQLException e) {
            throw new RepositoryException("Eroare la incarcarea cererilor primite: " + e.getMessage(), e);
        }
    }

    /**
     * Checks whether a {@code PENDING} friend request already exists between two users in either direction.
     *
     * @param userId1 first user ID
     * @param userId2 second user ID
     * @return {@code true} if a pending request exists in either direction
     */
    public boolean existsPendingBetween(Long userId1, Long userId2) {
        String sql = """
                SELECT 1 FROM friend_requests
                WHERE status = 'PENDING'
                  AND ((from_id = ? AND to_id = ?) OR (from_id = ? AND to_id = ?))
                LIMIT 1
                """;
        try (Connection connection = DriverManager.getConnection(url, username, password);
             PreparedStatement ps = connection.prepareStatement(sql)) {
            ps.setLong(1, userId1);
            ps.setLong(2, userId2);
            ps.setLong(3, userId2);
            ps.setLong(4, userId1);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next();
            }
        } catch (SQLException e) {
            throw new RepositoryException("Eroare la verificarea cererii in asteptare: " + e.getMessage(), e);
        }
    }

    @Override
    public Optional<CererePrietenie> save(CererePrietenie entity) {
        if (entity == null) {
            throw new IllegalArgumentException("Cererea de prietenie nu poate fi null!");
        }
        validator.validate(entity);
        String sql = "INSERT INTO friend_requests (from_id, to_id, status, date) VALUES (?, ?, ?, ?)";
        try (Connection connection = DriverManager.getConnection(url, username, password);
             PreparedStatement ps = connection.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setLong(1, entity.getFrom());
            ps.setLong(2, entity.getTo());
            ps.setString(3, entity.getStatus().name());
            ps.setTimestamp(4, Timestamp.valueOf(entity.getDate()));
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (keys.next()) {
                    entity.setId(keys.getLong(1));
                }
            }
            return Optional.empty();
        } catch (SQLException e) {
            throw new RepositoryException("Eroare la salvarea cererii de prietenie: " + e.getMessage(), e);
        }
    }

    @Override
    public Optional<CererePrietenie> delete(Long id) {
        if (id == null) {
            throw new IllegalArgumentException("ID-ul cererii nu poate fi null!");
        }
        Optional<CererePrietenie> existing = findOne(id);
        if (existing.isEmpty()) {
            return Optional.empty();
        }
        String sql = "DELETE FROM friend_requests WHERE id = ?";
        try (Connection connection = DriverManager.getConnection(url, username, password);
             PreparedStatement ps = connection.prepareStatement(sql)) {
            ps.setLong(1, id);
            ps.executeUpdate();
            return existing;
        } catch (SQLException e) {
            throw new RepositoryException("Eroare la stergerea cererii de prietenie: " + e.getMessage(), e);
        }
    }

    @Override
    public Optional<CererePrietenie> update(CererePrietenie entity) {
        if (entity == null) {
            throw new IllegalArgumentException("Cererea de prietenie nu poate fi null!");
        }
        if (entity.getId() == null) {
            throw new IllegalArgumentException("ID-ul cererii nu poate fi null la actualizare!");
        }
        validator.validate(entity);
        String sql = "UPDATE friend_requests SET status = ? WHERE id = ?";
        try (Connection connection = DriverManager.getConnection(url, username, password);
             PreparedStatement ps = connection.prepareStatement(sql)) {
            ps.setString(1, entity.getStatus().name());
            ps.setLong(2, entity.getId());
            int affected = ps.executeUpdate();
            if (affected == 0) {
                return Optional.of(entity);
            }
            return Optional.empty();
        } catch (SQLException e) {
            throw new RepositoryException("Eroare la actualizarea cererii de prietenie: " + e.getMessage(), e);
        }
    }
}