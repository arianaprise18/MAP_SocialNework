package service;

import domain.Prietenie;
import domain.Tuple;
import domain.Utilizator;
import repository.PagingRepository;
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
 * Service managing {@link Utilizator} CRUD operations, pagination, and observer notifications.
 */
public class UtilizatorService implements Observable<EntityChangeEvent> {
    private final Repository<Long, Utilizator> utilizatorRepo;
    private final Repository<Tuple<Long, Long>, Prietenie> prietenieRepo;
    private final List<Observer<EntityChangeEvent>> observers = new ArrayList<>();

    /**
     * Constructs the user service with the required repositories.
     *
     * @param utilizatorRepo repository persisting users
     * @param prietenieRepo  repository persisting friendships
     */
    public UtilizatorService(Repository<Long, Utilizator> utilizatorRepo,
                             Repository<Tuple<Long, Long>, Prietenie> prietenieRepo) {
        this.utilizatorRepo = utilizatorRepo;
        this.prietenieRepo = prietenieRepo;
    }

    /**
     * Creates and persists a new user, then notifies registered observers.
     *
     * @param gmail     user's Gmail address
     * @param firstName user's first name
     * @param lastName  user's last name
     * @return saved user with assigned ID
     */
    public Utilizator save(String gmail, String firstName, String lastName) {
        Utilizator user = new Utilizator(gmail, firstName, lastName);
        Optional<Utilizator> existing = utilizatorRepo.save(user);
        if (existing.isPresent()) {
            throw new ServiceException("Utilizatorul exista deja in sistem!");
        }
        notifyObservers(new EntityChangeEvent(ChangeEventType.ADD, user));
        return user;
    }

    /**
     * Updates an existing user's details and notifies registered observers.
     *
     * @param id        existing user ID
     * @param gmail     updated Gmail address
     * @param firstName updated first name
     * @param lastName  updated last name
     * @return updated user entity
     */
    public Utilizator update(Long id, String gmail, String firstName, String lastName) {
        if (id == null) {
            throw new IllegalArgumentException("ID-ul utilizatorului nu poate fi null!");
        }
        Utilizator existing = utilizatorRepo.findOne(id)
                .orElseThrow(() -> new ServiceException("Utilizatorul cu ID-ul " + id + " nu exista!"));

        Utilizator updated = new Utilizator(gmail, firstName, lastName);
        updated.setId(id);
        Optional<Utilizator> result = utilizatorRepo.update(updated);
        if (result.isPresent()) {
            throw new ServiceException("Utilizatorul cu ID-ul " + id + " nu a putut fi actualizat!");
        }
        notifyObservers(new EntityChangeEvent(ChangeEventType.UPDATE, updated, existing));
        return updated;
    }

    /**
     * Deletes a user along with their friendships and notifies registered observers.
     *
     * @param id ID of the user to delete
     * @return deleted user entity
     */
    public Utilizator delete(Long id) {
        if (id == null) {
            throw new IllegalArgumentException("ID-ul utilizatorului nu poate fi null!");
        }
        utilizatorRepo.findOne(id)
                .orElseThrow(() -> new ServiceException("Utilizatorul cu ID-ul " + id + " nu exista!"));

        List<Tuple<Long, Long>> friendshipsToRemove = new ArrayList<>();
        for (Prietenie p : prietenieRepo.findAll()) {
            if (id.equals(p.getId().getLeft()) || id.equals(p.getId().getRight())) {
                friendshipsToRemove.add(p.getId());
            }
        }
        for (Tuple<Long, Long> friendshipId : friendshipsToRemove) {
            prietenieRepo.delete(friendshipId);
        }

        Utilizator deleted = utilizatorRepo.delete(id)
                .orElseThrow(() -> new ServiceException("Utilizatorul cu ID-ul " + id + " nu exista!"));
        notifyObservers(new EntityChangeEvent(ChangeEventType.DELETE, deleted));
        return deleted;
    }

    /**
     * Finds a user by ID.
     *
     * @param id user ID
     * @return optional containing the user if found
     */
    public Optional<Utilizator> findOne(Long id) {
        if (id == null) {
            throw new IllegalArgumentException("ID-ul utilizatorului nu poate fi null!");
        }
        return utilizatorRepo.findOne(id);
    }

    /**
     * Returns all users in the system.
     *
     * @return iterable collection of users
     */
    public Iterable<Utilizator> findAll() {
        return utilizatorRepo.findAll();
    }

    /**
     * Retrieves a single page of users from the database repository.
     *
     * @param pageable pagination parameters
     * @return page containing users on the requested page and total count
     */
    public Page<Utilizator> findAllOnPage(Pageable pageable) {
        if (pageable == null || pageable.getPageNumber() < 0 || pageable.getPageSize() <= 0) {
            throw new IllegalArgumentException("Parametrii de paginare sunt invalizi!");
        }
        if (utilizatorRepo instanceof PagingRepository<Long, Utilizator> pagingRepo) {
            return pagingRepo.findAllOnPage(pageable);
        }
        throw new ServiceException("Paginarea este suportata doar pentru repository.type=DATABASE!");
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