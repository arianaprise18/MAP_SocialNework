package domain;

import java.time.LocalDateTime;
import java.util.Objects;

/**
 * Domain entity representing a friend request between two users.
 */
public class CererePrietenie extends Entity<Long> {
    private final Long from;
    private final Long to;
    private StatusCerere status;
    private final LocalDateTime date;

    /**
     * Creates a friend request with explicit status and timestamp.
     *
     * @param from   ID of the sender user
     * @param to     ID of the recipient user
     * @param status current request status
     * @param date   creation date and time
     */
    public CererePrietenie(Long from, Long to, StatusCerere status, LocalDateTime date) {
        this.from = from;
        this.to = to;
        this.status = status;
        this.date = date;
    }

    /**
     * Creates a new pending friend request with the current timestamp.
     *
     * @param from ID of the sender user
     * @param to   ID of the recipient user
     */
    public CererePrietenie(Long from, Long to) {
        this(from, to, StatusCerere.PENDING, LocalDateTime.now());
    }

    /**
     * Returns the sender user ID.
     *
     * @return sender ID
     */
    public Long getFrom() {
        return from;
    }

    /**
     * Returns the recipient user ID.
     *
     * @return recipient ID
     */
    public Long getTo() {
        return to;
    }

    /**
     * Returns the current status of the friend request.
     *
     * @return request status
     */
    public StatusCerere getStatus() {
        return status;
    }

    /**
     * Updates the status of the friend request.
     *
     * @param status new request status
     */
    public void setStatus(StatusCerere status) {
        this.status = status;
    }

    /**
     * Returns the date and time when the request was created.
     *
     * @return creation timestamp
     */
    public LocalDateTime getDate() {
        return date;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof CererePrietenie that)) return false;
        return Objects.equals(getId(), that.getId());
    }

    @Override
    public int hashCode() {
        return Objects.hash(getId());
    }

    @Override
    public String toString() {
        return "CererePrietenie{id=" + getId()
                + ", from=" + from
                + ", to=" + to
                + ", status=" + status
                + ", date=" + date + '}';
    }
}