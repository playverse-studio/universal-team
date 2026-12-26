package io.github.playverse.team.client

import io.github.playverse.team.TeamSyncPayload
import net.fabricmc.api.ClientModInitializer
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking
import net.minecraft.network.chat.Component
import java.util.UUID

internal object ClientTeams : ClientModInitializer {

    private var tabEnabled = false
    private var teams: Map<UUID, TeamSyncPayload.Entry> = emptyMap()

    override fun onInitializeClient() {
        ClientPlayNetworking.registerGlobalReceiver(TeamSyncPayload.TYPE) { payload, _ ->
            tabEnabled = payload.tabEnabled
            teams = payload.entries.associateBy { it.player }
        }
        ClientPlayConnectionEvents.DISCONNECT.register { _, client ->
            client.execute {
                tabEnabled = false
                teams = emptyMap()
            }
        }
    }

    @JvmStatic
    fun tabPrefix(player: UUID): Component? {
        val team = teams[player]?.takeIf { tabEnabled && it.symbol.isNotEmpty() } ?: return null
        return Component.literal("${team.symbol} ").withStyle(team.color)
    }
}
