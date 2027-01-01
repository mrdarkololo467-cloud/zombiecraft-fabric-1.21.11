package dev.zombiecraft.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import dev.zombiecraft.SkillPayload;
import dev.zombiecraft.SwordArts;
import java.util.HashMap;
import java.util.Map;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.util.Mth;

/** The movements of the sword techniques, in first and third person. */
public final class SwordAnim {
    private static final long[] MILLIS = {650, 550, 800, 500, 350};
    private static final Map<Integer, long[]> running = new HashMap<>();

    public static void init() {
        ClientPlayNetworking.registerGlobalReceiver(SkillPayload.TYPE, (payload, context) ->
                running.put(payload.entity(), new long[]{payload.art(), System.currentTimeMillis()}));
    }

    private static int art(int entity) {
        long[] move = running.get(entity);
        return move == null ? -1 : (int) move[0];
    }

    private static float progress(int entity) {
        long[] move = running.get(entity);
        if (move == null) return -1f;
        float p = (System.currentTimeMillis() - move[1]) / (float) MILLIS[(int) move[0]];
        if (p >= 1f) {
            running.remove(entity);
            return -1f;
        }
        return p;
    }

    public static boolean active(int entity) {
        return progress(entity) >= 0f;
    }

    /** Moves the held sword on the screen of the player doing the technique. */
    public static void firstPerson(int entity, PoseStack pose) {
        float p = progress(entity);
        if (p < 0) return;
        float swing = Mth.sin(p * Mth.PI);
        switch (art(entity)) {
            case SwordArts.WHIRL -> {
                // the blade circles right round the view
                pose.translate(Mth.sin(p * Mth.TWO_PI) * 0.9f, 0f, (Mth.cos(p * Mth.TWO_PI) - 1f) * 0.35f);
                pose.mulPose(Axis.ZP.rotationDegrees(swing * 70f));
            }
            case SwordArts.DASH -> {
                pose.translate(-0.55f * swing, 0.15f * swing, -0.45f * swing);
                pose.mulPose(Axis.XP.rotationDegrees(-75f * swing));
            }
            case SwordArts.SKY -> {
                float raise = p < 0.45f ? p / 0.45f : 1f - (p - 0.45f) / 0.55f;
                pose.translate(-0.35f * swing, 0.45f * raise, -0.2f * swing);
                pose.mulPose(Axis.XP.rotationDegrees(p < 0.45f ? 55f * raise : -95f * raise));
            }
            case SwordArts.WAVE -> {
                pose.translate(0.4f - 1.3f * p, 0.1f * swing, -0.3f * swing);
                pose.mulPose(Axis.ZP.rotationDegrees(85f * swing));
                pose.mulPose(Axis.YP.rotationDegrees(40f - 80f * p));
            }
            default -> {
                pose.translate(-0.45f * swing, 0.15f * swing, 0f);
                pose.mulPose(Axis.ZP.rotationDegrees(80f * swing));
            }
        }
    }

    /** Poses the body as others see it. */
    public static void body(int entity, HumanoidModel<?> model) {
        float p = progress(entity);
        if (p < 0) return;
        float swing = Mth.sin(p * Mth.PI);
        switch (art(entity)) {
            case SwordArts.WHIRL -> {
                model.root().yRot = p * Mth.TWO_PI * 2f;
                model.rightArm.xRot = -Mth.HALF_PI;
                model.rightArm.zRot = swing;
                model.leftArm.zRot = -swing;
            }
            case SwordArts.DASH -> {
                model.root().xRot = 0.35f * swing;
                model.rightArm.xRot = -Mth.HALF_PI * 1.1f;
                model.leftArm.xRot = 0.9f * swing;
            }
            case SwordArts.SKY -> {
                float lift = p < 0.45f ? -Mth.PI * 0.95f : -0.6f;
                model.rightArm.xRot = lift;
                model.leftArm.xRot = lift;
            }
            case SwordArts.WAVE -> {
                model.body.yRot = 0.7f - 1.4f * p;
                model.rightArm.xRot = -Mth.HALF_PI;
                model.rightArm.yRot = 1.2f - 2.4f * p;
            }
            default -> {
                model.rightArm.xRot = -Mth.HALF_PI * 0.9f;
                model.rightArm.yRot = -0.8f * swing;
                model.leftArm.xRot = -1.1f * swing;
            }
        }
    }

    private SwordAnim() {
    }
}
