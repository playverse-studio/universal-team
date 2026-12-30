package io.github.playverse.team;

import net.fabricmc.api.ModInitializer;

public final class UniversalTeamFabric implements ModInitializer {
    @Override
    public void onInitialize() {
        UniversalTeam.INSTANCE.onInitialize();
    }
}
