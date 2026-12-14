package service;

import domain.CererePrietenie;
import domain.Prietenie;
import domain.StatusCerere;
import domain.Tuple;
import domain.Utilizator;
import dto.report.FriendSuggestion;
import dto.report.HistoryEntry;
import dto.report.MonthCount;
import dto.report.StatusCount;
import dto.report.UserStat;
import repository.Repository;

import java.time.LocalDate;
import java.time.YearMonth;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.function.Function;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import java.util.stream.StreamSupport;

/**
 * Reports service computed with Java Streams and collectors; all results are records, not maps.
 * Each report reads the current repository state on demand.
 */
public class RaportService {
    private final Repository<Long, Utilizator> utilizatorRepo;
    private final Repository<Tuple<Long, Long>, Prietenie> prietenieRepo;
    private final Repository<Long, CererePrietenie> cerereRepo;

    /**
     * Constructs the report service using the existing application repositories.
     *
     * @param utilizatorRepo repository for users
     * @param prietenieRepo  repository for friendships
     * @param cerereRepo     repository for friend requests
     */
    public RaportService(Repository<Long, Utilizator> utilizatorRepo,
                         Repository<Tuple<Long, Long>, Prietenie> prietenieRepo,
                         Repository<Long, CererePrietenie> cerereRepo) {
        this.utilizatorRepo = utilizatorRepo;
        this.prietenieRepo = prietenieRepo;
        this.cerereRepo = cerereRepo;
    }

    /**
     * R1: friendships created and friend requests sent or received by the user in the inclusive period,
     * sorted chronologically.
     *
     * @param userId target user ID, must not be null
     * @param from   start date (inclusive), must not be null
     * @param to     end date (inclusive), must not be null
     * @return chronological list of {@link HistoryEntry} records
     * @throws IllegalArgumentException if userId/from/to is null or from is after to
     */
    public List<HistoryEntry> historyBetween(Long userId, LocalDate from, LocalDate to) {
        if (userId == null) {
            throw new IllegalArgumentException("Utilizatorul nu poate fi null!");
        }
        if (from == null || to == null || from.isAfter(to)) {
            throw new IllegalArgumentException("Perioada invalida!");
        }

        Map<Long, Utilizator> usersById = loadUsersById();

        Stream<HistoryEntry> friendships = streamOf(prietenieRepo.findAll())
                .filter(p -> userId.equals(p.getId().getLeft()) || userId.equals(p.getId().getRight()))
                .filter(p -> p.getFriendsFrom() != null && inRange(p.getFriendsFrom().toLocalDate(), from, to))
                .map(p -> {
                    Long otherId = userId.equals(p.getId().getLeft()) ? p.getId().getRight() : p.getId().getLeft();
                    return new HistoryEntry(
                            p.getFriendsFrom(),
                            "Prietenie creata",
                            formatUser(usersById, otherId),
                            "Prieteni"
                    );
                });

        Stream<HistoryEntry> requests = streamOf(cerereRepo.findAll())
                .filter(c -> userId.equals(c.getFrom()) || userId.equals(c.getTo()))
                .filter(c -> c.getDate() != null && inRange(c.getDate().toLocalDate(), from, to))
                .map(c -> {
                    boolean sent = userId.equals(c.getFrom());
                    Long otherId = sent ? c.getTo() : c.getFrom();
                    return new HistoryEntry(
                            c.getDate(),
                            sent ? "Cerere trimisa" : "Cerere primita",
                            formatUser(usersById, otherId),
                            c.getStatus().name()
                    );
                });

        return Stream.concat(friendships, requests)
                .sorted(Comparator.comparing(HistoryEntry::date))
                .collect(Collectors.toList());
    }

    /**
     * R2: top {@code n} users ordered descending by friend count; ties are broken by last name and first name.
     *
     * @param n maximum number of users to return, must be positive
     * @return at most {@code n} {@link UserStat} records
     * @throws IllegalArgumentException if {@code n} is not positive
     */
    public List<UserStat> topUsersByFriends(int n) {
        if (n <= 0) {
            throw new IllegalArgumentException("Valoarea N trebuie sa fie pozitiva!");
        }

        Map<Long, Set<Long>> friendsByUser = buildAdjacencyMap();

        return streamOf(utilizatorRepo.findAll())
                .map(u -> new UserStat(u, friendsByUser.getOrDefault(u.getId(), Set.of()).size()))
                .sorted(Comparator.comparingLong(UserStat::nrPrieteni).reversed()
                        .thenComparing(s -> s.user().getLastName(), String.CASE_INSENSITIVE_ORDER)
                        .thenComparing(s -> s.user().getFirstName(), String.CASE_INSENSITIVE_ORDER))
                .limit(n)
                .collect(Collectors.toList());
    }

    /**
     * R3: friend-of-friend suggestions for the given user (excluding self and existing friends),
     * ordered descending by the number of mutual friends.
     *
     * @param userId current user ID, must not be null
     * @return list of {@link FriendSuggestion} records
     * @throws IllegalArgumentException if {@code userId} is null
     */
    public List<FriendSuggestion> friendSuggestions(Long userId) {
        if (userId == null) {
            throw new IllegalArgumentException("Utilizatorul nu poate fi null!");
        }

        Map<Long, Utilizator> usersById = loadUsersById();
        Map<Long, Set<Long>> friendsByUser = buildAdjacencyMap();
        Set<Long> directFriends = friendsByUser.getOrDefault(userId, Set.of());

        return directFriends.stream()
                .flatMap(friendId -> friendsByUser.getOrDefault(friendId, Set.of()).stream())
                .filter(candidateId -> !candidateId.equals(userId) && !directFriends.contains(candidateId))
                .collect(Collectors.groupingBy(Function.identity(), Collectors.counting()))
                .entrySet().stream()
                .filter(e -> usersById.containsKey(e.getKey()))
                .map(e -> new FriendSuggestion(usersById.get(e.getKey()), e.getValue()))
                .sorted(Comparator.comparingLong(FriendSuggestion::prieteniComuni).reversed()
                        .thenComparing(s -> s.user().getLastName(), String.CASE_INSENSITIVE_ORDER)
                        .thenComparing(s -> s.user().getFirstName(), String.CASE_INSENSITIVE_ORDER))
                .collect(Collectors.toList());
    }

    /**
     * R4: number of friend requests grouped by status (for a PieChart), ordered by enum declaration order.
     *
     * @return list of {@link StatusCount} records
     */
    public List<StatusCount> requestsByStatus() {
        return streamOf(cerereRepo.findAll())
                .collect(Collectors.groupingBy(CererePrietenie::getStatus, TreeMap::new, Collectors.counting()))
                .entrySet().stream()
                .map(e -> new StatusCount(e.getKey(), e.getValue()))
                .collect(Collectors.toList());
    }

    /**
     * R4: number of newly created friendships grouped by calendar month (for a BarChart).
     *
     * @return list of {@link MonthCount} records in chronological order
     */
    public List<MonthCount> friendshipsPerMonth() {
        return streamOf(prietenieRepo.findAll())
                .filter(p -> p.getFriendsFrom() != null)
                .collect(Collectors.groupingBy(p -> YearMonth.from(p.getFriendsFrom()),
                        TreeMap::new, Collectors.counting()))
                .entrySet().stream()
                .map(e -> new MonthCount(e.getKey(), e.getValue()))
                .collect(Collectors.toList());
    }

    private Map<Long, Utilizator> loadUsersById() {
        return streamOf(utilizatorRepo.findAll())
                .collect(Collectors.toMap(Utilizator::getId, Function.identity()));
    }

    private Map<Long, Set<Long>> buildAdjacencyMap() {
        return streamOf(prietenieRepo.findAll())
                .flatMap(p -> Stream.of(
                        Map.entry(p.getId().getLeft(), p.getId().getRight()),
                        Map.entry(p.getId().getRight(), p.getId().getLeft())
                ))
                .collect(Collectors.groupingBy(
                        Map.Entry::getKey,
                        Collectors.mapping(Map.Entry::getValue, Collectors.toSet())
                ));
    }

    private boolean inRange(LocalDate date, LocalDate from, LocalDate to) {
        return !date.isBefore(from) && !date.isAfter(to);
    }

    private String formatUser(Map<Long, Utilizator> usersById, Long id) {
        Utilizator u = usersById.get(id);
        return u == null ? "ID " + id : u.getId() + " - " + u.getFirstName() + " " + u.getLastName();
    }

    private <T> Stream<T> streamOf(Iterable<T> iterable) {
        return StreamSupport.stream(iterable.spliterator(), false);
    }
}