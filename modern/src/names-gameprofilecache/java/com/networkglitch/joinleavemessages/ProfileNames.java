package com.networkglitch.joinleavemessages;

import com.mojang.authlib.GameProfile;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;

/** Minecraft 1.20.3 - 1.21.8: the user cache is MinecraftServer#getProfileCache with GameProfile entries. */
public final class ProfileNames {
    private ProfileNames() {
    }

    /** The name the server last saw for this player's UUID, or null if the player has never joined. */
    public static String cachedName(MinecraftServer server, ServerPlayer player) {
        var cache = server.getProfileCache();
        if (cache == null) return null;
        return cache.get(player.getUUID()).map(GameProfile::getName).orElse(null);
    }
}
