package dev.zombiecraft.client;

import dev.zombiecraft.Kind;
import dev.zombiecraft.ZombieCraft;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.client.model.monster.zombie.ZombieModel;
import net.minecraft.client.renderer.entity.state.ZombieRenderState;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Pose;

/** Extra bones, horns and growths, plus a different walk for every kind. */
public class HorrorModel extends ZombieModel<ZombieRenderState> {
    private final Kind kind;

    public HorrorModel(ModelPart root, Kind kind) {
        super(root);
        this.kind = kind;
    }

    public static ModelLayerLocation layer(Kind kind) {
        return new ModelLayerLocation(ZombieCraft.id(kind.id()), "main");
    }

    private static int count = 0;

    private static void box(PartDefinition part, boolean bone, float x, float y, float z, float w, float h, float d) {
        part.addOrReplaceChild("extra" + (count++), CubeListBuilder.create().texOffs(bone ? 0 : 32, 32).addBox(x, y, z, w, h, d), PartPose.ZERO);
    }

    public static LayerDefinition create(Kind kind) {
        MeshDefinition mesh = HumanoidModel.createMesh(CubeDeformation.NONE, 0f);
        PartDefinition root = mesh.getRoot();
        PartDefinition head = root.getChild("head");
        PartDefinition body = root.getChild("body");
        PartDefinition leftArm = root.getChild("left_arm");
        PartDefinition rightArm = root.getChild("right_arm");

        for (int i = 0; i < 4; i++) box(body, true, -0.5f, 1 + i * 3, 2, 1, 1, 2);
        switch (kind) {
            case SPITTER -> box(head, false, -3, -2, -6, 6, 3, 3);
            case BLOATER, BOMBER -> {
                box(body, false, -4.5f, 3, -6, 9, 8, 4);
                box(body, true, 1, 4, -7, 2, 2, 1);
            }
            case BRUTE, BUTCHER, SLAUGHTERER -> {
                box(body, false, -5, -2, 0, 10, 7, 5);
                box(rightArm, false, -4, -3, -3, 6, 5, 6);
                box(leftArm, false, -2, -3, -3, 6, 5, 6);
            }
            case ARMORED, GENERAL -> {
                box(head, true, -4.5f, -9, -4.5f, 9, 3, 9);
                box(body, true, -4.5f, 0, -3, 9, 7, 1);
                box(rightArm, true, -4, -3, -2.5f, 5, 3, 5);
                box(leftArm, true, -1, -3, -2.5f, 5, 3, 5);
                if (kind == Kind.GENERAL) box(body, false, -4, 1, 3, 8, 9, 4);
            }
            case MOTHER -> {
                box(body, false, -5, 4, -7, 10, 9, 6);
                box(body, false, -4, -3, 1, 8, 8, 6);
                box(head, false, -5, -10, -2, 10, 4, 7);
            }
            case KING -> {
                box(head, true, -6, -12, -1, 2, 6, 2);
                box(head, true, 4, -12, -1, 2, 6, 2);
                for (int i = -4; i <= 3; i += 3) box(head, true, i, -11, -4, 1, 3, 1);
                box(body, true, -7, -4, 0, 2, 6, 2);
                box(body, true, 5, -4, 0, 2, 6, 2);
            }
            case DOCTOR, NURSE -> {
                box(head, true, -2, -10, -4.5f, 4, 2, 1);
                box(body, false, -3, 1, 2, 6, 7, 3);
            }
            case PULLER -> {
                box(head, false, -1, -1, -10, 2, 1, 6);
                box(leftArm, true, 1, 8, -1, 1, 7, 1);
            }
            case HUNTER, CRAWLER, RUNNER -> {
                box(rightArm, true, -2.5f, 10, -2, 1, 4, 1);
                box(leftArm, true, 1.5f, 10, -2, 1, 4, 1);
            }
            default -> {
                box(rightArm, true, -1, -4, -1, 1, 4, 1);
                box(body, true, 2, -2, 1, 1, 3, 1);
            }
        }
        return LayerDefinition.create(mesh, 64, 64);
    }

    @Override
    public void setupAnim(ZombieRenderState state) {
        super.setupAnim(state);
        float age = state.ageInTicks;
        float walk = state.walkAnimationPos;
        float speed = state.walkAnimationSpeed;

        head.zRot += Mth.sin(age * 0.05f) * 0.2f + (age % 90 < 4 ? 0.35f : 0f);
        leftLeg.xRot *= 0.55f;
        body.zRot += Mth.sin(walk * 0.66f) * 0.1f * speed;

        switch (kind) {
            case RUNNER -> {
                rightArm.xRot = 0.9f + Mth.sin(walk * 0.66f) * speed;
                leftArm.xRot = 0.9f - Mth.sin(walk * 0.66f) * speed;
                head.xRot -= 0.2f;
                leftLeg.xRot *= 1.8f;
            }
            case CRAWLER -> {
                rightArm.xRot = -1.6f + Mth.sin(walk * 1.3f) * speed;
                leftArm.xRot = -1.6f - Mth.sin(walk * 1.3f) * speed;
            }
            case HUNTER, PULLER -> {
                rightArm.xRot = -2.2f + Mth.sin(age * 0.3f) * 0.2f;
                leftArm.xRot = -2.2f - Mth.sin(age * 0.3f) * 0.2f;
            }
            case SCREAMER -> {
                head.xRot = -0.6f + Mth.sin(age * 1.7f) * 0.1f;
                rightArm.zRot = 1.2f;
                leftArm.zRot = -1.2f;
            }
            case BRUTE, BUTCHER, SLAUGHTERER -> {
                rightArm.xRot = -1.0f + Mth.sin(age * 0.25f) * 0.8f;
                rightArm.zRot = 0.25f;
                leftArm.zRot = -0.25f;
                body.zRot += Mth.sin(walk * 0.4f) * 0.15f * speed;
            }
            case GENERAL -> {
                rightArm.xRot = -1.45f;
                leftArm.xRot = -1.3f;
                leftArm.yRot = 0.45f;
            }
            case BOMBER -> {
                head.zRot += Mth.sin(age * 2.2f) * 0.15f;
                rightArm.xRot = -0.4f;
                leftArm.xRot = -0.4f;
            }
            case KING, MOTHER, DOCTOR -> {
                rightArm.zRot = 0.35f + Mth.sin(age * 0.07f) * 0.15f;
                leftArm.zRot = -0.35f - Mth.sin(age * 0.07f) * 0.15f;
            }
            default -> {
                rightArm.xRot += Mth.sin(age * 0.11f) * 0.15f;
                leftArm.xRot = -0.3f + Mth.sin(walk * 0.66f) * 0.3f * speed;
            }
        }
        // dying, rising and the boss moves win over the kind's own stance
        ZombieAnim.Data data = state.getData(ZombieAnim.KEY);
        if (data != null && (state.deathTime > 0 || data.pose() != Pose.STANDING)) ZombieAnim.apply(this, state);
    }
}
