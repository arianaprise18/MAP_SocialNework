package repository;

import domain.Prietenie;
import domain.Tuple;
import domain.Utilizator;
import domain.validation.Validator;
import util.paging.Page;
import util.paging.Pageable;

import java.sql.*;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * JDBC Repository implementation for {@link Prietenie} entities backed by PostgreSQL,
 * supporting paginated retrieval of a user's friends.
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

    private int countFriends(Connection connection, Long userId) throws SQLException {
        String sql = "SELECT COUNT(*) AS total FROM friendships WHERE id1 = ? OR id2 = ?";
        try (PreparedStatement ps = connection.prepareStatement(sql)) {
            ps.setLong(1, userId);
            ps.setLong(2, userId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? rs.getInt("total") : 0;
            }
        }
    }

    /**
     * Retrieves a single page of friends for a given user using a single SQL {@code JOIN} query
     * with {@code LIMIT} and {@code OFFSET}.
     *
     * @param userId   the ID of the user whose friends are queried
     * @param pageable pagination parameters (pageNumber and pageSize)
     * @return a {@link Page} of {@link Utilizator} friends and total friend count
     * @throws IllegalArgumentException if userId is null or pageable parameters are invalid
     * @throws RepositoryException      if a database access error occurs
     */
    public Page<Utilizator> findFriendsOnPage(Long userId, Pageable pageable) {
        if (userId == null) {
            throw new IllegalArgumentException("User ID must not be null!");
        }
        if (pageable == null || pageable.getPageNumber() < 0 || pageable.getPageSize() <= 0) {
            throw new IllegalArgumentException("Invalid pagination parameters!");
        }

        String sql = """
                SELECT u.id, u.gmail, u.first_name, u.last_name
                FROM friendships f
                JOIN users u ON u.id = CASE WHEN f.id1 = ? THEN f.id2 ELSE f.id1 END
                WHERE f.id1 = ? OR f.id2 = ?
                ORDER BY u.id
                LIMIT ? OFFSET ?
                """;

        try (Connection connection = DriverManager.getConnection(url, username, password)) {
            int totalFriends = countFriends(connection, userId);
            List<Utilizator> friendsOnPage = new ArrayList<>();

            if (totalFriends > 0) {
                try (PreparedStatement ps = connection.prepareStatement(sql)) {
                    ps.setLong(1, userId);
                    ps.setLong(2, userId);
                    ps.setLong(3, userId);
                    ps.setInt(4, pageable.getPageSize());
                    ps.setInt(5, pageable.getPageSize() * pageable.getPageNumber());

                    try (ResultSet rs = ps.executeQuery()) {
                        while (rs.next()) {
                            Utilizator friend = new Utilizator(
                                    rs.getString("gmail"),
                                    rs.getString("first_name"),
                                    rs.getString("last_name")
                            );
                            friend.setId(rs.getLong("id"));
                            friendsOnPage.add(friend);
                        }
                    }
                }
            }
            return new Page<>(friendsOnPage, totalFriends);
        } catch (SQLException e) {
            throw new RepositoryException("Database error while retrieving paginated friends: " + e.getMessage(), e);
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