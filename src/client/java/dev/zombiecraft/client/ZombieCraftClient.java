package dev.zombiecraft.client;

import dev.zombiecraft.Kind;
import dev.zombiecraft.ModEntities;
import dev.zombiecraft.ReloadPayload;
import dev.zombiecraft.TurretMenu;
import dev.zombiecraft.UpgradeMenu;
import net.minecraft.client.gui.screens.MenuScreens;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.rendering.v1.EntityModelLayerRegistry;
import net.minecraft.client.renderer.entity.EntityRenderers;
import net.minecraft.client.renderer.entity.ThrownItemRenderer;

public class ZombieCraftClient implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        for (Kind kind : Kind.values()) {
            EntityModelLayerRegistry.registerModelLayer(HorrorModel.layer(kind),
                    () -> kind.boss ? BossModel.create(kind) : HorrorModel.create(kind));
            EntityRenderers.register(ModEntities.TYPES.get(kind), context -> new HorrorRenderer(context, kind));
        }
        EntityRenderers.register(ModEntities.GRENADE, ThrownItemRenderer::new);
        EntityModelLayerRegistry.registerModelLayer(TurretModel.LAYER, TurretModel::create);
        EntityRenderers.register(ModEntities.TURRET, TurretRenderer::new);
        MenuScreens.register(TurretMenu.TYPE, TurretScreen::new);
        MenuScreens.register(UpgradeMenu.TYPE, UpgradeScreen::new);
        EntityModelLayerRegistry.registerModelLayer(TankModel.LAYER, TankModel::create);
        EntityRenderers.register(ModEntities.TANK, TankRenderer::new);
        EntityRenderers.register(ModEntities.AMPHIBIOUS_TANK, TankRenderer::new);
        MenuScreens.register(dev.zombiecraft.TankMenu.TYPE, TankScreen::new);
        TankControls.init();
        GunControls.init();
        RecipePanel.init();
        SwordAnim.init();
        LanguageScreen.register();
        ScopeOverlay.init();
        BloodMoon.init();
        DayHud.init();
        ClientPlayNetworking.registerGlobalReceiver(ReloadPayload.TYPE,
                (payload, context) -> GunAnim.reload(context.player().getMainHandItem(), payload.ticks()));
    }
}
