package dev.zombiecraft.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import dev.zombiecraft.GunItem;
import dev.zombiecraft.GunViews;
import dev.zombiecraft.ZombieCraft;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import java.util.HashMap;
import java.util.Map;

/** First person gun animation: smooth aiming, recoil, magazine reload and muzzle flash. */
public final class GunAnim {
    private static final Map<String, ItemStack> PARTS = new HashMap<>();
    private static int ticks;
    private static int shotAt = -100;
    private static float strength;
    private static int reloadAt = -1000;
    private static int reloadLength;
    private static String reloadGun = "";
    private static float aim;
    private static float aimBefore;

    /** Draws one model of this mod; implemented by the hand renderer mixin. */
    public interface Painter {
        void paint(ItemStack stack, int light);
    }

    public static String name(ItemStack stack) {
        return BuiltInRegistries.ITEM.getKey(stack.getItem()).getPath();
    }

    public static void shot(float recoil) {
        shotAt = ticks + 1;
        strength = Math.min(1.6f, 0.45f + recoil * 0.16f);
    }

    public static void reload(ItemStack held, int length) {
        reloadAt = ticks;
        reloadLength = length;
        reloadGun = name(held);
    }

    public static boolean reloading() {
        return ticks - reloadAt < reloadLength;
    }

    /** True while the player is aiming down the sights. */
    public static boolean aiming() {
        LocalPlayer player = Minecraft.getInstance().player;
        return player != null && !reloading() && player.isUsingItem() && player.getUseItem().getItem() instanceof GunItem;
    }

    public static boolean scoped() {
        Minecraft client = Minecraft.getInstance();
        return aiming() && aim > 0.8f && client.options.getCameraType().isFirstPerson()
                && name(client.player.getUseItem()).equals("sniper");
    }

    public static void tick(LocalPlayer player) {
        ticks++;
        aimBefore = aim;
        aim = aiming() ? Math.min(1f, aim + 0.25f) : Math.max(0f, aim - 0.25f);
        if (reloading() && !name(player.getMainHandItem()).equals(reloadGun)) reloadAt = -1000;
    }

    private static ItemStack part(String model) {
        return PARTS.computeIfAbsent(model, m -> {
            ItemStack stack = new ItemStack(Items.STICK);
            stack.set(DataComponents.ITEM_MODEL, ZombieCraft.id(m));
            return stack;
        });
    }

    private static float smooth(float x) {
        x = Math.max(0f, Math.min(1f, x));
        return x * x * (3f - 2f * x);
    }

    private static float lerp(float t, float a, float b) {
        return a + (b - a) * t;
    }

    /** A short bump of height 1 centred on {@code at}. */
    private static float bump(float p, float at, float width) {
        float d = Math.abs(p - at) / width;
        return d >= 1f ? 0f : smooth(1f - d);
    }

    public static void render(ItemStack held, LocalPlayer player, float partial, float equip, PoseStack pose, int light, Painter painter) {
        String gun = name(held);
        GunViews.View view = GunViews.ALL.get(gun);
        if (view == null || scoped()) return;
        float time = ticks + partial;
        float a = smooth(lerp(partial, aimBefore, aim));
        float side = player.getMainArm() == HumanoidArm.RIGHT ? 1f : -1f;
        float since = time - shotAt;
        if (since < 0 && since > -1.5f) since = 0f;
        float kick = since >= 0 ? strength * (float) Math.exp(-since / 1.7f) : 0f;

        float p = -1f;
        if (time - reloadAt < reloadLength && gun.equals(reloadGun)) p = Math.max(0f, (time - reloadAt) / reloadLength);
        float tilt = p < 0 ? 0f : smooth(p / 0.15f) * smooth((1f - p) / 0.14f);
        float jerk = p < 0 ? 0f : bump(p, 0.76f, 0.05f) * 0.6f + bump(p, 0.90f, 0.06f);

        float x = lerp(a, 0.56f - 0.5f / 16f, 0.56f - 8.96f / 16f);
        float y = lerp(a, -0.52f + view.hipY() / 16f, -0.52f + view.aimY() / 16f) - equip * 0.6f;
        float z = lerp(a, -0.72f - 1f / 16f, -0.72f + view.aimZ() / 16f);
        y += (float) Math.sin(time * 0.09f) * 0.005f * (1f - a) + kick * 0.018f * (1f - a) + tilt * 0.13f;
        x += (float) Math.sin(since * 3.1f) * kick * 0.012f - tilt * 0.17f;
        z += kick * 0.13f + jerk * 0.07f - tilt * 0.06f;

        pose.pushPose();
        pose.translate(side * x, y, z);
        pose.mulPose(Axis.YP.rotationDegrees(side * 4f * (1f - a)));
        // rotate around the grip so the muzzle climbs
        float pivot = (view.gripZ() - 8f) / 16f * view.scale();
        pose.translate(0f, -0.1f, pivot);
        pose.mulPose(Axis.XP.rotationDegrees(kick * 8f * (1f - 0.65f * a) + tilt * 22f - jerk * 5f));
        pose.mulPose(Axis.ZP.rotationDegrees(side * (-tilt * 42f + (float) Math.sin(since * 2.3f) * kick * 2.5f)));
        pose.translate(0f, 0.1f, -pivot);

        pose.pushPose();
        pose.scale(view.scale(), view.scale(), view.scale());
        painter.paint(part("fp_" + gun + "_body"), light);
        pose.popPose();

        magazine(gun, view, p, pose, light, painter);

        if (since >= 0 && since < 1.8f && !gun.equals("silenced_pistol")) {
            float s = view.scale() / 16f;
            float size = gun.equals("minigun") ? 1.4f : gun.equals("shotgun") || gun.equals("rpg") || gun.equals("sniper") ? 1.15f : 0.85f;
            pose.pushPose();
            pose.translate(0f, (view.muzzleY() - 8f) * s, (view.muzzleZ() - 9f) * s);
            pose.mulPose(Axis.ZP.rotationDegrees((shotAt * 137) % 360));
            float flicker = size * (1f - since * 0.2f) * (1f - 0.45f * a);
            pose.scale(flicker, flicker, flicker);
            painter.paint(part("muzzle_flash"), 0xF000F0);
            pose.popPose();
        }
        pose.popPose();
    }

    /** The magazine and the support hand move together. */
    private static void magazine(String gun, GunViews.View view, float p, PoseStack pose, int light, Painter painter) {
        float down = 0f;
        float forward = 0f;
        boolean showMag = view.style() == 0 || view.style() == 2;
        boolean showLeft = view.twoHands();
        if (p >= 0) {
            showLeft = view.twoHands() || (p > 0.08f && p < 0.92f);
            if (view.style() == 0) {
                down = smooth((p - 0.15f) / 0.2f) - smooth((p - 0.52f) / 0.22f) - bump(p, 0.77f, 0.04f) * 0.06f;
            } else if (view.style() == 1) {
                int rounds = gun.equals("shotgun") ? 4 : 1;
                if (p > 0.18f && p < 0.80f) {
                    float cycle = (p - 0.18f) / 0.62f * rounds % 1f;
                    down = rounds == 1 ? 1f - smooth((cycle - 0.25f) / 0.35f) + smooth((cycle - 0.75f) / 0.25f) : 1f - (float) Math.sin(cycle * Math.PI);
                    down *= 0.6f;
                    showMag = true;
                }
            } else {
                showMag = p > 0.25f;
                down = 1f - smooth((p - 0.25f) / 0.4f);
                forward = down;
                if (p <= 0.25f) down = 1f;
            }
        }
        pose.pushPose();
        pose.translate(0f, -down * 0.55f, -forward * 0.35f);
        pose.scale(view.scale(), view.scale(), view.scale());
        if (showMag) painter.paint(part("fp_" + gun + "_mag"), light);
        if (showLeft) painter.paint(part("fp_" + gun + "_left"), light);
        pose.popPose();
    }
}
