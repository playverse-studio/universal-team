package io.github.playverse.team;

import net.neoforged.fml.common.Mod;

@Mod("universal_team")
public final class UniversalTeamNeoForge {
    public UniversalTeamNeoForge(net.neoforged.bus.api.IEventBus bus) {
        io.github.playverse.team.neoforge.Network.bind(bus);
        UniversalTeam.INSTANCE.onInitialize();
    }
}
