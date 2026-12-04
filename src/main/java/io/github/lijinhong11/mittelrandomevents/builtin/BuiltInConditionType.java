package io.github.lijinhong11.mittelrandomevents.builtin;

import io.github.lijinhong11.mittelrandomevents.api.condition.ConditionType;
import io.github.lijinhong11.mittelrandomevents.api.condition.EventCondition;
import io.github.lijinhong11.mittelrandomevents.api.event.EventContext;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import net.kyori.adventure.text.Component;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.command.CommandSender;
import org.jetbrains.annotations.Nullable;
import org.jspecify.annotations.NonNull;

/**
 * Built-in condition types shipped with MittelRandomEvents.
 *
 * <p>Every constant is registered by the plugin during startup. External plugins can add their own
 * {@link ConditionType} implementations to the same registry without modifying this enum.
 */
public enum BuiltInConditionType implements ConditionType {
    /** Requires the selected player count to be within an inclusive range. */
    PLAYERS("players") {
        @Override
        public boolean test(@NonNull EventCondition condition, @NonNull EventContext context) {
            return inRange(
                    context.getSelectedPlayers().size(),
                    integer(condition, "min", 0),
                    integer(condition, "max", Integer.MAX_VALUE));
        }
    },

    /** Requires the selected world count to be within an inclusive range. */
    WORLDS("worlds") {
        @Override
        public boolean test(@NonNull EventCondition condition, @NonNull EventContext context) {
            return inRange(
                    context.getSelectedWorlds().size(),
                    integer(condition, "min", 0),
                    integer(condition, "max", Integer.MAX_VALUE));
        }
    },

    /** Requires at least one selected player to have a permission. */
    PLAYER_PERMISSION("player_permission") {
        @Override
        public boolean test(@NonNull EventCondition condition, @NonNull EventContext context) {
            String permission = string(condition, "permission");
            return context.getSelectedPlayers().stream().anyMatch(player -> player.hasPermission(permission));
        }
    },

    /** Requires a selected world with the given name. */
    WORLD("world") {
        @Override
        public boolean test(@NonNull EventCondition condition, @NonNull EventContext context) {
            String worldName = string(condition, "name");
            return context.getSelectedWorlds().stream().map(World::getName).anyMatch(worldName::equals);
        }
    },

    /** Requires a selected player's name to contain text. */
    PLAYER_NAME_CONTAINS("player_name_contains") {
        @Override
        public boolean test(@NonNull EventCondition condition, @NonNull EventContext context) {
            String text = string(condition, "value");
            return context.getSelectedPlayers().stream()
                    .anyMatch(player -> player.getName().contains(text));
        }
    },

    /** Requires a selected world's name to contain text. */
    WORLD_NAME_CONTAINS("world_name_contains") {
        @Override
        public boolean test(@NonNull EventCondition condition, @NonNull EventContext context) {
            String text = string(condition, "value");
            return context.getSelectedWorlds().stream()
                    .anyMatch(world -> world.getName().contains(text));
        }
    },

    /** Requires the server online player count to be within an inclusive range. */
    SERVER_ONLINE_PLAYERS("server_online_players") {
        @Override
        public boolean test(@NonNull EventCondition condition, @NonNull EventContext context) {
            return inRange(
                    Bukkit.getOnlinePlayers().size(),
                    integer(condition, "min", 0),
                    integer(condition, "max", Integer.MAX_VALUE));
        }
    },

    /** Requires a plugin to be enabled. */
    SERVER_PLUGIN_ENABLED("server_plugin_enabled") {
        @Override
        public boolean test(@NonNull EventCondition condition, @NonNull EventContext context) {
            return Bukkit.getPluginManager().isPluginEnabled(string(condition, "name"));
        }
    },

    /** Requires a plugin to be absent or disabled. */
    SERVER_PLUGIN_DISABLED("server_plugin_disabled") {
        @Override
        public boolean test(@NonNull EventCondition condition, @NonNull EventContext context) {
            return !Bukkit.getPluginManager().isPluginEnabled(string(condition, "name"));
        }
    },

    /** Requires the server version string to contain text. */
    SERVER_VERSION_CONTAINS("server_version_contains") {
        @Override
        public boolean test(@NonNull EventCondition condition, @NonNull EventContext context) {
            return Bukkit.getVersion().contains(string(condition, "value"));
        }
    },

    /** Requires the server TPS to be at least the configured value. */
    SERVER_TPS("server_tps") {
        @Override
        public boolean test(@NonNull EventCondition condition, @NonNull EventContext context) {
            return Bukkit.getServer().getTPS()[0] >= decimal(condition, "min", 0.0D);
        }
    },

    /** Requires a selected world to be within a time range in ticks. */
    WORLD_TIME("world_time") {
        @Override
        public boolean test(@NonNull EventCondition condition, @NonNull EventContext context) {
            int minimum = integer(condition, "min", 0);
            int maximum = integer(condition, "max", 24000);
            return context.getSelectedWorlds().stream()
                    .anyMatch(world -> inRange((int) (world.getTime() % 24000L), minimum, maximum));
        }
    },

    /** Requires a selected world to have the configured storm state. */
    WEATHER("weather") {
        @Override
        public boolean test(@NonNull EventCondition condition, @NonNull EventContext context) {
            boolean storm = bool(condition, "storm", true);
            return context.getSelectedWorlds().stream().anyMatch(world -> world.hasStorm() == storm);
        }
    },

    /** Requires a selected player to have the configured game mode. */
    PLAYER_GAMEMODE("player_gamemode") {
        @Override
        public boolean test(@NonNull EventCondition condition, @NonNull EventContext context) {
            String mode = string(condition, "mode");
            return context.getSelectedPlayers().stream()
                    .anyMatch(player -> player.getGameMode().name().equalsIgnoreCase(mode));
        }
    },

    /** Requires a selected player's health to be within an inclusive range. */
    PLAYER_HEALTH("player_health") {
        @Override
        public boolean test(@NonNull EventCondition condition, @NonNull EventContext context) {
            double minimum = decimal(condition, "min", 0.0D);
            double maximum = decimal(condition, "max", 20.0D);
            return context.getSelectedPlayers().stream()
                    .anyMatch(player -> player.getHealth() >= minimum && player.getHealth() <= maximum);
        }
    },

    /** Requires a selected world to have the configured difficulty. */
    WORLD_DIFFICULTY("world_difficulty") {
        @Override
        public boolean test(@NonNull EventCondition condition, @NonNull EventContext context) {
            String difficulty = string(condition, "difficulty");
            return context.getSelectedWorlds().stream()
                    .anyMatch(world -> world.getDifficulty().name().equalsIgnoreCase(difficulty));
        }
    },

    /** Matches a PlaceholderAPI value for at least one selected player. */
    PLACEHOLDER_PLAYER_EQUALS("placeholder_player_equals") {
        @Override
        public boolean test(@NonNull EventCondition condition, @NonNull EventContext context) {
            if (!Bukkit.getPluginManager().isPluginEnabled("PlaceholderAPI")) return false;
            String placeholder = string(condition, "placeholder");
            String expected = string(condition, "expected");
            return context.getSelectedPlayers().stream()
                    .map(player -> PlaceholderApiResolver.resolve(placeholder, player))
                    .anyMatch(expected::equals);
        }
    },

    /** Matches a server-level PlaceholderAPI value. */
    PLACEHOLDER_SERVER_EQUALS("placeholder_server_equals") {
        @Override
        public boolean test(@NonNull EventCondition condition, @NonNull EventContext context) {
            if (!Bukkit.getPluginManager().isPluginEnabled("PlaceholderAPI")) return false;
            return PlaceholderApiResolver.resolve(string(condition, "placeholder"), null)
                    .equals(string(condition, "expected"));
        }
    },

    /** Matches a MiniPlaceholders value for at least one selected player. */
    MINI_PLACEHOLDER_PLAYER_EQUALS("mini_placeholder_player_equals") {
        @Override
        public boolean test(@NonNull EventCondition condition, @NonNull EventContext context) {
            if (!Bukkit.getPluginManager().isPluginEnabled("MiniPlaceholders")) return false;
            String placeholder = string(condition, "placeholder");
            String expected = string(condition, "expected");
            return context.getSelectedPlayers().stream()
                    .map(player -> MiniPlaceholdersResolver.resolve(placeholder, player))
                    .anyMatch(expected::equals);
        }
    },

    /** Requires every nested condition to pass. */
    ALL_OF("all_of") {
        @Override
        public boolean test(@NonNull EventCondition condition, @NonNull EventContext context) {
            return condition.conditions().stream().allMatch(nested -> nested.test(context));
        }
    },

    /** Requires at least one nested condition to pass. */
    ANY_OF("any_of") {
        @Override
        public boolean test(@NonNull EventCondition condition, @NonNull EventContext context) {
            return condition.conditions().stream().anyMatch(nested -> nested.test(context));
        }
    },

    /** Requires no nested condition to pass. */
    NOT("not") {
        @Override
        public boolean test(@NonNull EventCondition condition, @NonNull EventContext context) {
            return condition.conditions().stream().noneMatch(nested -> nested.test(context));
        }
    };

    private final String type;

    /**
     * Creates a built-in condition type.
     *
     * @param type the configuration identifier of this condition type
     */
    BuiltInConditionType(String type) {
        this.type = type;
    }

    /**
     * Returns the identifier used in {@link EventCondition} configuration.
     *
     * @return the built-in condition identifier
     */
    @Override
    public @NonNull String type() {
        return type;
    }

    @Override
    public Component displayName(@Nullable CommandSender sender) {
        return localized(sender, "name");
    }

    @Override
    public Component description(@Nullable CommandSender sender) {
        return localized(sender, "description");
    }

    @Override
    public Material icon() {
        return Material.COMPARATOR;
    }

    private Component localized(@Nullable CommandSender sender, String key) {
        return BuiltInLocalization.get(sender, "mre.condition." + type + "." + key, type);
    }

    @Override
    public Collection<String> parameterNames() {
        return switch (this) {
            case PLAYERS, WORLDS, SERVER_ONLINE_PLAYERS, WORLD_TIME, PLAYER_HEALTH -> List.of("min", "max");
            case PLAYER_PERMISSION -> List.of("permission");
            case WORLD, SERVER_PLUGIN_ENABLED, SERVER_PLUGIN_DISABLED -> List.of("name");
            case PLAYER_NAME_CONTAINS, WORLD_NAME_CONTAINS, SERVER_VERSION_CONTAINS -> List.of("value");
            case SERVER_TPS -> List.of("min");
            case WEATHER -> List.of("storm");
            case PLAYER_GAMEMODE -> List.of("mode");
            case WORLD_DIFFICULTY -> List.of("difficulty");
            case PLACEHOLDER_PLAYER_EQUALS, PLACEHOLDER_SERVER_EQUALS, MINI_PLACEHOLDER_PLAYER_EQUALS ->
                List.of("placeholder", "expected");
            default -> List.of();
        };
    }

    /**
     * Creates the GUI template condition for this type.
     *
     * @return a new condition populated with example parameters
     */
    @Override
    public EventCondition template() {
        return new EventCondition(
                this,
                switch (this) {
                    case PLAYERS, WORLDS, SERVER_ONLINE_PLAYERS -> Map.of("min", 0, "max", Integer.MAX_VALUE);
                    case PLAYER_PERMISSION -> Map.of("permission", "permission");
                    case WORLD -> Map.of("name", "world");
                    case SERVER_PLUGIN_ENABLED -> Map.of("name", "PluginName");
                    case SERVER_VERSION_CONTAINS -> Map.of("value", "version");
                    case SERVER_TPS -> Map.of("min", 20.0D);
                    case WORLD_TIME -> Map.of("min", 0, "max", 12000);
                    case WEATHER -> Map.of("storm", true);
                    case PLAYER_GAMEMODE -> Map.of("mode", "survival");
                    case PLAYER_HEALTH -> Map.of("min", 0.0D, "max", 20.0D);
                    case WORLD_DIFFICULTY -> Map.of("difficulty", "normal");
                    case PLACEHOLDER_PLAYER_EQUALS, PLACEHOLDER_SERVER_EQUALS, MINI_PLACEHOLDER_PLAYER_EQUALS ->
                        Map.of("placeholder", "%player_name%", "expected", "value");
                    default -> Map.of();
                });
    }

    private static boolean inRange(int value, int minimum, int maximum) {
        return value >= minimum && value <= maximum;
    }

    private static String string(EventCondition condition, String key) {
        Object value = condition.parameters().get(key);
        if (value == null || String.valueOf(value).isBlank()) {
            throw new IllegalArgumentException("Missing condition parameter: " + key);
        }
        return String.valueOf(value);
    }

    private static int integer(EventCondition condition, String key, int defaultValue) {
        Object value = condition.parameters().get(key);
        return value instanceof Number number ? number.intValue() : defaultValue;
    }

    private static double decimal(EventCondition condition, String key, double defaultValue) {
        Object value = condition.parameters().get(key);
        return value instanceof Number number ? number.doubleValue() : defaultValue;
    }

    private static boolean bool(EventCondition condition, String key, boolean defaultValue) {
        Object value = condition.parameters().get(key);
        if (value instanceof Boolean bool) {
            return bool;
        }
        return value == null ? defaultValue : Boolean.parseBoolean(String.valueOf(value));
    }
}
