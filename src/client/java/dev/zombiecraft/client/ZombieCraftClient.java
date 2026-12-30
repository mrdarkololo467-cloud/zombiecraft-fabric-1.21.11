package dev.zombiecraft.client;

import dev.zombiecraft.Kind;
import dev.zombiecraft.ModEntities;
import dev.zombiecraft.ReloadPayload;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.rendering.v1.EntityModelLayerRegistry;
import net.minecraft.client.renderer.entity.EntityRenderers;
import net.minecraft.client.renderer.entity.ThrownItemRenderer;

public class ZombieCraftClient implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        for (Kind kind : Kind.values()) {
            EntityModelLayerRegistry.registerModelLayer(HorrorModel.layer(kind), () -> HorrorModel.create(kind));
            EntityRenderers.register(ModEntities.TYPES.get(kind), context -> new HorrorRenderer(context, kind));
        }
        EntityRenderers.register(ModEntities.GRENADE, ThrownItemRenderer::new);
        GunControls.init();
        ScopeOverlay.init();
        ClientPlayNetworking.registerGlobalReceiver(ReloadPayload.TYPE,
                (payload, context) -> GunAnim.reload(context.player().getMainHandItem(), payload.ticks()));
    }
}
