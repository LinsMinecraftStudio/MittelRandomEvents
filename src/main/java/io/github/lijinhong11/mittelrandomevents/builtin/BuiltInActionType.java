package io.github.lijinhong11.mittelrandomevents.builtin;

import io.github.lijinhong11.mittellib.utils.StringUtils;
import io.github.lijinhong11.mittellib.utils.components.ComponentUtils;
import io.github.lijinhong11.mittelrandomevents.MittelRandomEvents;
import io.github.lijinhong11.mittelrandomevents.api.action.ActionResult;
import io.github.lijinhong11.mittelrandomevents.api.action.ActionType;
import io.github.lijinhong11.mittelrandomevents.api.action.EventAction;
import io.github.lijinhong11.mittelrandomevents.api.event.EventContext;
import io.github.lijinhong11.mittelrandomevents.utils.RegistryUtils;
import java.time.Duration;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.function.Consumer;
import java.util.stream.Collectors;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.title.Title;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Registry;
import org.bukkit.Sound;
import org.bukkit.World;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.Nullable;
import org.jspecify.annotations.NonNull;

/**
 * Built-in action types shipped with MittelRandomEvents.
 *
 * <p>Every constant is registered by the plugin during startup. External plugins can add their
 * own {@link ActionType} implementations to
 * the same registry without modifying this enum.
 */
public enum BuiltInActionType implements ActionType {
    /**
     * Selects online players, optionally filtered by permission and world.
     */
    SELECT_PLAYERS("select_players") {
        @Override
        public @NonNull ActionResult execute(@NonNull EventAction action, @NonNull EventContext context) {
            String permission = stringParameter(action, "permission", "", null);
            String worldName = stringParameter(action, "world", "", null);

            List<Player> players = Bukkit.getOnlinePlayers().stream()
                    .filter(player -> permission.isBlank() || player.hasPermission(permission))
                    .filter(player ->
                            worldName.isBlank() || player.getWorld().getName().equals(worldName))
                    .collect(Collectors.toCollection(ArrayList::new));
            shuffle(players, context);
            limit(players, amountParameter(action));
            context.setSelectedPlayers(players);
            return ActionResult.success();
        }
    },

    /**
     * Selects loaded worlds, optionally filtering by world name.
     */
    SELECT_WORLDS("select_worlds") {
        @Override
        public @NonNull ActionResult execute(@NonNull EventAction action, @NonNull EventContext context) {
            String worldName = stringParameter(action, "world", "", null);
            List<World> worlds = worldName.isBlank()
                    ? new ArrayList<>(Bukkit.getWorlds())
                    : Bukkit.getWorlds().stream()
                            .filter(world -> world.getName().equals(worldName))
                            .collect(Collectors.toCollection(ArrayList::new));
            shuffle(worlds, context);
            limit(worlds, amountParameter(action));
            context.setSelectedWorlds(worlds);
            return ActionResult.success();
        }
    },

    /**
     * Removes all currently selected players from the context.
     */
    CLEAR_PLAYERS("clear_players") {
        @Override
        public @NonNull ActionResult execute(@NonNull EventAction action, @NonNull EventContext context) {
            context.setSelectedPlayers(List.of());
            return ActionResult.success();
        }
    },

    /**
     * Removes all currently selected worlds from the context.
     */
    CLEAR_WORLDS("clear_worlds") {
        @Override
        public @NonNull ActionResult execute(@NonNull EventAction action, @NonNull EventContext context) {
            context.setSelectedWorlds(List.of());
            return ActionResult.success();
        }
    },

    /** Sends configured message text to the currently selected players. */
    MESSAGE_PLAYERS("message_players") {
        @Override
        public @NonNull ActionResult execute(@NonNull EventAction action, @NonNull EventContext context) {
            if (action.parameters().get("message") == null) {
                return ActionResult.valueNotPresented("message");
            }
            context.getSelectedPlayers()
                    .forEach(player -> onEntityAndWait(
                            player,
                            selected -> selected.sendMessage(
                                    ComponentUtils.deserialize(stringParameter(action, "message", "", selected)))));
            return ActionResult.success();
        }
    },

    /** Broadcasts configured message text to the server. */
    BROADCAST("broadcast") {
        @Override
        public @NonNull ActionResult execute(@NonNull EventAction action, @NonNull EventContext context) {
            if (action.parameters().get("message") == null) {
                return ActionResult.valueNotPresented("message");
            }
            Bukkit.broadcast(ComponentUtils.deserialize(stringParameter(action, "message", "", null)));
            return ActionResult.success();
        }
    },

    /** Executes a command as the console sender. */
    EXECUTE_CONSOLE_COMMAND("execute_console_command") {
        @Override
        public @NonNull ActionResult execute(@NonNull EventAction action, @NonNull EventContext context) {
            if (action.parameters().get("command") == null) {
                return ActionResult.valueNotPresented("command");
            }
            if (booleanParameter(action, "runForEachPlayer", false, null)) {
                boolean successful = true;
                for (Player player : context.getSelectedPlayers()) {
                    successful &= Bukkit.dispatchCommand(
                            Bukkit.getConsoleSender(),
                            interpolateCommand(
                                    stringParameter(action, "command", "", player), action, context, player));
                }
                return commandResult(successful);
            }
            String command = stringParameter(action, "command", "", null);
            return commandResult(Bukkit.dispatchCommand(
                    Bukkit.getConsoleSender(), interpolateCommand(command, action, context, null)));
        }
    },

    /** Executes a command once for every selected player. */
    EXECUTE_PLAYER_COMMAND("execute_player_command") {
        @Override
        public @NonNull ActionResult execute(@NonNull EventAction action, @NonNull EventContext context) {
            if (action.parameters().get("command") == null) {
                return ActionResult.valueNotPresented("command");
            }
            AtomicBoolean successful = new AtomicBoolean(true);
            context.getSelectedPlayers()
                    .forEach(player -> onEntityAndWait(player, selected -> {
                        if (!selected.performCommand(stringParameter(action, "command", "", selected))) {
                            successful.set(false);
                        }
                    }));
            return commandResult(successful.get());
        }
    },

    /** Heals every selected player by the configured amount. */
    HEAL_PLAYERS("heal_players") {
        @Override
        public @NonNull ActionResult execute(@NonNull EventAction action, @NonNull EventContext context) {
            if (action.parameters().get("amount") == null) {
                return ActionResult.valueNotPresented("amount");
            }
            double amount = doubleParameter(action, "amount", 0.0D, null);
            context.getSelectedPlayers()
                    .forEach(player -> onEntityAndWait(
                            player,
                            selected -> selected.setHealth(
                                    Math.min(selected.getMaxHealth(), selected.getHealth() + Math.max(0.0D, amount)))));
            return ActionResult.success();
        }
    },

    /** Damages every selected player by the configured amount. */
    DAMAGE_PLAYERS("damage_players") {
        @Override
        public @NonNull ActionResult execute(@NonNull EventAction action, @NonNull EventContext context) {
            if (action.parameters().get("amount") == null) {
                return ActionResult.valueNotPresented("amount");
            }
            double amount = Math.max(0.0D, doubleParameter(action, "amount", 0.0D, null));
            context.getSelectedPlayers()
                    .forEach(player -> onEntityAndWait(player, selected -> selected.damage(amount)));
            return ActionResult.success();
        }
    },

    /** Clears the inventories of every selected player. */
    CLEAR_INVENTORIES("clear_inventories") {
        @Override
        public @NonNull ActionResult execute(@NonNull EventAction action, @NonNull EventContext context) {
            context.getSelectedPlayers()
                    .forEach(player -> onEntityAndWait(
                            player, selected -> selected.getInventory().clear()));
            return ActionResult.success();
        }
    },

    /** Plays a Bukkit sound at every selected player's location. */
    PLAY_SOUND("play_sound") {
        @Override
        public @NonNull ActionResult execute(@NonNull EventAction action, @NonNull EventContext context) {
            String soundName = stringParameter(action, "sound", "minecraft:block.note_block.pling", null);
            Sound sound = RegistryUtils.get(Registry.SOUND_EVENT, soundName);
            if (sound == null) {
                return ActionResult.invalidValue("sound", soundName);
            }
            float volume = (float) doubleParameter(action, "volume", 1.0D, null);
            float pitch = (float) doubleParameter(action, "pitch", 1.0D, null);
            context.getSelectedPlayers()
                    .forEach(player -> onEntityAndWait(
                            player, selected -> selected.playSound(selected.getLocation(), sound, volume, pitch)));
            return ActionResult.success();
        }
    },

    /** Applies storm and thunder settings to every selected world. */
    SET_WEATHER("set_weather") {
        @Override
        public @NonNull ActionResult execute(@NonNull EventAction action, @NonNull EventContext context) {
            boolean storm = booleanParameter(action, "storm", false, null);
            boolean thunder = booleanParameter(action, "thunder", false, null);
            context.getSelectedWorlds().forEach(world -> {
                world.setStorm(storm);
                world.setThundering(thunder);
            });
            return ActionResult.success();
        }
    },

    /** Stops all actions after this action in the current event. */
    STOP_ACTIONS("stop_actions") {
        @Override
        public @NonNull ActionResult execute(@NonNull EventAction action, @NonNull EventContext context) {
            context.stop();
            return ActionResult.success();
        }
    },

    /** Skips the action immediately following this action. */
    SKIP_NEXT_ACTION("skip_next_action") {
        @Override
        public @NonNull ActionResult execute(@NonNull EventAction action, @NonNull EventContext context) {
            context.skipNext();
            return ActionResult.success();
        }
    },

    /** Shows a title and subtitle to every selected player. */
    SEND_TITLE("send_title") {
        @Override
        public @NonNull ActionResult execute(@NonNull EventAction action, @NonNull EventContext context) {
            if (action.parameters().get("title") == null && action.parameters().get("subtitle") == null) {
                return ActionResult.valueNotPresented("title");
            }
            int fadeIn = amountParameter(action, "fadeIn", 10);
            int stay = amountParameter(action, "stay", 70);
            int fadeOut = amountParameter(action, "fadeOut", 20);
            context.getSelectedPlayers()
                    .forEach(player -> onEntityAndWait(
                            player,
                            selected -> selected.showTitle(Title.title(
                                    ComponentUtils.deserialize(stringParameter(action, "title", "", selected)),
                                    ComponentUtils.deserialize(stringParameter(action, "subtitle", "", selected)),
                                    Title.Times.times(
                                            Duration.ofMillis(fadeIn * 50L),
                                            Duration.ofMillis(stay * 50L),
                                            Duration.ofMillis(fadeOut * 50L))))));
            return ActionResult.success();
        }
    },

    /** Shows text in the action bar of every selected player. */
    SEND_ACTION_BAR("send_action_bar") {
        @Override
        public @NonNull ActionResult execute(@NonNull EventAction action, @NonNull EventContext context) {
            if (action.parameters().get("message") == null) {
                return ActionResult.valueNotPresented("message");
            }
            context.getSelectedPlayers()
                    .forEach(player -> onEntityAndWait(
                            player,
                            selected -> selected.sendActionBar(
                                    ComponentUtils.deserialize(stringParameter(action, "message", "", selected)))));
            return ActionResult.success();
        }
    },

    /** Sets the time of every selected world. */
    SET_TIME("set_time") {
        @Override
        public @NonNull ActionResult execute(@NonNull EventAction action, @NonNull EventContext context) {
            if (action.parameters().get("time") == null) {
                return ActionResult.valueNotPresented("time");
            }
            int time = amountParameter(action, "time", 0);
            if (time > 24000) {
                return ActionResult.intRange("time", 0, 24000);
            }
            context.getSelectedWorlds().forEach(world -> world.setTime(time));
            return ActionResult.success();
        }
    },

    /** Teleports every selected player to the configured coordinates. */
    TELEPORT_PLAYERS("teleport_players") {
        @Override
        public @NonNull ActionResult execute(@NonNull EventAction action, @NonNull EventContext context) {
            if (action.parameters().get("x") == null) {
                return ActionResult.valueNotPresented("x");
            }
            if (action.parameters().get("y") == null) {
                return ActionResult.valueNotPresented("y");
            }
            if (action.parameters().get("z") == null) {
                return ActionResult.valueNotPresented("z");
            }
            String worldName = stringParameter(action, "world", "", null);
            World world = worldName.isBlank() ? null : Bukkit.getWorld(worldName);
            if (world == null && !worldName.isBlank()) {
                return ActionResult.invalidValue("world", worldName);
            }
            double x = doubleParameter(action, "x", 0.0D, null);
            double y = doubleParameter(action, "y", 0.0D, null);
            double z = doubleParameter(action, "z", 0.0D, null);
            context.getSelectedPlayers()
                    .forEach(player -> onEntityAndWait(player, selected -> {
                        World target = world == null ? selected.getWorld() : world;
                        selected.teleport(new Location(
                                target,
                                x,
                                y,
                                z,
                                selected.getLocation().getYaw(),
                                selected.getLocation().getPitch()));
                    }));
            return ActionResult.success();
        }
    };

    private final String id;

    /**
     * Creates a built-in action type.
     *
     * @param id the configuration identifier of this action type
     */
    BuiltInActionType(String id) {
        this.id = id;
    }

    /**
     * Returns the identifier used in {@link EventAction} configuration.
     *
     * @return the built-in action identifier
     */
    @Override
    public @NonNull String id() {
        return id;
    }

    @Override
    public @NonNull Component displayName(@Nullable CommandSender sender) {
        return localized(sender, "name");
    }

    @Override
    public Component description(@Nullable CommandSender sender) {
        return localized(sender, "description");
    }

    private Component localized(@Nullable CommandSender sender, String key) {
        return BuiltInLocalization.get(sender, "mre.action." + id + "." + key, id);
    }

    @Override
    public Collection<String> parameterNames() {
        return switch (this) {
            case SELECT_PLAYERS -> List.of("permission", "world", "amount");
            case SELECT_WORLDS -> List.of("world", "amount");
            case MESSAGE_PLAYERS, BROADCAST -> List.of("message");
            case EXECUTE_CONSOLE_COMMAND -> List.of("command", "runForEachPlayer");
            case EXECUTE_PLAYER_COMMAND -> List.of("command");
            case HEAL_PLAYERS, DAMAGE_PLAYERS -> List.of("amount");
            case PLAY_SOUND -> List.of("sound", "volume", "pitch");
            case SET_WEATHER -> List.of("storm", "thunder");
            case SEND_TITLE -> List.of("title", "subtitle", "fadeIn", "stay", "fadeOut");
            case SEND_ACTION_BAR -> List.of("message");
            case SET_TIME -> List.of("time");
            case TELEPORT_PLAYERS -> List.of("world", "x", "y", "z");
            default -> List.of();
        };
    }

    private static String stringParameter(EventAction action, String key, String defaultValue, Player player) {
        Object value = action.parameters().get(key);
        return value == null ? defaultValue : StringUtils.parsePlaceholders(player, String.valueOf(value));
    }

    private static int amountParameter(EventAction action) {
        return amountParameter(action, "amount", 0);
    }

    private static int amountParameter(EventAction action, String key, int defaultValue) {
        Object value = action.parameters().get(key);
        if (value instanceof Number number) {
            return Math.max(0, number.intValue());
        }
        if (value == null) {
            return defaultValue;
        }
        try {
            return Math.max(0, Integer.parseInt(StringUtils.parsePlaceholders(String.valueOf(value))));
        } catch (NumberFormatException ignored) {
            return defaultValue;
        }
    }

    private static double doubleParameter(EventAction action, String key, double defaultValue, Player player) {
        Object value = action.parameters().get(key);
        if (value instanceof Number number) {
            return number.doubleValue();
        }
        try {
            return value == null
                    ? defaultValue
                    : Double.parseDouble(StringUtils.parsePlaceholders(player, String.valueOf(value)));
        } catch (NumberFormatException ignored) {
            return defaultValue;
        }
    }

    private static boolean booleanParameter(EventAction action, String key, boolean defaultValue, Player player) {
        Object value = action.parameters().get(key);
        return value == null
                ? defaultValue
                : Boolean.parseBoolean(StringUtils.parsePlaceholders(player, String.valueOf(value)));
    }

    /**
     * Expands action/context parameters in a console command using {@code %name%}. When a player
     * is supplied, common player values are also available as {@code player}, {@code playerUuid},
     * {@code playerWorld}, {@code playerX},
     * {@code playerY} and {@code playerZ}.
     */
    private static String interpolateCommand(String command, EventAction action, EventContext context, Player player) {
        Map<String, Object> variables = new LinkedHashMap<>(context.parameters().asMap());
        variables.putAll(action.parameters().asMap());
        if (player != null) {
            variables.put("player", player.getName());
            variables.put("playerUuid", player.getUniqueId());
            variables.put("playerWorld", player.getWorld().getName());
            variables.put("playerX", player.getX());
            variables.put("playerY", player.getY());
            variables.put("playerZ", player.getZ());
        }

        String result = command;
        for (Map.Entry<String, Object> entry : variables.entrySet()) {
            String value = String.valueOf(entry.getValue());
            result = result.replace("%" + entry.getKey() + "%", value);
        }
        return result;
    }

    private static ActionResult commandResult(boolean successful) {
        return successful
                ? ActionResult.success()
                : ActionResult.fail(player -> MittelRandomEvents.getInstance()
                        .getLanguageManager()
                        .getMsgComponent(player, "mre.action.error.command_failed"));
    }

    private static void onEntityAndWait(Player player, Consumer<Player> action) {
        CompletableFuture<Void> completed = new CompletableFuture<>();
        player.getScheduler()
                .run(
                        MittelRandomEvents.getInstance(),
                        task -> {
                            try {
                                action.accept(player);
                                completed.complete(null);
                            } catch (Throwable throwable) {
                                completed.completeExceptionally(throwable);
                            }
                        },
                        null);
        completed.join();
    }

    private static <T> void shuffle(List<T> values, EventContext context) {
        Collections.shuffle(values, context.getRandom());
    }

    private static <T> void limit(List<T> values, int amount) {
        if (amount > 0 && values.size() > amount) {
            values.subList(amount, values.size()).clear();
        }
    }
}
