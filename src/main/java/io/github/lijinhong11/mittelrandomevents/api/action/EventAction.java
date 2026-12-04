package io.github.lijinhong11.mittelrandomevents.api.action;

import io.github.lijinhong11.mittelrandomevents.api.condition.EventCondition;
import io.github.lijinhong11.mittelrandomevents.api.event.ParameterContainer;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * One configured action belonging to a {@code RandomEvent}.
 *
 * <p>This class intentionally contains data only. It does not execute anything. When a line
 * selects the owning event, {@code RandomEventLine} passes this object to {@link #type()}.
 */
public final class EventAction {
    private final ActionType type;
    private final ParameterContainer parameters;
    private List<EventCondition> conditions;

    /**
     * Creates an event action
     *
     * @param type the action type that knows how to execute this action
     * @param parameters the mutable action-specific parameter container
     */
    public EventAction(ActionType type, Map<String, ?> parameters) {
        this(type, new ParameterContainer(parameters), List.of());
    }

    /**
     * Creates an event action
     *
     * @param type the action type that knows how to execute this action
     * @param parameters the mutable action-specific parameter container
     */
    public EventAction(ActionType type, ParameterContainer parameters) {
        this(type, parameters, List.of());
    }

    /**
     * Creates an action with its execution conditions.
     *
     * @param type the action type that knows how to execute this action
     * @param parameters action-specific parameters; {@code null} is treated as an empty container
     * @param conditions conditions that must all pass before this action runs
     * @throws NullPointerException if {@code type} is null
     */
    public EventAction(ActionType type, ParameterContainer parameters, List<EventCondition> conditions) {
        this.type = Objects.requireNonNull(type, "type");
        this.parameters = parameters == null ? new ParameterContainer() : parameters;
        this.conditions = conditions == null ? List.of() : List.copyOf(conditions);
    }

    /**
     * @return the action type that executes this action
     */
    public ActionType type() {
        return type;
    }

    public ParameterContainer parameters() {
        return parameters;
    }

    public List<EventCondition> conditions() {
        return conditions;
    }

    /**
     * Creates an action without parameters.
     *
     * @param type the action type that executes this action
     * @return a parameterless event action
     * @throws NullPointerException if {@code type} is null
     */
    public static EventAction of(ActionType type) {
        return new EventAction(type, new ParameterContainer(), List.of());
    }

    public void addCondition(EventCondition condition) {
        ArrayList<EventCondition> updated = new ArrayList<>(conditions);
        updated.add(Objects.requireNonNull(condition, "condition"));
        conditions = List.copyOf(updated);
    }

    public boolean removeCondition(EventCondition condition) {
        ArrayList<EventCondition> updated = new ArrayList<>(conditions);
        if (!updated.remove(condition)) return false;
        conditions = List.copyOf(updated);
        return true;
    }

    public void setConditions(Collection<? extends EventCondition> conditions) {
        this.conditions = List.copyOf(conditions);
    }
}
