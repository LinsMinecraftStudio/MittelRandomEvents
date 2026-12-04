package io.github.lijinhong11.mittelrandomevents.api.condition;

import io.github.lijinhong11.mittelrandomevents.api.Localized;
import io.github.lijinhong11.mittelrandomevents.api.event.EventContext;
import java.util.Collection;
import java.util.List;
import org.jetbrains.annotations.NotNull;

/**
 * Describes one testable condition type.
 *
 * <p>A condition type is the extension point used by other plugins to add their own event
 * eligibility checks. The type does not belong to one specific {@link EventCondition}; it is
 * registered once and can then be referenced by many condition instances.
 *
 * <p>Implementations should keep {@link #type()} stable. Configuration files refer to this value,
 * so changing it is a breaking configuration change. Display text is resolved from
 * {@code mre.condition.<type>.*} language entries. The inherited {@link Localized} members are all
 * required, so every condition type supplies its own display name, description and GUI icon.
 */
public interface ConditionType extends Localized {
    /**
     * Returns the unique identifier used to find this condition type in the condition type
     * registry and in configuration files.
     *
     * @return the non-blank condition type identifier
     */
    @NotNull String type();

    /**
     * Returns the identifier used by {@link Localized} consumers, which is the condition type.
     *
     * @return the condition type identifier
     */
    @Override
    default String id() {
        return type();
    }

    /**
     * Tests one configured condition.
     *
     * <p>The {@code condition} contains the type identifier and arbitrary configuration
     * parameters. Composite condition types receive their nested conditions through
     * {@link EventCondition#conditions()}.
     *
     * @param condition the configured condition instance to test
     * @param context the runtime context of the event
     * @return {@code true} when the condition passes
     * @throws IllegalArgumentException if a required parameter is missing or invalid
     */
    boolean test(@NotNull EventCondition condition, @NotNull EventContext context);

    /**
     * Returns the parameter names supported by this condition type.
     *
     * <p>This metadata is intended for configuration UIs and validation. It does not replace
     * runtime validation inside {@link #test(EventCondition, EventContext)}.
     *
     * @return supported parameter names
     */
    default Collection<String> parameterNames() {
        return List.of();
    }

    /**
     * Creates the configuration template used when this type is added from a GUI.
     *
     * <p>Implementations that require parameters should override this method so a newly added
     * condition starts with valid example values.
     *
     * @return a new condition of this type
     */
    default EventCondition template() {
        return EventCondition.of(this);
    }
}
