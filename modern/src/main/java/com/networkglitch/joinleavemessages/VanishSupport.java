package com.networkglitch.joinleavemessages;

import com.networkglitch.common.Logging;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.players.PlayerList;

import java.lang.reflect.Method;
import java.lang.reflect.Proxy;

/**
 * Keeps vanished players out of the join/leave messages (issue #8). Neither mod is a dependency, so both are
 * reached by reflection, and nothing here does anything when they are not installed.
 * <ul>
 *   <li>Vanish (Fabric, DrexHD): {@code me.drex.vanish.api}</li>
 *   <li>Vanishmod (NeoForge, RedstoneDubstep): {@code VanishUtil}, plus {@code VanishmodHandlerMixin} for /vanish</li>
 * </ul>
 */
final class VanishSupport {
    private static Method vanishIsVanished;       // Vanish: isVanished(Entity)
    private static Method vanishmodIsVanishedFor; // Vanishmod: isVanished(Player, Entity observer)
    private static boolean loaded;

    private VanishSupport() {
    }

    /**
     * Looks the vanish mods up once. Called when a player starts joining, so every mod has been initialised by
     * then: Vanish uses the message of the last listener registered, and its own is registered at startup.
     */
    static void load() {
        if (loaded) return;
        loaded = true;
        try {
            Class<?> api = Class.forName("me.drex.vanish.api.VanishAPI");
            Method isVanished = method(api, "isVanished", ServerPlayer.class);
            replaceVanishMessage("VANISH_MESSAGE_EVENT", "VanishMessageEvent", false);
            replaceVanishMessage("UN_VANISH_MESSAGE_EVENT", "UnVanishMessageEvent", true);
            vanishIsVanished = isVanished;
            Logging.info("Vanish found, hiding join/leave messages of vanished players");
        } catch (ClassNotFoundException notInstalled) {
            // Vanish is not installed
        } catch (ReflectiveOperationException | LinkageError e) {
            Logging.error("This version of Vanish is not supported: " + e);
        }
        try {
            Class<?> util = Class.forName("redstonedubstep.mods.vanishmod.VanishUtil");
            vanishmodIsVanishedFor = method(util, "isVanished", ServerPlayer.class, ServerPlayer.class);
            Logging.info("Vanishmod found, hiding join/leave messages of vanished players");
        } catch (ClassNotFoundException notInstalled) {
            // Vanishmod is not installed
        } catch (ReflectiveOperationException | LinkageError e) {
            Logging.error("This version of Vanishmod is not supported: " + e);
        }
    }

    /**
     * If the player is vanished, makes sure only those who may see them are told.
     *
     * @return false if the player is not vanished, and the message should go to everyone
     */
    static boolean sendIfVanished(PlayerList players, ServerPlayer player, Component message) {
        try {
            // Vanish already tells those who may see them, with its own "(hidden)" message.
            if (vanishIsVanished != null && (boolean) vanishIsVanished.invoke(null, player)) return true;
            if (vanishmodIsVanishedFor != null && (boolean) vanishmodIsVanishedFor.invoke(null, player, null)) {
                for (ServerPlayer observer : players.getPlayers()) {
                    if (!(boolean) vanishmodIsVanishedFor.invoke(null, player, observer)) observer.sendSystemMessage(message);
                }
                return true;
            }
        } catch (ReflectiveOperationException e) {
            Logging.error("Unable to ask the vanish mod about a player: " + e);
        }
        return false;
    }

    /** Has Vanish send our message, instead of the vanilla one, when a player vanishes or comes back. */
    private static void replaceVanishMessage(String eventField, String listenerName, boolean joined) throws ReflectiveOperationException {
        Class<?> events = Class.forName("me.drex.vanish.api.VanishEvents");
        Class<?> listenerType = Class.forName("me.drex.vanish.api.VanishEvents$" + listenerName);
        Object listener = Proxy.newProxyInstance(listenerType.getClassLoader(), new Class<?>[]{listenerType}, (proxy, method, args) -> {
            if (method.getDeclaringClass() == Object.class) {
                return switch (method.getName()) {
                    case "equals" -> proxy == args[0];
                    case "hashCode" -> System.identityHashCode(proxy);
                    default -> listenerName;
                };
            }
            return JoinLeaveMessages.vanishToggleMessage((ServerPlayer) args[0], joined);
        });
        Class.forName("net.fabricmc.fabric.api.event.Event").getMethod("register", Object.class)
                .invoke(events.getField(eventField).get(null), listener);
    }

    /** The public static method with this name that takes these arguments. */
    private static Method method(Class<?> owner, String name, Class<?>... arguments) throws NoSuchMethodException {
        for (Method method : owner.getMethods()) {
            Class<?>[] parameters = method.getParameterTypes();
            if (!method.getName().equals(name) || parameters.length != arguments.length) continue;
            boolean fits = true;
            for (int i = 0; i < parameters.length; i++) fits &= parameters[i].isAssignableFrom(arguments[i]);
            if (fits) return method;
        }
        throw new NoSuchMethodException(owner.getName() + "." + name);
    }
}
