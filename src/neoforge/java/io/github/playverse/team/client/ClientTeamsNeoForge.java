package io.github.playverse.team.client;

import net.neoforged.fml.common.Mod;

@Mod(value = "universal_team", dist = net.neoforged.api.distmarker.Dist.CLIENT)
public final class ClientTeamsNeoForge {
    public ClientTeamsNeoForge(net.neoforged.bus.api.IEventBus bus) {
        io.github.playverse.team.neoforge.ClientHooks.INSTANCE.setBus(bus);
        ClientTeams.INSTANCE.onInitializeClient();
    }
}
