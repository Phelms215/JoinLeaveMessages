package com.networkglitch.joinleavemessages;

import com.networkglitch.common.Config;
import com.networkglitch.common.Definitions;
import com.networkglitch.common.Logging;
import net.minecraft.network.chat.Component;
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

    /** Should the vanilla system message with this translation key be suppressed? */
    public static boolean shouldSuppress(String translationKey) {
        return !broadcastingOwnMessage && config().BlockMessage(translationKey);
    }

    /** Called at the end of PlayerList#placeNewPlayer. {@code previousName} is the name in the profile cache before this login, or null on a first join. */
    public static void onJoin(PlayerList players, ServerPlayer player, String previousName) {
        String name = player.getDisplayName().getString();
        Definitions.SendMessageResponse response = config().SendJoinMessage(name, previousName);
        if (response.getSendMessage()) {
            Component message;
            if (response.getTranslateKey() == null) {
                message = Component.literal(response.getCustomMessage());
            } else if (Definitions.MessageKeys.PlayerRenamed.equals(response.getTranslateKey())) {
                message = Component.translatable(response.getTranslateKey(), player.getDisplayName(), previousName);
            } else {
                message = Component.translatable(response.getTranslateKey(), player.getDisplayName());
            }
            broadcast(players, message);
        }
        String privateMessage = config().SendPrivateMessage(name, previousName == null);
        if (privateMessage != null) player.sendSystemMessage(Component.literal(privateMessage));
    }

    /** Called at the start of PlayerList#remove (the player is leaving the server). */
    public static void onLeave(PlayerList players, ServerPlayer player) {
        Definitions.SendMessageResponse response = config().SendLeavingMessage(player.getDisplayName().getString());
        if (!response.getSendMessage()) return;
        Component message = response.getTranslateKey() == null
                ? Component.literal(response.getCustomMessage())
                : Component.translatable(response.getTranslateKey(), player.getDisplayName());
        broadcast(players, message);
    }

    private static void broadcast(PlayerList players, Component message) {
        broadcastingOwnMessage = true;
        try {
            // Same path vanilla uses: logs to the console and sends to every player.
            players.broadcastSystemMessage(message, false);
        } finally {
            broadcastingOwnMessage = false;
        }
    }
}
