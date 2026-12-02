package com.networkglitch.joinleavemessages;

import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.players.NameAndId;

/** Minecraft 1.21.9+ (including 26.x): the user cache is Services#nameToIdCache with NameAndId entries. */
public final class ProfileNames {
    private ProfileNames() {
    }

    /** The name the server last saw for this player's UUID, or null if the player has never joined. */
    public static String cachedName(MinecraftServer server, ServerPlayer player) {
        var cache = server.services().nameToIdCache();
        if (cache == null) return null;
        return cache.get(player.getUUID()).map(NameAndId::name).orElse(null);
    }
}
