package io.github.lijinhong11.mittelrandomevents.data;

import io.github.lijinhong11.mittelrandomevents.api.condition.ConditionType;
import io.github.lijinhong11.mittelrandomevents.api.condition.EventCondition;
import io.github.lijinhong11.mittelrandomevents.api.event.ParameterContainer;
import io.github.lijinhong11.mittelrandomevents.api.event.RandomEventManager;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Bidirectional map codec for persisted event conditions. */
public final class ConditionSerialization {
    private ConditionSerialization() {}

    /**
     * Decodes one condition map from {@code events.yml}.
     *
     * @param values the persisted condition map
     * @param manager the manager used to resolve the condition type
     * @return the decoded condition
     * @throws IllegalArgumentException if the condition type is missing, blank or not registered
     */
    public static EventCondition decode(Map<?, ?> values, RandomEventManager manager) {
        Object rawType = values.get("type");
        if (rawType == null || String.valueOf(rawType).isBlank()) {
            throw new IllegalArgumentException("Condition type must not be blank");
        }
        String type = String.valueOf(rawType);
        ConditionType conditionType = manager.getCondition(type)
                .orElseThrow(() -> new IllegalArgumentException("Unknown condition type: " + type));
        return new EventCondition(
                conditionType,
                new ParameterContainer(stringMap(values.get("parameters"))),
                decodeChildren(values.get("conditions"), manager));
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
                    conditions.add(decode(map, manager));
                }
            }
        }
        return conditions;
    }
}
