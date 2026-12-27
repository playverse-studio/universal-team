package io.github.playverse.team

import com.mojang.brigadier.CommandDispatcher
import io.github.playverse.nickname.api.Nicknames
import io.github.playverse.team.api.Team
import io.github.playverse.team.api.Teams
import it.unimi.dsi.fastutil.objects.ObjectOpenHashSet
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents
import net.fabricmc.fabric.api.message.v1.ServerMessageEvents
import net.minecraft.ChatFormatting
import net.minecraft.commands.CommandSourceStack
import net.minecraft.commands.Commands
import net.minecraft.network.chat.Component
import net.minecraft.network.chat.PlayerChatMessage
import net.minecraft.server.level.ServerPlayer
import java.util.UUID

internal object TeamChat {

    private val enabledPlayers = ObjectOpenHashSet<UUID>()

    fun register() {
        ServerLifecycleEvents.SERVER_STOPPED.register { enabledPlayers.clear() }

        ServerMessageEvents.ALLOW_CHAT_MESSAGE.register { message, sender, _ ->
            if (sender.uuid !in enabledPlayers) {
                if (!TeamConfig.formatsGlobalChat) return@register true
                sender.server.playerList.broadcastSystemMessage(format(null, sender, message), false)
                return@register false
            }

            val team = Teams.of(sender)
            if (team == null) { // Player's team isn't exist, then ignore message to keep secret
                enabledPlayers.remove(sender.uuid)
                sender.sendSystemMessage(
                    Component.literal("팀이 없어 전체 채팅으로 전환되었습니다. 메시지는 전송되지 않았습니다.")
                        .withStyle(ChatFormatting.YELLOW)
                )
                return@register false
            }

            team.broadcast(sender.server, format(team, sender, message))
            false
        }
    }

    private fun format(team: Team?, sender: ServerPlayer, message: PlayerChatMessage): Component =
        Component.empty()
            .append(team?.tag()?.append(" ") ?: globalTag())
            .append(Nicknames.displayNameOf(sender))
            .append(": ")
            .append(message.decoratedContent())

    private fun globalTag() = TeamConfig.globalTag.let { if (it.isBlank()) Component.empty() else Component.literal("$it ").withStyle(ChatFormatting.GRAY) }

    fun registerCommands(dispatcher: CommandDispatcher<CommandSourceStack>) {
        dispatcher.register(Commands.literal("tc").executes { context ->
            val player = context.source.playerOrException
            if (Teams.of(player) == null) {
                context.source.sendFailure(Component.literal("팀에 가입해야 팀 채팅을 사용할 수 있습니다."))
                return@executes 0
            }
            enabledPlayers.add(player.uuid)
            context.source.sendSuccess({ Component.literal("채팅 모드: 팀 채팅").withStyle(ChatFormatting.GREEN) }, false)
            1
        })
        dispatcher.register(Commands.literal("gc").executes { context ->
            enabledPlayers.remove(context.source.playerOrException.uuid)
            context.source.sendSuccess({ Component.literal("채팅 모드: 전체 채팅").withStyle(ChatFormatting.GREEN) }, false)
            1
        })
    }
}
