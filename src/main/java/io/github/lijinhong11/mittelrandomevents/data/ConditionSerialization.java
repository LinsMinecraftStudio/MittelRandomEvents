package io.github.lijinhong11.mittelrandomevents.data;

import io.github.lijinhong11.mittelrandomevents.MittelRandomEvents;
import io.github.lijinhong11.mittelrandomevents.api.condition.ConditionType;
import io.github.lijinhong11.mittelrandomevents.api.condition.EventCondition;
import io.github.lijinhong11.mittelrandomevents.api.event.ParameterContainer;
import io.github.lijinhong11.mittelrandomevents.api.event.RandomEventManager;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/** Bidirectional map codec for persisted event conditions. */
public final class ConditionSerialization {
    private ConditionSerialization() {}

    /**
     * Decodes one condition map from {@code events.yml}.
     *
     * <p>A missing or unregistered condition type is skipped with a warning, matching how unknown
     * action types are handled, so one malformed entry cannot abort the whole file.
     *
     * @param values the persisted condition map
     * @param manager the manager used to resolve the condition type
     * @return the decoded condition, or empty when the type is missing or not registered
     */
    public static Optional<EventCondition> decode(Map<?, ?> values, RandomEventManager manager) {
        Object rawType = values.get("type");
        String type = rawType == null ? "" : String.valueOf(rawType).trim();
        if (type.isEmpty()) {
            warn("Skipping condition without a type");
            return Optional.empty();
        }
        Optional<ConditionType> conditionType = manager.getCondition(type);
        if (conditionType.isEmpty()) {
            warn("Skipping condition with unknown type: " + type);
            return Optional.empty();
        }
        return Optional.of(new EventCondition(
                conditionType.get(),
                new ParameterContainer(stringMap(values.get("parameters"))),
                decodeChildren(values.get("conditions"), manager)));
    }

    /**
     * Encodes one condition for {@code events.yml}.
     *
     * @param condition the condition to encode
     * @return the serialized condition map
     */
    public static Map<String, Object> encode(EventCondition condition) {
        Map<String, Object> values = new LinkedHashMap<>();
        values.put("type", condition.type().type());
        values.put("parameters", new LinkedHashMap<>(condition.parameters().asMap()));
        values.put(
                "conditions",
                condition.conditions().stream()
                        .map(ConditionSerialization::encode)
                        .toList());
        return values;
    }

    private static Map<String, Object> stringMap(Object value) {
        Map<String, Object> result = new LinkedHashMap<>();
        if (value instanceof Map<?, ?> map) {
            map.forEach((key, nested) -> result.put(String.valueOf(key), nested));
        }
        return result;
    }

    private static List<EventCondition> decodeChildren(Object rawConditions, RandomEventManager manager) {
        List<EventCondition> conditions = new ArrayList<>();
        if (rawConditions instanceof Iterable<?> iterable) {
            for (Object value : iterable) {
                if (value instanceof Map<?, ?> map) {
                    decode(map, manager).ifPresent(conditions::add);
                }
            }
        }
        return conditions;
    }

    private static void warn(String message) {
        MittelRandomEvents.getInstance().getLogger().warning(message);
    }
}
