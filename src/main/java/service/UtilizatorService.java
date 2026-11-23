package service;

import domain.Prietenie;
import domain.Tuple;
import domain.Utilizator;
import repository.PagingRepository;
import repository.Repository;
import util.paging.Page;
import util.paging.Pageable;

import java.util.List;
import java.util.function.Predicate;
import java.util.stream.Collectors;
import java.util.stream.StreamSupport;

public class UtilizatorService implements Service<Long, Utilizator> {
    private final Repository<Long, Utilizator> utilizatorRepo;
    private final Repository<Tuple<Long, Long>, Prietenie> prietenieRepo;

    public UtilizatorService(Repository<Long, Utilizator> utilizatorRepo,
                             Repository<Tuple<Long, Long>, Prietenie> prietenieRepo) {
        this.utilizatorRepo = utilizatorRepo;
        this.prietenieRepo = prietenieRepo;
    }

    public Utilizator save(String gmail, String firstName, String lastName) {
        Utilizator user = new Utilizator(gmail, firstName, lastName);
        if (utilizatorRepo.save(user).isPresent()) {
            throw new ServiceException("Utilizatorul nu a putut fi salvat!");
        }
        return user;
    }

    @Override
    public Utilizator delete(Long id) {
        Utilizator user = utilizatorRepo.findOne(id)
                .orElseThrow(() -> new ServiceException("Utilizatorul cu ID-ul specificat nu exista!"));

        List<Tuple<Long, Long>> friendTuples = StreamSupport.stream(prietenieRepo.findAll().spliterator(), false)
                .filter(p -> p.getIdUser1().equals(id) || p.getIdUser2().equals(id))
                .map(Prietenie::getId)
                .collect(Collectors.toList());

        friendTuples.forEach(prietenieRepo::delete);

        return utilizatorRepo.delete(id).orElse(user);
    }

    @Override
    public Iterable<Utilizator> findAll() {
        return utilizatorRepo.findAll();
    }

    public List<Utilizator> filterUsers(Predicate<Utilizator> predicate) {
        return utilizatorRepo.findAll(predicate);
    }

    /**
     * Retrieves a single page of users.
     *
     * @param pageable pagination parameters (pageNumber and pageSize)
     * @return a {@link Page} of {@link Utilizator} entities
     * @throws IllegalArgumentException if pageable has invalid bounds
     * @throws ServiceException         if the active repository does not support pagination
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
}