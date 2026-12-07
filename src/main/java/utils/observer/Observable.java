package utils.observer;

import utils.events.Event;

/**
 * Subject maintaining registered observers and notifying them on state changes.
 *
 * @param <E> event type
 */
public interface Observable<E extends Event> {

    /**
     * Registers an observer.
     *
     * @param observer observer to add
     */
    void addObserver(Observer<E> observer);

    /**
     * Unregisters an observer.
     *
     * @param observer observer to remove
     */
    void removeObserver(Observer<E> observer);

    /**
     * Notifies all registered observers of the given event.
     *
     * @param event event to broadcast
     */
    void notifyObservers(E event);
}