package service;

import domain.Prietenie;
import domain.Tuple;
import domain.Utilizator;
import repository.PrietenieDbRepository;
import repository.Repository;
import util.paging.Page;
import util.paging.Pageable;

public class PrietenieService implements Service<Tuple<Long, Long>, Prietenie> {
    private final Repository<Tuple<Long, Long>, Prietenie> prietenieRepo;
    private final Repository<Long, Utilizator> utilizatorRepo;

    public PrietenieService(Repository<Tuple<Long, Long>, Prietenie> prietenieRepo,
                            Repository<Long, Utilizator> utilizatorRepo) {
        this.prietenieRepo = prietenieRepo;
        this.utilizatorRepo = utilizatorRepo;
    }

    public Prietenie save(Long id1, Long id2) {
        utilizatorRepo.findOne(id1)
                .orElseThrow(() -> new ServiceException("Utilizatorul cu ID-ul " + id1 + " nu exista in sistem!"));
        utilizatorRepo.findOne(id2)
                .orElseThrow(() -> new ServiceException("Utilizatorul cu ID-ul " + id2 + " nu exista in sistem!"));

        Prietenie friendship = new Prietenie(id1, id2);
        if (prietenieRepo.save(friendship).isPresent()) {
            throw new ServiceException("Relatia de prietenie exista deja!");
        }
        return friendship;
    }

    @Override
    public Prietenie delete(Tuple<Long, Long> id) {
        return prietenieRepo.delete(id)
                .orElseThrow(() -> new ServiceException("Relatia de prietenie nu exista!"));
    }

    public Prietenie delete(Long id1, Long id2) {
        Long first = Math.min(id1, id2);
        Long second = Math.max(id1, id2);
        return delete(new Tuple<>(first, second));
    }

    @Override
    public Iterable<Prietenie> findAll() {
        return prietenieRepo.findAll();
    }

    /**
     * Retrieves a single page of friends for the specified user.
     *
     * @param userId   the ID of the user whose friends are retrieved
     * @param pageable pagination parameters (pageNumber and pageSize)
     * @return a {@link Page} of {@link Utilizator} friends
     * @throws IllegalArgumentException if userId is null or pageable bounds are invalid
     * @throws ServiceException         if the user does not exist or pagination is unsupported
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
}