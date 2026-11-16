package repository;

import domain.Prietenie;
import domain.Tuple;
import domain.validation.Validator;

import java.sql.*;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * JDBC Repository implementation for {@link Prietenie} entities backed by PostgreSQL.
 */
public class PrietenieDbRepository implements Repository<Tuple<Long, Long>, Prietenie> {
    private final String url;
    private final String username;
    private final String password;
    private final Validator<Prietenie> validator;

    public PrietenieDbRepository(Validator<Prietenie> validator, String url, String username, String password) {
        this.validator = validator;
        this.url = url;
        this.username = username;
        this.password = password;
    }

    @Override
    public Optional<Prietenie> findOne(Tuple<Long, Long> id) {
        if (id == null || id.getLeft() == null || id.getRight() == null) {
            throw new IllegalArgumentException("Friendship ID tuple must not be null!");
        }
        Long id1 = Math.min(id.getLeft(), id.getRight());
        Long id2 = Math.max(id.getLeft(), id.getRight());

        String sql = "SELECT id1, id2, friends_from FROM friendships WHERE id1 = ? AND id2 = ?";
        try (Connection connection = DriverManager.getConnection(url, username, password);
             PreparedStatement ps = connection.prepareStatement(sql)) {

            ps.setLong(1, id1);
            ps.setLong(2, id2);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    LocalDateTime friendsFrom = rs.getTimestamp("friends_from").toLocalDateTime();
                    return Optional.of(new Prietenie(rs.getLong("id1"), rs.getLong("id2"), friendsFrom));
                }
            }
            return Optional.empty();
        } catch (SQLException e) {
            throw new RepositoryException("Database error while finding friendship: " + e.getMessage(), e);
        }
    }

    @Override
    public Iterable<Prietenie> findAll() {
        List<Prietenie> friendships = new ArrayList<>();
        String sql = "SELECT id1, id2, friends_from FROM friendships ORDER BY id1, id2";
        try (Connection connection = DriverManager.getConnection(url, username, password);
             PreparedStatement ps = connection.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {

            while (rs.next()) {
                LocalDateTime friendsFrom = rs.getTimestamp("friends_from").toLocalDateTime();
                friendships.add(new Prietenie(rs.getLong("id1"), rs.getLong("id2"), friendsFrom));
            }
            return friendships;
        } catch (SQLException e) {
            throw new RepositoryException("Database error while retrieving friendships: " + e.getMessage(), e);
        }
    }

    @Override
    public Optional<Prietenie> save(Prietenie entity) {
        if (entity == null) {
            throw new IllegalArgumentException("Entity must not be null!");
        }
        validator.validate(entity);

        if (findOne(entity.getId()).isPresent()) {
            return Optional.of(entity);
        }

        String sql = "INSERT INTO friendships (id1, id2, friends_from) VALUES (?, ?, ?)";
        try (Connection connection = DriverManager.getConnection(url, username, password);
             PreparedStatement ps = connection.prepareStatement(sql)) {

            ps.setLong(1, entity.getIdUser1());
            ps.setLong(2, entity.getIdUser2());
            ps.setTimestamp(3, Timestamp.valueOf(entity.getFriendsFrom()));
            ps.executeUpdate();
            return Optional.empty();
        } catch (SQLException e) {
            throw new RepositoryException("Database error while saving friendship: " + e.getMessage(), e);
        }
    }

    @Override
    public Optional<Prietenie> delete(Tuple<Long, Long> id) {
        if (id == null || id.getLeft() == null || id.getRight() == null) {
            throw new IllegalArgumentException("Friendship ID tuple must not be null!");
        }
        Optional<Prietenie> found = findOne(id);
        if (found.isEmpty()) {
            return Optional.empty();
        }

        Long id1 = Math.min(id.getLeft(), id.getRight());
        Long id2 = Math.max(id.getLeft(), id.getRight());

        String sql = "DELETE FROM friendships WHERE id1 = ? AND id2 = ?";
        try (Connection connection = DriverManager.getConnection(url, username, password);
             PreparedStatement ps = connection.prepareStatement(sql)) {

            ps.setLong(1, id1);
            ps.setLong(2, id2);
            ps.executeUpdate();
            return found;
        } catch (SQLException e) {
            throw new RepositoryException("Database error while deleting friendship: " + e.getMessage(), e);
        }
    }

    @Override
    public Optional<Prietenie> update(Prietenie entity) {
        if (entity == null || entity.getId() == null) {
            throw new IllegalArgumentException("Entity and ID must not be null!");
        }
        validator.validate(entity);

        String sql = "UPDATE friendships SET friends_from = ? WHERE id1 = ? AND id2 = ?";
        try (Connection connection = DriverManager.getConnection(url, username, password);
             PreparedStatement ps = connection.prepareStatement(sql)) {

            ps.setTimestamp(1, Timestamp.valueOf(entity.getFriendsFrom()));
            ps.setLong(2, entity.getIdUser1());
            ps.setLong(3, entity.getIdUser2());

            int affectedRows = ps.executeUpdate();
            return affectedRows == 0 ? Optional.of(entity) : Optional.empty();
        } catch (SQLException e) {
            throw new RepositoryException("Database error while updating friendship: " + e.getMessage(), e);
        }
    }
}