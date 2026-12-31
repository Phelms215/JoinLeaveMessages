package com.networkglitch.joinleavemessages.neoforge.mixin;

import com.networkglitch.joinleavemessages.JoinLeaveMessages;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

import java.util.List;

/**
 * Vanishmod sends its fake join/leave message straight to each player when someone uses /vanish. Send ours instead,
 * or nothing if those messages are turned off: a vanilla message seen only then would give the player away.
 * Skipped when Vanishmod is not installed.
 */
@Pseudo
@Mixin(targets = "redstonedubstep.mods.vanishmod.VanishingHandler", remap = false)
public abstract class VanishmodHandlerMixin {
    @Redirect(method = "sendJoinOrLeaveMessageToPlayers", require = 0, at = @At(value = "INVOKE",
            target = "Lnet/minecraft/server/level/ServerPlayer;sendSystemMessage(Lnet/minecraft/network/chat/Component;)V"))
    private static void joinleavemessages$sendOurs(ServerPlayer receiver, Component vanilla, List<ServerPlayer> players, ServerPlayer sender, boolean leaveMessage, boolean beforeStatusChange) {
        Component message = JoinLeaveMessages.vanishMessage(sender, !leaveMessage);
        if (message != null) receiver.sendSystemMessage(message);
    }
}
