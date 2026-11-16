package domain;

import java.time.LocalDateTime;

/**
 * Represents a bidirectional friendship between two users with ordered IDs (id1 < id2).
 */
public class Prietenie extends Entity<Tuple<Long, Long>> {
    private final LocalDateTime friendsFrom;

    public Prietenie(Long id1, Long id2) {
        this(id1, id2, LocalDateTime.now());
    }

    public Prietenie(Long id1, Long id2, LocalDateTime friendsFrom) {
        if (id1 < id2) {
            setId(new Tuple<>(id1, id2));
        } else {
            setId(new Tuple<>(id2, id1));
        }
        this.friendsFrom = friendsFrom;
    }

    public Long getIdUser1() {
        return getId().getLeft();
    }

    public Long getIdUser2() {
        return getId().getRight();
    }

    public LocalDateTime getFriendsFrom() {
        return friendsFrom;
    }

    @Override
    public String toString() {
        return "Prietenie{id1=" + getIdUser1() + ", id2=" + getIdUser2() + ", friendsFrom=" + friendsFrom + "}";
    }
}