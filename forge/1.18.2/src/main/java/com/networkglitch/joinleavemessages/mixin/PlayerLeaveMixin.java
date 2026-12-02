package com.networkglitch.joinleavemessages.mixin;

import com.networkglitch.common.Definitions;
import com.networkglitch.joinleavemessages.Joinleavemessages;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.TextComponent;
import net.minecraft.network.chat.TranslatableComponent;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

// NOTE: this mixin must NOT extend Player. Earlier versions did, and the
// isSpectator()/isCreative() overrides that came with it were merged into
// ServerPlayer, so every player was treated as non-spectator on the server
// (no noclip in spectator mode, spectators blocking block placement, etc.).
// See https://github.com/Phelms215/JoinLeaveMessages/issues/2
@Mixin(ServerPlayer.class)
public abstract class PlayerLeaveMixin {

    @Shadow @Final public MinecraftServer server;

    @Inject(at = @At("HEAD"), method = "disconnect")
    private void PlayerDisconnectLog(CallbackInfo info) {
        Definitions.SendMessageResponse response;
        response = Joinleavemessages.config.SendLeavingMessage(((ServerPlayer) (Object) this).getGameProfile().getName());
        if (!response.getSendMessage()) return;
        MutableComponent message;
        if (response.getTranslateKey() == null)
            message =  new TextComponent(response.getCustomMessage());
        else
            message = new TranslatableComponent(response.getTranslateKey(), new Object[]{((ServerPlayer) (Object) this).getGameProfile().getName()});

        Joinleavemessages.SendMessage(message, this.server);
    }
}
