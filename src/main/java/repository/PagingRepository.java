package repository;

import domain.Entity;
import util.paging.Page;
import util.paging.Pageable;

/**
 * Extension of {@link Repository} supporting paginated retrieval of entities.
 *
 * @param <ID> type of the entity identifier
 * @param <E>  type of the entities stored in the repository
 */
public interface PagingRepository<ID, E extends Entity<ID>> extends Repository<ID, E> {

    /**
     * Retrieves a single page of entities according to the given {@link Pageable} parameters.
     *
     * @param pageable pagination parameters (page number and page size)
     * @return a {@link Page} containing the elements on the requested page and the total element count
     * @throws IllegalArgumentException if pageable is null or contains invalid bounds
     */
    Page<E> findAllOnPage(Pageable pageable);
}