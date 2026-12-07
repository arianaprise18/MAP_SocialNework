package utils.events;

/**
 * Event emitted whenever a domain entity is added, updated, or deleted.
 */
public class EntityChangeEvent implements Event {
    private final ChangeEventType type;
    private final Object data;
    private final Object oldData;

    /**
     * Creates an entity change event without previous state.
     *
     * @param type type of modification
     * @param data affected entity
     */
    public EntityChangeEvent(ChangeEventType type, Object data) {
        this(type, data, null);
    }

    /**
     * Creates an entity change event with both new and previous state.
     *
     * @param type    type of modification
     * @param data    new entity state
     * @param oldData previous entity state
     */
    public EntityChangeEvent(ChangeEventType type, Object data, Object oldData) {
        this.type = type;
        this.data = data;
        this.oldData = oldData;
    }

    /**
     * Returns the change type.
     *
     * @return change event type
     */
    public ChangeEventType getType() {
        return type;
    }

    /**
     * Returns the affected entity.
     *
     * @return affected entity
     */
    public Object getData() {
        return data;
    }

    /**
     * Returns the previous state of the entity, if any.
     *
     * @return previous entity state or {@code null}
     */
    public Object getOldData() {
        return oldData;
    }
}