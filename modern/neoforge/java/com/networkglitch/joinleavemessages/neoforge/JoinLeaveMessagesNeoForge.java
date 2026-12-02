package com.networkglitch.joinleavemessages.neoforge;

import com.networkglitch.joinleavemessages.JoinLeaveMessages;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.loading.FMLPaths;

// Server-side only, like the Fabric build: clients do not need it.
@Mod(value = JoinLeaveMessages.MOD_ID, dist = Dist.DEDICATED_SERVER)
public class JoinLeaveMessagesNeoForge {
    public JoinLeaveMessagesNeoForge() {
        JoinLeaveMessages.init(FMLPaths.CONFIGDIR.get());
    }
}
