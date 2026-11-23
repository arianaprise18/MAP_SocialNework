package util.paging;

/**
 * Encapsulates pagination request parameters (zero-based page index and page size).
 */
public class Pageable {
    private final int pageNumber;
    private final int pageSize;

    /**
     * Constructs a new {@link Pageable} instance.
     *
     * @param pageNumber zero-based page index (must be &gt;= 0)
     * @param pageSize   number of elements per page (must be &gt; 0)
     * @throws IllegalArgumentException if pageNumber &lt; 0 or pageSize &lt;= 0
     */
    public Pageable(int pageNumber, int pageSize) {
        if (pageNumber < 0) {
            throw new IllegalArgumentException("Page number must not be negative!");
        }
        if (pageSize <= 0) {
            throw new IllegalArgumentException("Page size must be greater than zero!");
        }
        this.pageNumber = pageNumber;
        this.pageSize = pageSize;
    }

    /**
     * Returns the zero-based page index.
     *
     * @return the page number
     */
    public int getPageNumber() {
        return pageNumber;
    }

    /**
     * Returns the maximum number of elements per page.
     *
     * @return the page size
     */
    public int getPageSize() {
        return pageSize;
    }
}