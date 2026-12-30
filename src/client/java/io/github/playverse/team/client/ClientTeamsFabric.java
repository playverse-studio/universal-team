package io.github.playverse.team.client;

import net.fabricmc.api.ClientModInitializer;

public final class ClientTeamsFabric implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        ClientTeams.INSTANCE.onInitializeClient();
    }
}
