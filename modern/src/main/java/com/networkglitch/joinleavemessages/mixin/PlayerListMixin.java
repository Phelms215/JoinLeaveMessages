package com.networkglitch.joinleavemessages.mixin;

import com.networkglitch.common.Logging;
import com.networkglitch.joinleavemessages.JoinLeaveMessages;
import com.networkglitch.joinleavemessages.ProfileNames;
import net.minecraft.network.Connection;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.CommonListenerCookie;
import net.minecraft.server.players.PlayerList;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Only hooks PlayerList; it never touches the player entity, so game modes,
 * spectator noclip etc. are left alone (see issue #2 for what went wrong before).
 */
@Mixin(PlayerList.class)
public abstract class PlayerListMixin {
    @Shadow
    @Final
    private MinecraftServer server;

    /** Name stored in the profile cache before this login (null = first join). Reset on every join. */
    @Unique
    private String joinleavemessages$previousName;

    @Inject(method = "placeNewPlayer", at = @At("HEAD"))
    private void joinleavemessages$beforeJoin(Connection connection, ServerPlayer player, CommonListenerCookie cookie, CallbackInfo ci) {
        joinleavemessages$previousName = null;
        try {
            joinleavemessages$previousName = ProfileNames.cachedName(server, player);
        } catch (Exception e) {
            Logging.MixinException(e);
        }
    }

    @Inject(method = "placeNewPlayer", at = @At("TAIL"))
    private void joinleavemessages$afterJoin(Connection connection, ServerPlayer player, CommonListenerCookie cookie, CallbackInfo ci) {
        try {
            JoinLeaveMessages.onJoin((PlayerList) (Object) this, player, joinleavemessages$previousName);
        } catch (Exception e) {
            Logging.MixinException(e);
        } finally {
            joinleavemessages$previousName = null;
        }
    }

    @Inject(method = "remove", at = @At("HEAD"))
    private void joinleavemessages$onLeave(ServerPlayer player, CallbackInfo ci) {
        try {
            JoinLeaveMessages.onLeave((PlayerList) (Object) this, player);
        } catch (Exception e) {
            Logging.MixinException(e);
        }
    }

    @Inject(method = "broadcastSystemMessage(Lnet/minecraft/network/chat/Component;Z)V", at = @At("HEAD"), cancellable = true)
    private void joinleavemessages$filterVanilla(Component message, boolean overlay, CallbackInfo ci) {
        if (message.getContents() instanceof TranslatableContents translatable
                && JoinLeaveMessages.shouldSuppress(translatable.getKey())) {
            Logging.debug("Suppressing a vanilla join/leave message");
            ci.cancel();
        }
    }
}
