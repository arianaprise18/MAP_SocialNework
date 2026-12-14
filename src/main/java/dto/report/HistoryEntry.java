package dto.report;

import java.time.LocalDateTime;

/**
 * R1: a single chronological activity item (created friendship or sent/received friend request).
 *
 * @param date    event timestamp
 * @param type    activity type (created friendship, sent request, or received request)
 * @param partner formatted ID and name of the other user
 * @param details status or short description
 */
public record HistoryEntry(LocalDateTime date, String type, String partner, String details) {
}