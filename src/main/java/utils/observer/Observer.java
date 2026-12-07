package utils.observer;

import utils.events.Event;

/**
 * Receives change notifications from an {@link Observable} service.
 *
 * @param <E> event type
 */
public interface Observer<E extends Event> {

    /**
     * Invoked when the observed subject notifies a change.
     *
     * @param event event describing the change
     */
    void update(E event);
}