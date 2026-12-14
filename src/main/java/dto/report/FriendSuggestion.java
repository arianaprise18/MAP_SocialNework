package dto.report;

import domain.Utilizator;

/**
 * R3: a suggested user paired with the number of mutual friends with the current user.
 *
 * @param user           suggested user entity
 * @param prieteniComuni count of mutual friends
 */
public record FriendSuggestion(Utilizator user, long prieteniComuni) {
}