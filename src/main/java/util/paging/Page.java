package util.paging;

/**
 * Represents a single page of elements along with the total number of matching elements.
 *
 * @param <E> type of elements contained in the page
 */
public class Page<E> {
    private final Iterable<E> elementsOnPage;
    private final int totalNumberOfElements;

    /**
     * Constructs a new {@link Page} result.
     *
     * @param elementsOnPage        elements belonging to the requested page
     * @param totalNumberOfElements total number of elements across all pages
     */
    public Page(Iterable<E> elementsOnPage, int totalNumberOfElements) {
        this.elementsOnPage = elementsOnPage;
        this.totalNumberOfElements = totalNumberOfElements;
    }

    /**
     * Returns the elements on the current page.
     *
     * @return iterable of elements on this page
     */
    public Iterable<E> getElementsOnPage() {
        return elementsOnPage;
    }

    /**
     * Returns the total number of elements available across all pages.
     *
     * @return total element count
     */
    public int getTotalNumberOfElements() {
        return totalNumberOfElements;
    }
}