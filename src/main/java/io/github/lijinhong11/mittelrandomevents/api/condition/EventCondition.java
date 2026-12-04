package io.github.lijinhong11.mittelrandomevents.api.condition;

import io.github.lijinhong11.mittelrandomevents.api.event.EventContext;
import io.github.lijinhong11.mittelrandomevents.api.event.ParameterContainer;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * One configured condition belonging to a {@code RandomEvent} or an {@code EventAction}.
 *
 * <p>This class intentionally contains data only. It does not perform the check itself. The check
 * is delegated to {@link #type()}, and composite condition types such as {@code all_of},
 * {@code any_of} and {@code not} store their nested conditions in {@link #conditions()}.
 */
public final class EventCondition {
    private final ConditionType type;
    private final ParameterContainer parameters;
    private List<EventCondition> conditions;

    /**
     * Creates a condition from configuration parameters.
     *
     * @param type the condition type that tests this condition
     * @param parameters condition-specific parameters
     * @throws NullPointerException if {@code type} is null
     */
    public EventCondition(ConditionType type, Map<String, ?> parameters) {
        this(type, new ParameterContainer(parameters), List.of());
    }

    /**
     * Creates a condition from a parameter container.
     *
     * @param type the condition type that tests this condition
     * @param parameters the mutable condition-specific parameter container
     * @throws NullPointerException if {@code type} is null
     */
    public EventCondition(ConditionType type, ParameterContainer parameters) {
        this(type, parameters, List.of());
    }

    /**
     * Creates a condition with nested conditions.
     *
     * @param type the condition type that tests this condition
     * @param parameters condition-specific parameters
     * @param conditions nested conditions used by composite condition types
     * @throws NullPointerException if {@code type} is null
     */
    public EventCondition(ConditionType type, ParameterContainer parameters, List<EventCondition> conditions) {
        this.type = Objects.requireNonNull(type, "type");
        this.parameters = parameters == null ? new ParameterContainer() : parameters;
        this.conditions = conditions == null ? List.of() : List.copyOf(conditions);
    }

    /**
     * @return the condition type that tests this condition
     */
    public ConditionType type() {
        return type;
    }

    /**
     * @return the mutable condition-specific parameter container
     */
    public ParameterContainer parameters() {
        return parameters;
    }

    /**
     * @return the nested conditions of a composite condition, empty otherwise
     */
    public List<EventCondition> conditions() {
        return conditions;
    }

    /**
     * Creates a condition without parameters.
     *
     * @param type the condition type that tests this condition
     * @return a parameterless event condition
     * @throws NullPointerException if {@code type} is null
     */
    public static EventCondition of(ConditionType type) {
        return new EventCondition(type, new ParameterContainer(), List.of());
    }

    /**
     * Adds a nested condition, used by composite condition types.
     *
     * @param condition the nested condition
     */
    public void addCondition(EventCondition condition) {
        ArrayList<EventCondition> updated = new ArrayList<>(conditions);
        updated.add(Objects.requireNonNull(condition, "condition"));
        conditions = List.copyOf(updated);
    }

    /**
     * Removes a nested condition.
     *
     * @param condition the nested condition
     * @return {@code true} when the condition was present
     */
    public boolean removeCondition(EventCondition condition) {
        ArrayList<EventCondition> updated = new ArrayList<>(conditions);
        if (!updated.remove(condition)) return false;
        conditions = List.copyOf(updated);
        return true;
    }

    /**
     * Replaces the nested conditions.
     *
     * @param conditions the nested conditions
     */
    public void setConditions(Collection<? extends EventCondition> conditions) {
        this.conditions = List.copyOf(conditions);
    }

    /**
     * Tests this condition through its condition type.
     *
     * @param context the runtime context used for the condition check
     * @return {@code true} when the condition passes
     */
    public boolean test(EventContext context) {
        return type.test(this, context);
    }
}
