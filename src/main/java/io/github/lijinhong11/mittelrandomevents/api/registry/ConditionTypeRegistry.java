package io.github.lijinhong11.mittelrandomevents.api.registry;

import io.github.lijinhong11.mittelrandomevents.api.condition.ConditionType;

/**
 * Registry containing built-in and externally provided {@link ConditionType} implementations.
 */
public final class ConditionTypeRegistry extends DefaultRegistry<ConditionType> {
    /**
     * Creates a condition type registry that uses {@link ConditionType#type()} as its key.
     */
    public ConditionTypeRegistry() {
        super(ConditionType::type);
    }
}
