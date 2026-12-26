package io.github.playverse.team.mixin.client;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.mojang.authlib.GameProfile;
import io.github.playverse.team.client.ClientTeams;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.network.chat.Component;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(value = PlayerInfo.class, priority = 1100)
public class PlayerInfoMixin {
	@Shadow
	@Final
	private GameProfile profile;

	@ModifyReturnValue(method = "getTabListDisplayName", at = @At("RETURN"))
	private Component universalTeam$addTeamSymbol(Component original) {
		Component prefix = ClientTeams.tabPrefix(this.profile.getId());
		if (prefix == null) {
			return original;
		}
		return Component.empty()
				.append(prefix)
				.append(original != null ? original : Component.literal(this.profile.getName()));
	}
}
