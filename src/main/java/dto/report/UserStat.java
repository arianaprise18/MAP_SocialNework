package dto.report;

import domain.Utilizator;

/**
 * R2: a user paired with their total number of friends.
 *
 * @param user       the user entity
 * @param nrPrieteni total number of friends
 */
public record UserStat(Utilizator user, long nrPrieteni) {
}