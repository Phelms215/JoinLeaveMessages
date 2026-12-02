package com.networkglitch.joinleavemessages.fabric;

import com.networkglitch.joinleavemessages.JoinLeaveMessages;
import net.fabricmc.api.DedicatedServerModInitializer;
import net.fabricmc.loader.api.FabricLoader;

public class JoinLeaveMessagesFabric implements DedicatedServerModInitializer {
    @Override
    public void onInitializeServer() {
        JoinLeaveMessages.init(FabricLoader.getInstance().getConfigDir());
    }
}
