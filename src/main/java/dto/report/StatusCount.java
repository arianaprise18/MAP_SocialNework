package dto.report;

import domain.StatusCerere;

/**
 * R4: a friend request status and the number of requests with that status (for PieChart).
 *
 * @param status request status
 * @param count  number of requests
 */
public record StatusCount(StatusCerere status, long count) {
}