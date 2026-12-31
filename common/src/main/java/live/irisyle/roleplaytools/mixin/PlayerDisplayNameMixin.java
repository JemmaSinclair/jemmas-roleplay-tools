package live.irisyle.roleplaytools.mixin;

import java.util.Optional;
import live.irisyle.roleplaytools.character.CharacterProfileStore;
import live.irisyle.roleplaytools.character.ClientCharacterNameCache;
import live.irisyle.roleplaytools.config.ConfigManager;
import live.irisyle.roleplaytools.config.RoleplayToolsConfig;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.scores.PlayerTeam;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Replaces a player's displayed name (including overhead nameplates) with their chosen character
 * name when enabled in config, while preserving scoreboard team prefixes and colors.
 */
@Mixin(Player.class)
public abstract class PlayerDisplayNameMixin {

    @Inject(method = "getDisplayName", at = @At("RETURN"), cancellable = true)
    private void roleplaytools$useCharacterDisplayName(CallbackInfoReturnable<Component> cir) {
        Player self = (Player) (Object) this;
        Optional<String> characterName = resolveCharacterName(self);
        if (characterName.isPresent()) {
            Component formatted =
                    PlayerTeam.formatNameForTeam(
                            self.getTeam(), Component.literal(characterName.get()));
            cir.setReturnValue(formatted);
        }
    }

    private static Optional<String> resolveCharacterName(Player player) {
        if (player.level().isClientSide()) {
            if (!ClientCharacterNameCache.isShowAboveHead()) {
                return Optional.empty();
            }
            return ClientCharacterNameCache.getName(player.getUUID());
        }

        RoleplayToolsConfig.CharacterConfig cfg = ConfigManager.get().character;
        if (!cfg.enabled || !cfg.showAboveHead) {
            return Optional.empty();
        }

        MinecraftServer server = player.getServer();
        if (!live.irisyle.roleplaytools.RoleplayEnvironment.isMultiplayerActive(server)) {
            return Optional.empty();
        }
        return CharacterProfileStore.get(server).getCharacterName(player.getUUID());
    }
}
