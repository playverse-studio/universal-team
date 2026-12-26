package io.github.playverse.team

import io.github.playverse.team.api.Teams
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking
import net.minecraft.ChatFormatting
import net.minecraft.core.UUIDUtil
import net.minecraft.network.RegistryFriendlyByteBuf
import net.minecraft.network.codec.ByteBufCodecs
import net.minecraft.network.codec.StreamCodec
import net.minecraft.network.protocol.common.custom.CustomPacketPayload
import net.minecraft.resources.ResourceLocation
import net.minecraft.server.MinecraftServer
import java.util.UUID

data class TeamSyncPayload(val tabEnabled: Boolean, val entries: List<Entry>) : CustomPacketPayload {

    data class Entry(val player: UUID, val color: ChatFormatting, val symbol: String)

    override fun type(): CustomPacketPayload.Type<TeamSyncPayload> = TYPE

    companion object {
        val TYPE = CustomPacketPayload.Type<TeamSyncPayload>(ResourceLocation.fromNamespaceAndPath(UniversalTeam.MOD_ID, "sync_teams"))

        private val COLOR_CODEC: StreamCodec<RegistryFriendlyByteBuf, ChatFormatting> =
            StreamCodec.of({ buf, color -> buf.writeEnum(color) }, { buf -> buf.readEnum(ChatFormatting::class.java) })

        private val ENTRY_CODEC: StreamCodec<RegistryFriendlyByteBuf, Entry> = StreamCodec.composite(
            UUIDUtil.STREAM_CODEC, Entry::player,
            COLOR_CODEC, Entry::color,
            ByteBufCodecs.STRING_UTF8, Entry::symbol,
            ::Entry
        )

        val CODEC: StreamCodec<RegistryFriendlyByteBuf, TeamSyncPayload> = StreamCodec.composite(
            ByteBufCodecs.BOOL, TeamSyncPayload::tabEnabled,
            ENTRY_CODEC.apply(ByteBufCodecs.list()), TeamSyncPayload::entries,
            ::TeamSyncPayload
        )
    }
}

internal object TeamSync {

    fun register() {
        PayloadTypeRegistry.playS2C().register(TeamSyncPayload.TYPE, TeamSyncPayload.CODEC)
    }

    fun broadcast(server: MinecraftServer) {
        val players = server.playerList.players
        val payload = TeamSyncPayload(
            Teams.isTabEnabled,
            players.mapNotNull { player ->
                Teams.of(player)?.let { TeamSyncPayload.Entry(player.uuid, it.color, it.symbol) }
            }
        )
        for (player in players) {
            if (ServerPlayNetworking.canSend(player, TeamSyncPayload.TYPE)) ServerPlayNetworking.send(player, payload)
        }
    }
}
