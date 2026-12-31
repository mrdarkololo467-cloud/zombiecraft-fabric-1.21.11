package dev.zombiecraft.client;

import java.util.Map;
import java.util.WeakHashMap;
import net.fabricmc.fabric.api.client.rendering.v1.RenderStateDataKey;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.renderer.entity.state.ZombieRenderState;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.monster.zombie.Zombie;

/** Limping, hunched running, lunging, climbing out of the ground, dying, and the boss moves. */
public final class ZombieAnim {
    /** pose progress runs from 0 to 1; seed makes every zombie limp its own way. */
    public record Data(Pose pose, float progress, int seed) {
    }

    public static final RenderStateDataKey<Data> KEY = RenderStateDataKey.create(() -> "zombiecraftj animation");

    private record Start(Pose pose, float age) {
    }

    private static final Map<Zombie, Start> starts = new WeakHashMap<>();

    public static Data read(Zombie zombie, float age) {
        Pose pose = zombie.getPose();
        Start start = starts.get(zombie);
        if (start == null || start.pose() != pose) {
            start = new Start(pose, age);
            starts.put(zombie, start);
        }
        return new Data(pose, Mth.clamp((age - start.age()) / 30f, 0f, 1f), zombie.getId());
    }

    public static void apply(HumanoidModel<?> model, ZombieRenderState state) {
        Data data = state.getData(KEY);
        if (data == null) return;
        float walk = state.walkAnimationPos * 0.66f;
        float speed = Math.min(1f, state.walkAnimationSpeed);
        float age = state.ageInTicks;

        if (state.deathTime > 0) {
            // everything goes limp
            float t = Math.min(1f, state.deathTime / 14f);
            model.head.xRot = 0.7f * t;
            model.rightArm.xRot = -2.6f * t;
            model.leftArm.xRot = -2.3f * t;
            model.rightArm.zRot = 0.5f * t;
            model.leftArm.zRot = -0.7f * t;
            model.rightLeg.xRot = 0.3f * t;
            model.leftLeg.xRot = -0.2f * t;
            return;
        }
        if (data.pose() == Pose.EMERGING) {
            float claw = Mth.sin(age * 0.9f);
            model.rightArm.xRot = -2.8f + claw * 0.6f;
            model.leftArm.xRot = -2.8f - claw * 0.6f;
            model.head.xRot = -0.5f * (1f - data.progress());
            return;
        }
        if (data.pose() == Pose.ROARING) {
            float t = Mth.sin(data.progress() * Mth.PI);
            model.head.xRot = -0.9f * t + Mth.sin(age * 3f) * 0.08f * t;
            model.body.xRot = -0.25f * t;
            model.rightArm.xRot = -0.5f;
            model.leftArm.xRot = -0.5f;
            model.rightArm.zRot = 1.6f * t;
            model.leftArm.zRot = -1.6f * t;
            return;
        }
        if (data.pose() == Pose.SHOOTING) {
            // both arms up, then straight down
            float p = data.progress();
            float arm = p < 0.55f ? Mth.lerp(p / 0.55f, -1.4f, -3.1f) : Mth.lerp(Math.min(1f, (p - 0.55f) / 0.12f), -3.1f, -0.4f);
            model.rightArm.xRot = arm;
            model.leftArm.xRot = arm;
            model.body.xRot = p < 0.55f ? -0.2f : 0.55f;
            return;
        }

        // one leg drags: a different one for each zombie
        boolean left = (data.seed() & 1) == 0;
        float drag = Mth.sin(walk) * speed;
        if (left) {
            model.leftLeg.xRot *= 0.4f;
            model.leftLeg.zRot = -0.12f * speed;
        } else {
            model.rightLeg.xRot *= 0.4f;
            model.rightLeg.zRot = 0.12f * speed;
        }
        model.body.zRot += (left ? 0.14f : -0.14f) * Math.max(0f, drag);
        model.head.zRot += (left ? -0.12f : 0.12f) * Math.abs(drag);

        if (state.isAggressive && speed > 0.15f) {
            // hunched over and reaching
            float lean = 0.35f * Math.min(1f, speed * 1.6f);
            model.body.xRot += lean;
            model.head.z -= 4f * lean;
            model.rightArm.z -= 3f * lean;
            model.leftArm.z -= 3f * lean;
            model.head.y += 1.5f * lean;
            model.rightArm.y += 1.5f * lean;
            model.leftArm.y += 1.5f * lean;
            model.body.y += 1f * lean;
            model.rightArm.xRot += Mth.sin(walk) * 0.35f;
            model.leftArm.xRot -= Mth.sin(walk) * 0.35f;
        }
        if (state.attackTime > 0) {
            float swing = Mth.sin(state.attackTime * Mth.PI);
            model.rightArm.xRot -= 1.3f * swing;
            model.leftArm.xRot -= 0.7f * swing;
            model.body.xRot += 0.3f * swing;
            model.head.xRot += 0.25f * swing;
        }
    }

    private ZombieAnim() {
    }
}
