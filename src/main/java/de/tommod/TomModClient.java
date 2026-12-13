package de.tommod;

import com.mojang.blaze3d.platform.InputConstants;
import com.mojang.brigadier.CommandDispatcher;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandManager;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.fabricmc.fabric.api.client.command.v2.FabricClientCommandSource;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.minecraft.client.KeyMapping;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import org.lwjgl.glfw.GLFW;

public class TomModClient implements ClientModInitializer {
    /** Start-Taste des Spawner-Macros, anfangs nicht belegt. */
    static KeyMapping spawnerKey;
    static final SpawnerMacro SPAWNER = new SpawnerMacro();
    private final VouchTags vouchTags = new VouchTags();
    private boolean openRequested;

    @Override
    public void onInitializeClient() {
        spawnerKey = KeyBindingHelper.registerKeyBinding(new KeyMapping(
                "key.tommod.spawner",
                InputConstants.Type.KEYSYM,
                GLFW.GLFW_KEY_UNKNOWN,
                KeyMapping.Category.register(Identifier.fromNamespaceAndPath("tommod", "main"))));

        Vouches.load();
        HudElementRegistry.addLast(Identifier.fromNamespaceAndPath("tommod", "wheel"),
                (graphics, tickCounter) -> WheelHud.render(graphics));

        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            // Erst öffnen, wenn sich der Chat nach dem Command geschlossen hat.
            if (openRequested && client.screen == null) {
                openRequested = false;
                client.setScreen(new TomMenu());
            }
            SPAWNER.tick(client, spawnerKey);
            GiveawayManager.tick(client);
            vouchTags.tick(client);
        });

        ClientCommandRegistrationCallback.EVENT.register((dispatcher, registryAccess) -> {
            registerOpen(dispatcher, "TomMod");
            registerOpen(dispatcher, "tommod");
            dispatcher.register(ClientCommandManager.literal("giveaway")
                    .then(ClientCommandManager.literal("end").executes(context -> {
                        boolean ended = GiveawayManager.end();
                        context.getSource().sendFeedback(Component.literal(
                                ended ? "§aGiveaway beendet." : "§cEs läuft gerade kein Giveaway."));
                        return 1;
                    })));
        });
    }

    private void registerOpen(CommandDispatcher<FabricClientCommandSource> dispatcher, String name) {
        dispatcher.register(ClientCommandManager.literal(name).executes(context -> {
            openRequested = true;
            return 1;
        }));
    }
}
