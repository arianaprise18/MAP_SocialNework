package service;

import domain.Prietenie;
import domain.Tuple;
import domain.Utilizator;
import repository.Repository;

import java.util.*;
import java.util.stream.Collectors;
import java.util.stream.StreamSupport;

public class ComunitatiService {
    private final Repository<Long, Utilizator> utilizatorRepo;
    private final Repository<Tuple<Long, Long>, Prietenie> prietenieRepo;

    public ComunitatiService(Repository<Long, Utilizator> utilizatorRepo,
                             Repository<Tuple<Long, Long>, Prietenie> prietenieRepo) {
        this.utilizatorRepo = utilizatorRepo;
        this.prietenieRepo = prietenieRepo;
    }

    private Map<Long, List<Long>> buildAdjList() {
        Map<Long, List<Long>> adj = StreamSupport.stream(utilizatorRepo.findAll().spliterator(), false)
                .collect(Collectors.toMap(Utilizator::getId, u -> new ArrayList<>()));

        StreamSupport.stream(prietenieRepo.findAll().spliterator(), false)
                .forEach(p -> {
                    Long u1 = p.getIdUser1();
                    Long u2 = p.getIdUser2();
                    if (adj.containsKey(u1) && adj.containsKey(u2)) {
                        adj.get(u1).add(u2);
                        adj.get(u2).add(u1);
                    }
                });

        return adj;
    }

    private void dfsComponent(Long node, Map<Long, List<Long>> adj, Set<Long> visited, List<Long> component) {
        visited.add(node);
        component.add(node);

        adj.getOrDefault(node, Collections.emptyList()).stream()
                .filter(neighbor -> !visited.contains(neighbor))
                .forEach(neighbor -> dfsComponent(neighbor, adj, visited, component));
    }

    public List<List<Long>> getComunitati() {
        Map<Long, List<Long>> adj = buildAdjList();
        Set<Long> visited = new HashSet<>();
        List<List<Long>> comunitati = new ArrayList<>();

        adj.keySet().stream()
                .filter(id -> !visited.contains(id))
                .forEach(id -> {
                    List<Long> component = new ArrayList<>();
                    dfsComponent(id, adj, visited, component);
                    comunitati.add(component);
                });

        return comunitati;
    }

    public int getNrComunitati() {
        return getComunitati().size();
    }

    private int dfsLongestPath(Long current, Map<Long, List<Long>> adj, Set<Long> localVisited) {
        localVisited.add(current);

        int maxLen = adj.getOrDefault(current, Collections.emptyList()).stream()
                .filter(neighbor -> !localVisited.contains(neighbor))
                .mapToInt(neighbor -> 1 + dfsLongestPath(neighbor, adj, localVisited))
                .max()
                .orElse(0);

        localVisited.remove(current);
        return maxLen;
    }

    private int getMaxPathInComponent(List<Long> component, Map<Long, List<Long>> adj) {
        return component.stream()
                .mapToInt(node -> dfsLongestPath(node, adj, new HashSet<>()))
                .max()
                .orElse(0);
    }

    public List<Utilizator> getCeaMaiSociabilaComunitate() {
        List<List<Long>> comunitati = getComunitati();
        if (comunitati.isEmpty()) {
            return Collections.emptyList();
        }

        Map<Long, List<Long>> adj = buildAdjList();

        return comunitati.stream()
                .max(Comparator.comparingInt(comp -> getMaxPathInComponent(comp, adj)))
                .map(comp -> comp.stream()
                        .map(utilizatorRepo::findOne)
                        .flatMap(Optional::stream)
                        .collect(Collectors.toList()))
                .orElse(Collections.emptyList());
    }
}