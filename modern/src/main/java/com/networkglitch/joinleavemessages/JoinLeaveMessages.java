package com.networkglitch.joinleavemessages;

import com.networkglitch.common.Config;
import com.networkglitch.common.Definitions;
import com.networkglitch.common.Logging;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.players.PlayerList;

import java.nio.file.Path;

/**
 * Loader-independent logic shared by the Fabric and NeoForge builds (Mojang names).
 * The loader entry point calls {@link #init(Path)}; the mixins in {@code mixin/} call the rest.
 */
public final class JoinLeaveMessages {
    public static final String MOD_ID = "joinleavemessages";

    private static Config config;
    /** True while we broadcast our own message, so the vanilla-message filter lets it through. */
    private static boolean broadcastingOwnMessage;
    /** The message last given to Vanish for a player who vanished or came back, and whether it is to be sent. */
    private static Component vanishToggleMessage;
    private static boolean vanishToggleMessageEnabled;

    private JoinLeaveMessages() {
    }

    public static void init(Path configDir) {
        config = new Config(configDir);
        Logging.EnabledMessage();
    }

    public static Config config() {
        if (config == null) config = new Config(); // falls back to ./config/
        return config;
    }

    /** Should this system message be suppressed (a vanilla join/leave message, or one a vanish mod sends when we send none)? */
    public static boolean shouldSuppress(Component message) {
        if (message == vanishToggleMessage) return !vanishToggleMessageEnabled;
        return !broadcastingOwnMessage
                && message.getContents() instanceof TranslatableContents translatable
                && config().BlockMessage(translatable.getKey());
    }

    /** Called at the start of PlayerList#placeNewPlayer. */
    public static void beforeJoin() {
        VanishSupport.load();
    }

    /** Called at the end of PlayerList#placeNewPlayer. {@code previousName} is the name in the profile cache before this login, or null on a first join. */
    public static void onJoin(PlayerList players, ServerPlayer player, String previousName) {
        String name = player.getDisplayName().getString();
        Component message = joinMessage(player, previousName);
        if (message != null) broadcast(players, player, message);
        String privateMessage = config().SendPrivateMessage(name, previousName == null);
        if (privateMessage != null) player.sendSystemMessage(Component.literal(privateMessage));
    }

    /** Called at the start of PlayerList#remove (the player is leaving the server). */
    public static void onLeave(PlayerList players, ServerPlayer player) {
        Component message = leaveMessage(player);
        if (message != null) broadcast(players, player, message);
    }

    /**
     * The message a vanish mod should send when an online player vanishes ({@code joined} false) or comes back
     * (true): the same one as for a real leave or join, or null if those are turned off.
     */
    public static Component vanishMessage(ServerPlayer player, boolean joined) {
        return joined ? joinMessage(player, player.getDisplayName().getString()) : leaveMessage(player);
    }

    /** Like {@link #vanishMessage} for Vanish, which needs a message even when it is not to be sent: {@link #shouldSuppress} drops it then. */
    static Component vanishToggleMessage(ServerPlayer player, boolean joined) {
        Component message = vanishMessage(player, joined);
        vanishToggleMessageEnabled = message != null;
        vanishToggleMessage = message != null ? message : Component.literal("");
        return vanishToggleMessage;
    }

    /** null if this message is turned off. */
    private static Component joinMessage(ServerPlayer player, String previousName) {
        Definitions.SendMessageResponse response = config().SendJoinMessage(player.getDisplayName().getString(), previousName);
        if (!response.getSendMessage()) return null;
        if (response.getTranslateKey() == null) return Component.literal(response.getCustomMessage());
        if (Definitions.MessageKeys.PlayerRenamed.equals(response.getTranslateKey()))
            return Component.translatable(response.getTranslateKey(), player.getDisplayName(), previousName);
        return Component.translatable(response.getTranslateKey(), player.getDisplayName());
    }

    /** null if this message is turned off. */
    private static Component leaveMessage(ServerPlayer player) {
        Definitions.SendMessageResponse response = config().SendLeavingMessage(player.getDisplayName().getString());
        if (!response.getSendMessage()) return null;
        return response.getTranslateKey() == null
                ? Component.literal(response.getCustomMessage())
                : Component.translatable(response.getTranslateKey(), player.getDisplayName());
    }

    private static void broadcast(PlayerList players, ServerPlayer player, Component message) {
        if (VanishSupport.sendIfVanished(players, player, message)) return;
        broadcastingOwnMessage = true;
        try {
            // Same path vanilla uses: logs to the console and sends to every player.
            players.broadcastSystemMessage(message, false);
        } finally {
            broadcastingOwnMessage = false;
        }
    }
}
