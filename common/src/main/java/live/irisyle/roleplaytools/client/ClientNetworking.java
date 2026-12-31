package live.irisyle.roleplaytools.client;

import dev.architectury.event.events.client.ClientPlayerEvent;
import dev.architectury.networking.NetworkManager;
import live.irisyle.roleplaytools.character.ClientAnonymousState;
import live.irisyle.roleplaytools.character.ClientCharacterNameCache;
import live.irisyle.roleplaytools.client.config.ConfigScreenFactory;
import live.irisyle.roleplaytools.client.onboarding.CharacterOnboardingScreen;
import live.irisyle.roleplaytools.network.AnonymousStateSyncPayload;
import live.irisyle.roleplaytools.network.CharacterNameSyncPayload;
import live.irisyle.roleplaytools.network.OpenConfigScreenPayload;
import live.irisyle.roleplaytools.network.ShowOnboardingPopupPayload;
import net.minecraft.client.Minecraft;

/**
 * Client-only network receivers and disconnect cleanup.
 *
 * <p>Isolated in its own client package so dedicated servers never load {@link Minecraft} or {@link
 * net.minecraft.client.gui.screens.Screen} classes.
 */
public final class ClientNetworking {

    private ClientNetworking() {
        // Utility class
    }

    /** Registers all S2C payload receivers on the physical client. */
    public static void register() {
        NetworkManager.registerReceiver(
                NetworkManager.Side.S2C,
                CharacterNameSyncPayload.TYPE,
                CharacterNameSyncPayload.STREAM_CODEC,
                (payload, context) ->
                        context.queue(
                                () ->
                                        ClientCharacterNameCache.applyUpdate(
                                                payload.clearExisting(),
                                                payload.showAboveHead(),
                                                payload.names())));

        NetworkManager.registerReceiver(
                NetworkManager.Side.S2C,
                AnonymousStateSyncPayload.TYPE,
                AnonymousStateSyncPayload.STREAM_CODEC,
                (payload, context) ->
                        context.queue(() -> ClientAnonymousState.applySync(payload)));

        NetworkManager.registerReceiver(
                NetworkManager.Side.S2C,
                ShowOnboardingPopupPayload.TYPE,
                ShowOnboardingPopupPayload.STREAM_CODEC,
                (payload, context) ->
                        context.queue(
                                () -> {
                                    Minecraft mc = Minecraft.getInstance();
                                    if (payload.closePopup()) {
                                        if (mc.screen instanceof CharacterOnboardingScreen) {
                                            mc.setScreen(null);
                                        }
                                    } else {
                                        mc.setScreen(new CharacterOnboardingScreen(payload));
                                    }
                                }));

        NetworkManager.registerReceiver(
                NetworkManager.Side.S2C,
                OpenConfigScreenPayload.TYPE,
                OpenConfigScreenPayload.STREAM_CODEC,
                (payload, context) ->
                        context.queue(
                                () -> {
                                    Minecraft mc = Minecraft.getInstance();
                                    net.minecraft.client.gui.screens.Screen parent =
                                            mc.screen
                                                            instanceof
                                                            live.irisyle.roleplaytools.client.config
                                                                    .RoleplayConfigScreen
                                                                    existing
                                                    ? existing.getParentScreen()
                                                    : mc.screen;
                                    mc.setScreen(
                                            ConfigScreenFactory.createRemote(
                                                    parent, payload.configJson()));
                                }));

        ClientPlayerEvent.CLIENT_PLAYER_JOIN.register(
                player -> ClientAnonymousState.setLocalPlayerId(player.getUUID()));
        ClientPlayerEvent.CLIENT_PLAYER_QUIT.register(
                player -> {
                    ClientCharacterNameCache.clear();
                    ClientAnonymousState.clear();
                });
    }
}
