package service;

import domain.Prietenie;
import domain.Tuple;
import domain.Utilizator;
import repository.PrietenieDbRepository;
import repository.Repository;
import util.paging.Page;
import util.paging.Pageable;
import utils.events.ChangeEventType;
import utils.events.EntityChangeEvent;
import utils.observer.Observable;
import utils.observer.Observer;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * Service managing {@link Prietenie} operations, paginated friend queries, and observer notifications.
 */
public class PrietenieService implements Observable<EntityChangeEvent> {
    private final Repository<Tuple<Long, Long>, Prietenie> prietenieRepo;
    private final Repository<Long, Utilizator> utilizatorRepo;
    private final List<Observer<EntityChangeEvent>> observers = new ArrayList<>();

    /**
     * Constructs the friendship service with the required repositories.
     *
     * @param prietenieRepo  repository persisting friendships
     * @param utilizatorRepo repository verifying users
     */
    public PrietenieService(Repository<Tuple<Long, Long>, Prietenie> prietenieRepo,
                            Repository<Long, Utilizator> utilizatorRepo) {
        this.prietenieRepo = prietenieRepo;
        this.utilizatorRepo = utilizatorRepo;
    }

    /**
     * Creates and persists a friendship between two users, then notifies registered observers.
     *
     * @param id1 first user ID
     * @param id2 second user ID
     * @return saved friendship entity
     */
    public Prietenie save(Long id1, Long id2) {
        if (id1 == null || id2 == null) {
            throw new IllegalArgumentException("ID-urile utilizatorilor nu pot fi null!");
        }
        if (id1.equals(id2)) {
            throw new ServiceException("Un utilizator nu poate fi prieten cu sine insusi!");
        }
        utilizatorRepo.findOne(id1)
                .orElseThrow(() -> new ServiceException("Utilizatorul cu ID-ul " + id1 + " nu exista in sistem!"));
        utilizatorRepo.findOne(id2)
                .orElseThrow(() -> new ServiceException("Utilizatorul cu ID-ul " + id2 + " nu exista in sistem!"));

        long min = Math.min(id1, id2);
        long max = Math.max(id1, id2);
        Tuple<Long, Long> friendshipId = new Tuple<>(min, max);

        if (prietenieRepo.findOne(friendshipId).isPresent()) {
            throw new ServiceException("Prietenia dintre utilizatorii " + min + " si " + max + " exista deja!");
        }

        Prietenie prietenie = new Prietenie(min, max);
        prietenie.setId(friendshipId);
        Optional<Prietenie> existing = prietenieRepo.save(prietenie);
        if (existing.isPresent()) {
            throw new ServiceException("Prietenia exista deja in sistem!");
        }
        notifyObservers(new EntityChangeEvent(ChangeEventType.ADD, prietenie));
        return prietenie;
    }

    /**
     * Deletes the friendship between two users and notifies registered observers.
     *
     * @param id1 first user ID
     * @param id2 second user ID
     * @return deleted friendship entity
     */
    public Prietenie delete(Long id1, Long id2) {
        if (id1 == null || id2 == null) {
            throw new IllegalArgumentException("ID-urile utilizatorilor nu pot fi null!");
        }
        long min = Math.min(id1, id2);
        long max = Math.max(id1, id2);
        Tuple<Long, Long> friendshipId = new Tuple<>(min, max);

        Prietenie deleted = prietenieRepo.delete(friendshipId)
                .orElseThrow(() -> new ServiceException(
                        "Prietenia dintre utilizatorii " + min + " si " + max + " nu exista!"));
        notifyObservers(new EntityChangeEvent(ChangeEventType.DELETE, deleted));
        return deleted;
    }

    /**
     * Checks whether two users are already friends.
     *
     * @param id1 first user ID
     * @param id2 second user ID
     * @return {@code true} if the friendship exists
     */
    public boolean areFriends(Long id1, Long id2) {
        if (id1 == null || id2 == null) {
            return false;
        }
        long min = Math.min(id1, id2);
        long max = Math.max(id1, id2);
        return prietenieRepo.findOne(new Tuple<>(min, max)).isPresent();
    }

    /**
     * Returns all friendships in the system.
     *
     * @return iterable collection of friendships
     */
    public Iterable<Prietenie> findAll() {
        return prietenieRepo.findAll();
    }

    /**
     * Retrieves a single page of friends for the specified user from the database repository.
     *
     * @param userId   target user ID
     * @param pageable pagination parameters
     * @return page containing friends on the requested page and total friend count
     */
    public Page<Utilizator> findFriendsOnPage(Long userId, Pageable pageable) {
        if (userId == null) {
            throw new IllegalArgumentException("ID-ul utilizatorului nu poate fi null!");
        }
        if (pageable == null || pageable.getPageNumber() < 0 || pageable.getPageSize() <= 0) {
            throw new IllegalArgumentException("Parametrii de paginare sunt invalizi!");
        }
        utilizatorRepo.findOne(userId)
                .orElseThrow(() -> new ServiceException("Utilizatorul cu ID-ul " + userId + " nu exista in sistem!"));

        if (prietenieRepo instanceof PrietenieDbRepository dbRepo) {
            return dbRepo.findFriendsOnPage(userId, pageable);
        }
        throw new ServiceException("Paginarea prietenilor este suportata doar pentru repository.type=DATABASE!");
    }

    @Override
    public void addObserver(Observer<EntityChangeEvent> observer) {
        observers.add(observer);
    }

    @Override
    public void removeObserver(Observer<EntityChangeEvent> observer) {
        observers.remove(observer);
    }

    @Override
    public void notifyObservers(EntityChangeEvent event) {
        observers.forEach(observer -> observer.update(event));
    }
}