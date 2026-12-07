package service;

import domain.CererePrietenie;
import domain.StatusCerere;
import domain.Utilizator;
import repository.CererePrietenieDbRepository;
import repository.Repository;
import utils.events.ChangeEventType;
import utils.events.EntityChangeEvent;
import utils.observer.Observable;
import utils.observer.Observer;

import java.util.ArrayList;
import java.util.List;

/**
 * Business service managing friend request workflows and notifying GUI observers.
 */
public class CererePrietenieService implements Observable<EntityChangeEvent> {
    private final Repository<Long, CererePrietenie> cerereRepo;
    private final Repository<Long, Utilizator> utilizatorRepo;
    private final PrietenieService prietenieService;
    private final List<Observer<EntityChangeEvent>> observers = new ArrayList<>();

    /**
     * Constructs the friend request service.
     *
     * @param cerereRepo       repository persisting friend requests
     * @param utilizatorRepo   repository verifying users
     * @param prietenieService service creating friendships on approval
     */
    public CererePrietenieService(Repository<Long, CererePrietenie> cerereRepo,
                                  Repository<Long, Utilizator> utilizatorRepo,
                                  PrietenieService prietenieService) {
        this.cerereRepo = cerereRepo;
        this.utilizatorRepo = utilizatorRepo;
        this.prietenieService = prietenieService;
    }

    /**
     * Sends a new {@code PENDING} friend request after validating all business rules.
     *
     * @param fromId sender user ID
     * @param toId   recipient user ID
     * @return saved friend request
     */
    public CererePrietenie sendRequest(Long fromId, Long toId) {
        if (fromId == null || toId == null) {
            throw new IllegalArgumentException("ID-urile utilizatorilor nu pot fi null!");
        }
        if (fromId.equals(toId)) {
            throw new ServiceException("Nu puteti trimite o cerere de prietenie catre dumneavoastra!");
        }
        utilizatorRepo.findOne(fromId)
                .orElseThrow(() -> new ServiceException("Expeditorul cu ID-ul " + fromId + " nu exista!"));
        utilizatorRepo.findOne(toId)
                .orElseThrow(() -> new ServiceException("Destinatarul cu ID-ul " + toId + " nu exista!"));

        if (prietenieService.areFriends(fromId, toId)) {
            throw new ServiceException("Utilizatorii sunt deja prieteni!");
        }
        if (existsPendingBetween(fromId, toId)) {
            throw new ServiceException("Exista deja o cerere PENDING intre acesti utilizatori!");
        }

        CererePrietenie cerere = new CererePrietenie(fromId, toId);
        cerereRepo.save(cerere);
        notifyObservers(new EntityChangeEvent(ChangeEventType.ADD, cerere));
        return cerere;
    }

    /**
     * Approves or rejects a pending friend request as its recipient.
     * When approved, also creates the corresponding friendship.
     *
     * @param requestId   ID of the friend request
     * @param responderId ID of the user responding to the request
     * @param newStatus   {@code APPROVED} or {@code REJECTED}
     * @return updated friend request
     */
    public CererePrietenie respondToRequest(Long requestId, Long responderId, StatusCerere newStatus) {
        if (requestId == null || responderId == null || newStatus == null) {
            throw new IllegalArgumentException("Parametrii raspunsului nu pot fi null!");
        }
        if (newStatus != StatusCerere.APPROVED && newStatus != StatusCerere.REJECTED) {
            throw new IllegalArgumentException("Statusul raspunsului trebuie sa fie APPROVED sau REJECTED!");
        }

        CererePrietenie cerere = cerereRepo.findOne(requestId)
                .orElseThrow(() -> new ServiceException("Cererea de prietenie cu ID-ul " + requestId + " nu exista!"));

        if (!cerere.getTo().equals(responderId)) {
            throw new ServiceException("Doar destinatarul cererii poate raspunde!");
        }
        if (cerere.getStatus() != StatusCerere.PENDING) {
            throw new ServiceException("Cererea a primit deja un raspuns (" + cerere.getStatus() + ")!");
        }

        StatusCerere oldStatus = cerere.getStatus();
        cerere.setStatus(newStatus);
        if (newStatus == StatusCerere.APPROVED) {
            prietenieService.save(cerere.getFrom(), cerere.getTo());
        }
        cerereRepo.update(cerere);
        notifyObservers(new EntityChangeEvent(ChangeEventType.UPDATE, cerere, oldStatus));
        return cerere;
    }

    /**
     * Returns all friend requests received by a given user.
     *
     * @param userId recipient user ID
     * @return list of received friend requests
     */
    public List<CererePrietenie> findReceivedRequests(Long userId) {
        if (userId == null) {
            throw new IllegalArgumentException("ID-ul utilizatorului nu poate fi null!");
        }
        if (cerereRepo instanceof CererePrietenieDbRepository dbRepo) {
            return dbRepo.findReceivedByUser(userId);
        }
        List<CererePrietenie> received = new ArrayList<>();
        for (CererePrietenie c : cerereRepo.findAll()) {
            if (userId.equals(c.getTo())) {
                received.add(c);
            }
        }
        return received;
    }

    private boolean existsPendingBetween(Long id1, Long id2) {
        if (cerereRepo instanceof CererePrietenieDbRepository dbRepo) {
            return dbRepo.existsPendingBetween(id1, id2);
        }
        for (CererePrietenie c : cerereRepo.findAll()) {
            if (c.getStatus() == StatusCerere.PENDING) {
                boolean direct = id1.equals(c.getFrom()) && id2.equals(c.getTo());
                boolean reverse = id2.equals(c.getFrom()) && id1.equals(c.getTo());
                if (direct || reverse) {
                    return true;
                }
            }
        }
        return false;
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