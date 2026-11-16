package service;

import domain.Prietenie;
import domain.Tuple;
import domain.Utilizator;
import repository.Repository;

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
}