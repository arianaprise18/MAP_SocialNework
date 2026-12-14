package dto.report;

import java.time.YearMonth;

/**
 * R4: a calendar month and the number of newly created friendships in that month (for BarChart).
 *
 * @param month       year and month
 * @param friendships number of friendships created in that month
 */
public record MonthCount(YearMonth month, long friendships) {
}