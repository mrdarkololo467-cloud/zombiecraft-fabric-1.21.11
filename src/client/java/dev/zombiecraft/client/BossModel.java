package dev.zombiecraft.client;

import dev.zombiecraft.Kind;
import net.minecraft.client.model.HumanoidModel;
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

/** The ten bosses: each has its own shape and its own way of moving. */
public class BossModel extends ZombieModel<ZombieRenderState> {
    // material tiles of the 256x256 sheet
    private static final int SKIN = 1, CLOTH = 2, METAL = 3, DARK = 4, BONE = 5, FLESH = 6, GLOW = 7, ACCENT = 8;

    private final Kind kind;
    private final ModelPart[] limbs = new ModelPart[4];
    private ModelPart spin, tail1, tail2, tail3, jaw, neck;

    public BossModel(ModelPart root, Kind kind) {
        super(root);
        this.kind = kind;
        if (kind == Kind.ARACHNE) for (int i = 0; i < 4; i++) limbs[i] = body.getChild("limb" + i);
        if (kind == Kind.GENERAL) spin = rightArm.getChild("spin");
        if (kind == Kind.DRAGON) {
            neck = head.getChild("neck");
            jaw = head.getChild("jaw");
            tail1 = body.getChild("tail1");
            tail2 = tail1.getChild("tail2");
            tail3 = tail2.getChild("tail3");
        }
    }

    private static int count;

    private static CubeListBuilder cube(int m, float x, float y, float z, float w, float h, float d) {
        return CubeListBuilder.create().texOffs(m % 4 * 64, m / 4 * 64).addBox(x, y, z, w, h, d);
    }

    private static void b(PartDefinition p, int m, float x, float y, float z, float w, float h, float d) {
        p.addOrReplaceChild("e" + count++, cube(m, x, y, z, w, h, d), PartPose.ZERO);
    }

    /** A box turned around the point (px, py, pz). */
    private static void r(PartDefinition p, int m, float px, float py, float pz, float rx, float ry, float rz,
                          float x, float y, float z, float w, float h, float d) {
        p.addOrReplaceChild("e" + count++, cube(m, x, y, z, w, h, d), PartPose.offsetAndRotation(px, py, pz, rx, ry, rz));
    }

    private static PartDefinition group(PartDefinition p, String name, float x, float y, float z) {
        return p.addOrReplaceChild(name, CubeListBuilder.create(), PartPose.offset(x, y, z));
    }

    public static LayerDefinition create(Kind kind) {
        MeshDefinition mesh = HumanoidModel.createMesh(CubeDeformation.NONE, 0f);
        PartDefinition root = mesh.getRoot();
        PartDefinition head = root.getChild("head");
        PartDefinition body = root.getChild("body");
        PartDefinition ra = root.getChild("right_arm");
        PartDefinition la = root.getChild("left_arm");
        PartDefinition rl = root.getChild("right_leg");
        PartDefinition ll = root.getChild("left_leg");
        switch (kind) {
            case SLAUGHTERER -> butcher(head, body, ra, la, rl, ll);
            case MOTHER -> mother(head, body, ra, la);
            case DOCTOR -> doctor(head, body, ra, la);
            case HAMMER -> hammer(head, body, ra, la, rl, ll);
            case GENERAL -> gunner(head, body, ra, la, rl, ll);
            case ARACHNE -> spider(head, body, ra, la);
            case ICELORD -> ice(head, body, ra, la, rl, ll);
            case INFERNO -> inferno(head, body, ra, la, rl, ll);
            case KING -> king(head, body, ra, la);
            case DRAGON -> dragon(root);
            default -> {
            }
        }
        return LayerDefinition.create(mesh, 256, 256);
    }

    private static void butcher(PartDefinition head, PartDefinition body, PartDefinition ra, PartDefinition la,
                                PartDefinition rl, PartDefinition ll) {
        // huge belly under a stained apron
        b(body, SKIN, -6, 2, -6, 12, 10, 5);
        b(body, CLOTH, -5, 3, -7, 10, 13, 1);
        b(body, FLESH, -3, 8, -7.5f, 5, 5, 1);
        b(body, SKIN, -7, -2, -3, 14, 5, 8);
        b(body, ACCENT, -6.5f, 11, -6.5f, 13, 2, 9);
        // sack mask with a single burning eye and stitches
        b(head, ACCENT, -4.5f, -8.5f, -4.5f, 9, 9, 1);
        b(head, GLOW, 1, -5, -5, 2, 2, 1);
        for (int i = -3; i <= 3; i += 2) b(head, DARK, i, -3, -5, 1, 2, 1);
        for (PartDefinition arm : new PartDefinition[]{ra, la}) {
            float x = arm == ra ? -1 : 1;
            b(arm, SKIN, x - 3, -3, -3, 6, 7, 6);
            b(arm, DARK, x - 1, 9, -5, 2, 2, 4);
            // cleaver
            b(arm, METAL, x - 0.5f, 6, -14, 1, 9, 9);
            b(arm, FLESH, x - 0.6f, 13, -14, 1, 2, 9);
        }
        // hook and chain over the shoulder
        for (int i = 0; i < 5; i++) b(body, METAL, 4 - (i % 2), i * 3 - 2, 5, 2, 3, 1);
        b(body, METAL, 1, 13, 5, 4, 1, 1);
        b(body, METAL, 1, 11, 5, 1, 2, 1);
        b(rl, DARK, -2.5f, 6, -2.5f, 5, 6, 5);
        b(ll, DARK, -2.5f, 6, -2.5f, 5, 6, 5);
    }

    private static void mother(PartDefinition head, PartDefinition body, PartDefinition ra, PartDefinition la) {
        // a swollen back full of eggs
        b(body, FLESH, -7, -3, 2, 14, 12, 7);
        float[][] sacs = {{-8, -5, 6, 6}, {2, -6, 5, 7}, {-4, 2, 8, 7}, {-9, 6, 4, 5}, {5, 5, 4, 5}, {-1, -8, 3, 4}};
        for (float[] s : sacs) {
            b(body, ACCENT, s[0], s[1], s[2], s[3], s[3], s[3]);
            b(body, GLOW, s[0] + s[3] / 2 - 1, s[1] + s[3] / 2 - 1, s[2] + s[3], 2, 2, 1);
        }
        b(body, SKIN, -5, 6, -6, 10, 7, 4);
        b(body, CLOTH, -4.5f, 12, -2.5f, 9, 9, 5);
        // long wet hair
        b(head, DARK, -5, -9, -4, 10, 2, 9);
        b(head, DARK, -5, -7, 3, 10, 14, 2);
        b(head, DARK, -5, -7, -4, 1, 12, 7);
        b(head, DARK, 4, -7, -4, 1, 12, 7);
        b(head, GLOW, -3, -4.5f, -4.5f, 2, 1, 1);
        b(head, GLOW, 1, -4.5f, -4.5f, 2, 1, 1);
        for (PartDefinition arm : new PartDefinition[]{ra, la}) {
            float x = arm == ra ? -1 : 1;
            for (int i = -1; i <= 1; i++) b(arm, BONE, x + i * 1.5f - 0.5f, 10, -2, 1, 5, 1);
        }
    }

    private static void doctor(PartDefinition head, PartDefinition body, PartDefinition ra, PartDefinition la) {
        // long white coat
        b(body, CLOTH, -4.5f, -0.5f, -2.5f, 9, 13, 5);
        b(body, CLOTH, -5.5f, 12, -2, 4, 8, 5);
        b(body, CLOTH, 1.5f, 12, -2, 4, 8, 5);
        b(body, FLESH, -1, 2, -3, 2, 8, 1);
        b(ra, CLOTH, -3.5f, -2.5f, -2.5f, 5, 9, 5);
        b(la, CLOTH, -1.5f, -2.5f, -2.5f, 5, 9, 5);
        // head mirror, goggles and mask
        b(head, DARK, -4.5f, -8, -4.5f, 9, 1, 9);
        b(head, METAL, -2, -11, -5, 4, 4, 1);
        b(head, DARK, -4, -5.5f, -4.8f, 8, 3, 1);
        b(head, GLOW, -3, -5, -5.2f, 2, 2, 1);
        b(head, GLOW, 1, -5, -5.2f, 2, 2, 1);
        b(head, ACCENT, -3.5f, -2.5f, -5, 7, 3, 1);
        // tanks and syringes on the back
        for (int i = 0; i < 3; i++) {
            float x = -4 + i * 3;
            b(body, METAL, x, 0, 3, 2, 8, 2);
            b(body, GLOW, x, -4, 3, 2, 4, 2);
            b(body, METAL, x + 0.5f, -7, 3.5f, 1, 3, 1);
        }
        // the syringe in his hand
        b(ra, GLOW, -2, 9, -9, 2, 2, 6);
        b(ra, METAL, -2.5f, 8.5f, -3, 3, 3, 1);
        b(ra, METAL, -1.5f, 9.5f, -14, 1, 1, 5);
    }

    private static void hammer(PartDefinition head, PartDefinition body, PartDefinition ra, PartDefinition la,
                               PartDefinition rl, PartDefinition ll) {
        b(body, METAL, -6, -1, -3.5f, 12, 9, 7);
        b(body, DARK, -5, 8, -3, 10, 3, 6);
        b(body, GLOW, -1, 2, -4, 2, 3, 1);
        // iron helmet with a glowing visor slit
        b(head, METAL, -5, -9.5f, -5, 10, 10, 10);
        b(head, GLOW, -3.5f, -5, -5.3f, 7, 1, 1);
        b(head, DARK, -1, -12, -5, 2, 3, 10);
        for (PartDefinition arm : new PartDefinition[]{ra, la}) {
            float x = arm == ra ? -1 : 1;
            b(arm, METAL, x - 4, -5, -4, 8, 5, 8);
            b(arm, BONE, x - 0.5f, -8, -0.5f, 1, 3, 1);
            b(arm, METAL, x - 2.5f, 5, -2.5f, 5, 5, 5);
        }
        // the hammer
        b(ra, ACCENT, -2, 9, -18, 2, 2, 20);
        b(ra, METAL, -5, 5, -25, 8, 10, 7);
        b(ra, DARK, -5.5f, 8, -25.5f, 9, 2, 8);
        for (PartDefinition leg : new PartDefinition[]{rl, ll}) b(leg, METAL, -2.5f, 6, -3, 5, 6, 5);
    }

    private static void gunner(PartDefinition head, PartDefinition body, PartDefinition ra, PartDefinition la,
                               PartDefinition rl, PartDefinition ll) {
        // a chest as wide as a door
        b(body, SKIN, -8, -3, -4, 16, 8, 8);
        b(body, SKIN, -7, -2, -5, 6, 5, 1);
        b(body, SKIN, 1, -2, -5, 6, 5, 1);
        b(body, CLOTH, -5.5f, 5, -3.5f, 11, 7, 7);
        // bandana and a scarred jaw
        b(head, FLESH, -4.5f, -8.5f, -4.5f, 9, 3, 9);
        b(head, FLESH, 2, -7, 4.5f, 2, 6, 1);
        b(head, DARK, -4.5f, -2, -4.6f, 9, 3, 1);
        b(head, GLOW, -3, -4.5f, -4.4f, 2, 1, 1);
        b(head, GLOW, 1, -4.5f, -4.4f, 2, 1, 1);
        for (PartDefinition arm : new PartDefinition[]{ra, la}) {
            float x = arm == ra ? -1 : 1;
            b(arm, SKIN, x - 4, -4, -4, 8, 8, 8);
            b(arm, SKIN, x - 3, 4, -3, 6, 7, 6);
            b(arm, DARK, x - 3.5f, 6, -3.5f, 7, 2, 7);
        }
        // ammo belt across the chest and the box on the back
        for (int i = 0; i < 9; i++) b(body, ACCENT, -7 + i * 1.6f, -2 + i * 1.3f, -6, 1, 3, 1);
        b(body, CLOTH, -5, -2, 4, 10, 11, 5);
        for (int i = 0; i < 5; i++) b(body, ACCENT, -7, -3 + i * 1.5f, 3 - i, 2, 1, 1);
        // the minigun runs along the arm, so it points where he aims
        b(ra, DARK, -5, 7, -8, 7, 10, 7);
        b(ra, METAL, -4, 9, -9, 5, 5, 1);
        b(ra, ACCENT, -6, 8, -6, 1, 6, 3);
        PartDefinition spin = group(ra, "spin", -1.5f, 17, -4.5f);
        float[][] barrels = {{-0.5f, -2.8f}, {1.8f, -1.3f}, {1.8f, 1.3f}, {-0.5f, 1.8f}, {-2.8f, 1.3f}, {-2.8f, -1.3f}};
        for (float[] o : barrels) b(spin, METAL, o[0], 0, o[1], 1, 13, 1);
        b(spin, DARK, -3, 4, -3, 6, 1, 6);
        b(spin, DARK, -3, 11, -3, 6, 1, 6);
        for (PartDefinition leg : new PartDefinition[]{rl, ll}) b(leg, DARK, -2.5f, 7, -2.5f, 5, 5, 5);
    }

    private static void spider(PartDefinition head, PartDefinition body, PartDefinition ra, PartDefinition la) {
        // four extra legs growing from the back, each with a knee
        float[][] at = {{-3, 1, -1, -0.9f}, {3, 1, -1, 0.9f}, {-3, 7, 1, -0.4f}, {3, 7, 1, 0.4f}};
        for (int i = 0; i < 4; i++) {
            float side = at[i][0] < 0 ? -1 : 1;
            PartDefinition limb = group(body, "limb" + i, at[i][0], at[i][1], 2);
            r(limb, SKIN, 0, 0, 0, 0, 0, side * -0.5f, side < 0 ? -13 : 0, -1, -1, 13, 2, 2);
            r(limb, DARK, side * 11, -6, 0, 0, 0, side * -0.35f, -1, 0, -1, 2, 20, 2);
            b(limb, BONE, side * 11 + side * 6.5f - 0.5f, 11, -0.5f, 1, 4, 1);
        }
        b(body, DARK, -6, 5, 5, 12, 11, 12);
        b(body, ACCENT, -3, 4, 7, 6, 1, 8);
        b(body, GLOW, -1, 8, 17, 2, 5, 1);
        // a face full of eyes and two fangs
        float[][] eyes = {{-3.5f, -7}, {-1, -7.5f}, {1.5f, -7}, {-3, -5}, {2, -5}, {-1.5f, -5.5f}, {0.5f, -5.5f}};
        for (float[] e : eyes) b(head, GLOW, e[0], e[1], -4.5f, 1.5f, 1.5f, 1);
        r(head, BONE, -2, -1, -4, 0, 0, 0.3f, -1, 0, -2, 1, 5, 1);
        r(head, BONE, 2, -1, -4, 0, 0, -0.3f, 0, 0, -2, 1, 5, 1);
        b(ra, BONE, -2, 10, -1, 1, 6, 1);
        b(la, BONE, 1, 10, -1, 1, 6, 1);
    }

    private static void ice(PartDefinition head, PartDefinition body, PartDefinition ra, PartDefinition la,
                            PartDefinition rl, PartDefinition ll) {
        b(body, METAL, -5, -1, -3, 10, 8, 6);
        b(body, GLOW, -1.5f, 2, -3.5f, 3, 3, 1);
        b(body, CLOTH, -5, 0, 3.5f, 10, 20, 1);
        // crystals out of the shoulders and back
        r(body, ACCENT, -5, 0, 1, 0, 0, -0.6f, -1.5f, -11, -1.5f, 3, 11, 3);
        r(body, ACCENT, 5, 0, 1, 0, 0, 0.6f, -1.5f, -11, -1.5f, 3, 11, 3);
        r(body, BONE, -6, 1, 1, 0, 0, -1.1f, -1, -8, -1, 2, 8, 2);
        r(body, BONE, 6, 1, 1, 0, 0, 1.1f, -1, -8, -1, 2, 8, 2);
        r(body, ACCENT, 0, 2, 3, -0.8f, 0, 0, -1.5f, -12, -1.5f, 3, 12, 3);
        // crown of ice
        for (int i = 0; i < 5; i++) {
            float x = -4 + i * 2;
            float h = i == 2 ? 7 : i % 2 == 0 ? 5 : 3;
            b(head, BONE, x - 0.5f, -8 - h, -4, 1.5f, h, 1.5f);
        }
        b(head, ACCENT, -4.5f, -8.5f, -4.5f, 9, 1, 9);
        b(head, GLOW, -3, -4.5f, -4.4f, 2, 1, 1);
        b(head, GLOW, 1, -4.5f, -4.4f, 2, 1, 1);
        r(head, BONE, 0, 0, -3, 0.25f, 0, 0, -2, -1, -1.5f, 4, 6, 1);
        // one arm is a blade of ice
        b(ra, ACCENT, -4, 3, -3, 6, 8, 6);
        b(ra, GLOW, -2, 11, -1, 2, 13, 2);
        b(ra, BONE, -1.5f, 24, -0.5f, 1, 4, 1);
        b(la, METAL, -2, -4, -3, 6, 4, 6);
        for (PartDefinition leg : new PartDefinition[]{rl, ll}) b(leg, ACCENT, -2.5f, 8, -2.5f, 5, 4, 5);
    }

    private static void inferno(PartDefinition head, PartDefinition body, PartDefinition ra, PartDefinition la,
                                PartDefinition rl, PartDefinition ll) {
        b(body, SKIN, -7, -2, -4, 14, 9, 8);
        b(body, GLOW, -2, 0, -4.6f, 4, 5, 1);
        b(body, GLOW, -6, 2, -4.3f, 3, 1, 1);
        b(body, GLOW, 3, 1, -4.3f, 3, 1, 1);
        b(body, GLOW, -0.5f, 6, -3, 1, 5, 1);
        b(body, GLOW, -4, -2.3f, 0, 8, 1, 1);
        for (int i = 0; i < 4; i++) r(body, DARK, 0, i * 3 - 1, 4, -0.7f, 0, 0, -1, -5, -1, 2, 5, 2);
        // two curved horns
        for (int s = -1; s <= 1; s += 2) {
            r(head, DARK, s * 4, -7, 0, 0, 0, s * 0.9f, -1.5f, -6, -1.5f, 3, 6, 3);
            r(head, BONE, s * 8.5f, -10.5f, 0, 0, 0, s * 0.2f, -1, -7, -1, 2, 7, 2);
        }
        b(head, GLOW, -3, -4.5f, -4.4f, 2, 2, 1);
        b(head, GLOW, 1, -4.5f, -4.4f, 2, 2, 1);
        b(head, GLOW, -2.5f, -1.5f, -4.3f, 5, 1, 1);
        for (PartDefinition arm : new PartDefinition[]{ra, la}) {
            float x = arm == ra ? -1 : 1;
            b(arm, SKIN, x - 3, -3, -3, 6, 8, 6);
            b(arm, DARK, x - 4, 6, -4, 8, 8, 8);
            b(arm, GLOW, x - 4.3f, 9, -1, 1, 2, 2);
            b(arm, GLOW, x + 3.3f, 9, -1, 1, 2, 2);
            b(arm, GLOW, x - 1, 9, -4.3f, 2, 2, 1);
            b(arm, GLOW, x - 2, 14, -2, 4, 1, 4);
        }
        for (PartDefinition leg : new PartDefinition[]{rl, ll}) b(leg, GLOW, -0.5f, 3, -2.3f, 1, 6, 1);
    }

    private static void king(PartDefinition head, PartDefinition body, PartDefinition ra, PartDefinition la) {
        b(head, ACCENT, -4.5f, -10, -4.5f, 9, 3, 9);
        for (int x = -4; x <= 3; x += 7) for (int z = -4; z <= 3; z += 7) b(head, BONE, x, -15, z, 1, 5, 1);
        b(head, BONE, -1, -16, -4.5f, 2, 6, 1);
        b(head, GLOW, -0.5f, -9.5f, -5, 1, 2, 1);
        b(head, GLOW, -3, -4.5f, -4.4f, 2, 1, 1);
        b(head, GLOW, 1, -4.5f, -4.4f, 2, 1, 1);
        b(head, BONE, -3, 0, -4.5f, 6, 3, 1);
        // cape with a high collar, ribs on the chest
        b(body, CLOTH, -8, 0, 3, 16, 23, 1);
        b(body, CLOTH, -7, -7, 3, 14, 7, 2);
        b(body, ACCENT, -8.5f, -1, 2, 17, 2, 2);
        for (int i = 0; i < 3; i++) b(body, BONE, -4.5f, 2 + i * 3, -3, 9, 1, 1);
        b(body, GLOW, -1, 4, -3.3f, 2, 2, 1);
        // skull shoulders
        for (PartDefinition arm : new PartDefinition[]{ra, la}) {
            float x = arm == ra ? -2 : 2;
            b(arm, BONE, x - 3, -6, -3, 6, 6, 6);
            b(arm, DARK, x - 2, -4, -3.3f, 1.5f, 1.5f, 1);
            b(arm, DARK, x + 0.5f, -4, -3.3f, 1.5f, 1.5f, 1);
            b(arm, CLOTH, x - 2.5f, 1, -2.5f, 5, 6, 5);
        }
        // sceptre
        b(ra, ACCENT, -2, -8, -5, 2, 26, 2);
        b(ra, GLOW, -3, -13, -6, 4, 4, 4);
        b(ra, BONE, -4, -10, -5, 1, 5, 2);
        b(ra, BONE, 1, -10, -5, 1, 5, 2);
    }

    /** Not a man at all: the humanoid parts become neck and head, wings and hind legs. */
    private static void dragon(PartDefinition root) {
        PartDefinition head = root.addOrReplaceChild("head", CubeListBuilder.create(), PartPose.offset(0, 6, -11));
        head.addOrReplaceChild("hat", CubeListBuilder.create(), PartPose.ZERO);
        PartDefinition neck = group(head, "neck", 0, 0, 0);
        r(neck, SKIN, 0, 0, 0, -0.6f, 0, 0, -3.5f, -3, -10, 7, 7, 11);
        for (int i = 0; i < 3; i++) r(neck, BONE, 0, -2 - i * 2, -2 - i * 3, -0.6f, 0, 0, -0.5f, -5, -1, 1, 3, 2);
        b(head, SKIN, -5, -11, -18, 10, 8, 9);
        b(head, SKIN, -3.5f, -9, -27, 7, 4, 9);
        for (int s = -1; s <= 1; s += 2) {
            b(head, GLOW, s * 4.2f - 1, -9.5f, -18.4f, 2, 2, 1);
            r(head, BONE, s * 3.5f, -11, -12, 0.9f, s * 0.25f, 0, -1, -9, -1, 2, 9, 2);
            b(head, BONE, s * 2.5f - 0.5f, -5, -26.5f, 1, 2.5f, 1);
            b(head, BONE, s * 2.5f - 0.5f, -5, -22, 1, 2, 1);
            b(head, DARK, s * 2 - 0.5f, -9.5f, -27.3f, 1, 1, 1);
        }
        // a crown of swept back horns, a frill of blades and two rows of fangs
        for (int s = -1; s <= 1; s += 2) {
            r(head, BONE, s * 4.5f, -10, -11, 1.25f, s * 0.55f, 0, -1, -13, -1, 2, 13, 2);
            r(head, DARK, s * 5, -7, -10, 1.45f, s * 0.95f, 0, -0.5f, -11, -0.5f, 1, 11, 1);
            r(head, BONE, s * 3.5f, -13.5f, -5, 0.45f, s * 0.35f, 0, -0.5f, -7, -0.5f, 1, 7, 1);
            r(head, BONE, s * 5, -5, -13, 0, s * 0.7f, s * 0.2f, -0.5f, -0.5f, 0, 1, 1, 8);
            r(head, ACCENT, s * 5, -6, -11, 0, s * 0.8f, 0, -0.25f, -3, 0, 0.5f, 7, 6);
            r(head, DARK, s * 4.5f, -10.5f, -18, 0, 0, s * 0.35f, -1.5f, -1.5f, -1, 3, 2, 4);
            for (int i = 0; i < 6; i++) b(head, BONE, s * 3 - 0.5f, -5, -26.5f + i * 1.7f, 1, i % 2 == 0 ? 3 : 1.6f, 0.8f);
            b(head, GLOW, s * 4.6f - 0.5f, -8, -16, 1, 1, 5);
        }
        r(head, BONE, 0, -9, -26, 0.5f, 0, 0, -0.5f, -4, -0.5f, 1, 4, 1);
        PartDefinition jaw = group(head, "jaw", 0, -4, -17);
        for (int s = -1; s <= 1; s += 2) {
            for (int i = 0; i < 5; i++) b(jaw, BONE, s * 2.6f - 0.5f, i % 2 == 0 ? -2.6f : -1.3f, -8.6f + i * 1.8f, 1, i % 2 == 0 ? 2.6f : 1.3f, 0.8f);
            r(jaw, BONE, s * 3, 1, -1, 0.3f, s * 0.6f, 0, -0.5f, -0.5f, 0, 1, 1, 7);
        }
        b(jaw, FLESH, -1, -0.6f, -11, 2, 0.6f, 8);
        b(jaw, DARK, -3, 0, -9, 6, 2, 10);
        b(jaw, GLOW, -1.5f, -0.3f, -5, 3, 1, 5);
        b(jaw, BONE, -3, -2, -9, 1, 2, 1);
        b(jaw, BONE, 2, -2, -9, 1, 2, 1);

        PartDefinition body = root.addOrReplaceChild("body", CubeListBuilder.create(), PartPose.offset(0, 8, 0));
        b(body, SKIN, -7, -5, -12, 14, 11, 12);
        b(body, SKIN, -6, -4, 0, 12, 10, 12);
        b(body, FLESH, -6, 6, -10, 12, 1, 18);
        // ribs breaking through and spines along the back
        for (int i = 0; i < 4; i++) {
            for (int s = -1; s <= 1; s += 2) b(body, BONE, s * 7 - 0.5f, -3, -8 + i * 4, 1, 8, 1.5f);
        }
        for (int i = 0; i < 6; i++) r(body, BONE, 0, -4, -10 + i * 4, -0.5f, 0, 0, -0.5f, -5, -1, 1, 6, 2);
        // a molten heart showing between the ribs, shoulder blades and more spines
        b(body, GLOW, -3, 6.6f, -9, 6, 1, 7);
        b(body, GLOW, -7.2f, 0, -7, 0.4f, 1, 9);
        b(body, GLOW, 6.8f, 0, -7, 0.4f, 1, 9);
        for (int s = -1; s <= 1; s += 2) {
            r(body, BONE, s * 6, -4, -7, -0.6f, 0, s * 0.7f, -1, -10, -1, 2, 10, 2);
            r(body, BONE, s * 6, -3, -2, -0.9f, 0, s * 0.9f, -0.5f, -7, -0.5f, 1, 7, 1);
            for (int i = 0; i < 5; i++) r(body, BONE, s * 4, -4, -8 + i * 4.5f, -0.6f, 0, s * 0.4f, -0.5f, -3.5f, -0.5f, 1, 4, 1);
        }
        for (int i = 0; i < 5; i++) r(body, DARK, 0, -5, -8 + i * 4, -0.75f, 0, 0, -0.5f, -9 + i, -0.5f, 1, 9 - i, 1.5f);
        PartDefinition tail1 = group(body, "tail1", 0, 0, 11);
        b(tail1, SKIN, -4, -3, 0, 8, 7, 12);
        b(tail1, BONE, -0.5f, -7, 4, 1, 4, 3);
        PartDefinition tail2 = group(tail1, "tail2", 0, 0, 11);
        b(tail2, SKIN, -2.5f, -2, 0, 5, 5, 12);
        b(tail2, BONE, -0.5f, -5, 4, 1, 3, 3);
        PartDefinition tail3 = group(tail2, "tail3", 0, 0, 11);
        b(tail3, DARK, -1.5f, -1, 0, 3, 3, 12);
        b(tail3, BONE, -4, 0, 10, 8, 1, 4);
        // a spiked club on the end of the tail
        b(tail3, DARK, -3, -2.5f, 10, 6, 6, 6);
        b(tail3, GLOW, -1, -3, 12, 2, 0.5f, 2);
        for (int s = -1; s <= 1; s += 2) {
            r(tail3, BONE, s * 3, 0.5f, 13, 0, s * 0.3f, 0, s < 0 ? -6 : 0, -0.7f, -0.7f, 6, 1.4f, 1.4f);
            r(tail3, BONE, s * 3, 0.5f, 11, 0, -s * 0.5f, 0, s < 0 ? -4 : 0, -0.5f, -0.5f, 4, 1, 1);
        }
        r(tail3, BONE, 0, -2.5f, 13, 0.4f, 0, 0, -0.7f, -6, -0.7f, 1.4f, 6, 1.4f);
        b(tail3, BONE, -0.7f, -0.2f, 16, 1.4f, 1.4f, 6);
        for (int i = 0; i < 3; i++) {
            r(tail1, BONE, 0, -3, 2 + i * 4, -0.7f, 0, 0, -0.5f, -5 + i, -0.5f, 1, 5 - i, 1.2f);
            r(tail2, BONE, 0, -2, 2 + i * 4, -0.7f, 0, 0, -0.4f, -3, -0.4f, 0.8f, 3, 0.8f);
        }

        // wings: a bone arm, finger bones and torn skin
        for (int s = -1; s <= 1; s += 2) {
            PartDefinition wing = root.addOrReplaceChild(s < 0 ? "right_arm" : "left_arm", CubeListBuilder.create(), PartPose.offset(s * 6, 4, -6));
            float near = s < 0 ? -15 : 0;
            float far = s < 0 ? -30 : 15;
            b(wing, SKIN, near, -2, -2, 15, 3, 3);
            b(wing, SKIN, far, -2, -2, 15, 2, 2);
            b(wing, ACCENT, near, -0.5f, 1, 15, 0.5f, 16);
            b(wing, ACCENT, s < 0 ? -26 : 15, -0.5f, 0, 11, 0.5f, 14);
            b(wing, ACCENT, far, -0.5f, 0, 4, 0.5f, 9);
            for (int f = 0; f < 3; f++) b(wing, BONE, s * (8 + f * 9) - 0.5f, -1.5f, 0, 1, 1, 17 - f * 3);
            b(wing, BONE, s * 15 - 0.5f, -6, -2, 1, 5, 1);
            // hooked claws, veins of fire and ragged points along the back of the wing
            r(wing, BONE, s * 15, -1, -2, -0.5f, s * -0.3f, 0, -0.7f, -0.7f, -8, 1.4f, 1.4f, 8);
            r(wing, BONE, s * 30, -1, -1, -0.3f, s * -0.8f, 0, -0.5f, -0.5f, -7, 1, 1, 7);
            for (int f = 0; f < 3; f++) {
                float fx = s * (8 + f * 9);
                b(wing, GLOW, fx - 0.2f, 0.1f, 3, 0.4f, 0.6f, 9 - f * 2);
                b(wing, ACCENT, fx - 1.5f, -0.4f, 14 - f * 3, 3, 0.4f, 5);
                b(wing, BONE, fx - 0.4f, -1.3f, 17 - f * 3, 0.8f, 0.8f, 4);
            }

            PartDefinition leg = root.addOrReplaceChild(s < 0 ? "right_leg" : "left_leg", CubeListBuilder.create(), PartPose.offset(s * 7, 10, 5));
            b(leg, SKIN, -3, -3, -4, 6, 9, 8);
            b(leg, SKIN, -2.5f, 5, -2, 5, 9, 5);
            b(leg, DARK, -3, 12, -5, 6, 2, 7);
            for (int c = -1; c <= 1; c++) b(leg, BONE, c * 2 - 0.5f, 12.5f, -8, 1, 1.5f, 3);
        }
    }

    @Override
    public void setupAnim(ZombieRenderState state) {
        super.setupAnim(state);
        float age = state.ageInTicks;
        float walk = state.walkAnimationPos * 0.66f;
        float speed = Math.min(1f, state.walkAnimationSpeed);
        ZombieAnim.Data data = state.getData(ZombieAnim.KEY);
        Pose pose = data == null ? Pose.STANDING : data.pose();
        switch (kind) {
            case DRAGON -> fly(state, age, walk, speed, pose);
            case GENERAL -> {
                // the gun hangs at the hip until he opens fire
                boolean firing = pose == Pose.SPIN_ATTACK;
                rightArm.xRot = firing ? -1.45f : -0.6f;
                rightArm.yRot = 0f;
                rightArm.zRot = firing ? 0f : 0.2f;
                leftArm.xRot = firing ? -1.25f : -0.55f;
                leftArm.yRot = 0.6f;
                spin.yRot = firing ? age * 1.4f : 0f;
            }
            case ARACHNE -> {
                body.xRot += 0.25f;
                for (int i = 0; i < 4; i++) {
                    float side = i % 2 == 0 ? -1 : 1;
                    float step = Mth.sin(walk * 1.6f + i * 1.7f) * speed;
                    limbs[i].yRot = side * step * 0.5f;
                    limbs[i].zRot = side * (Mth.sin(age * 0.12f + i) * 0.08f - Math.abs(step) * 0.2f);
                }
            }
            case HAMMER -> {
                if (state.attackTime <= 0) {
                    // held upright beside the head
                    rightArm.xRot = -1.35f + Mth.sin(walk) * 0.12f * speed;
                    rightArm.yRot = 0f;
                    rightArm.zRot = 0.55f;
                    leftArm.xRot = -0.3f;
                }
            }
            case SLAUGHTERER, ICELORD, INFERNO -> {
                // arms down and out, so the face and the weapons both show
                if (state.attackTime <= 0) {
                    rightArm.xRot = -0.3f + Mth.sin(walk) * 0.35f * speed;
                    leftArm.xRot = -0.3f - Mth.sin(walk) * 0.35f * speed;
                    rightArm.yRot = 0f;
                    leftArm.yRot = 0f;
                    rightArm.zRot = 0.25f;
                    leftArm.zRot = -0.25f;
                }
            }
            case KING -> {
                rightArm.xRot = -0.2f;
                rightArm.yRot = 0f;
                rightArm.zRot = 0.4f;
            }
            case MOTHER, DOCTOR -> {
                if (kind == Kind.DOCTOR && state.attackTime <= 0) {
                    rightArm.xRot = -0.45f;
                    rightArm.zRot = 0.3f;
                }
                leftArm.zRot = -0.3f - Mth.sin(age * 0.08f) * 0.15f;
            }
            default -> {
            }
        }
        // the shared moves (dying, rising, roaring, smashing) win over the stance
        if (data != null && kind != Kind.DRAGON && (state.deathTime > 0 || pose == Pose.EMERGING
                || pose == Pose.ROARING || pose == Pose.SHOOTING)) {
            ZombieAnim.apply(this, state);
        }
    }

    private void fly(ZombieRenderState state, float age, float walk, float speed, Pose pose) {
        head.resetPose();
        body.resetPose();
        rightArm.resetPose();
        leftArm.resetPose();
        rightLeg.resetPose();
        leftLeg.resetPose();
        boolean flying = pose == Pose.LONG_JUMPING;
        float flap = flying ? Mth.sin(age * 0.45f) * 0.75f : Mth.sin(age * 0.08f) * 0.1f - 0.45f;
        // the right wing lifts with a positive angle, the left one with a negative
        rightArm.zRot = flap;
        leftArm.zRot = -flap;
        rightLeg.xRot = flying ? 0.9f : Mth.sin(walk) * 0.7f * speed;
        leftLeg.xRot = flying ? 0.9f : -Mth.sin(walk) * 0.7f * speed;
        float sway = Mth.sin(age * 0.11f);
        tail1.yRot = sway * 0.2f;
        tail2.yRot = Mth.sin(age * 0.11f - 1f) * 0.3f;
        tail3.yRot = Mth.sin(age * 0.11f - 2f) * 0.4f;
        head.y += Mth.sin(age * 0.09f) * 0.8f;
        head.yRot = state.yRot * Mth.DEG_TO_RAD * 0.6f;
        jaw.xRot = 0.12f + Mth.sin(age * 0.1f) * 0.06f;
        neck.zRot = sway * 0.03f;
        if (pose == Pose.ROARING) {
            head.xRot = -0.55f;
            jaw.xRot = 0.8f;
            rightArm.zRot = 0.7f;
            leftArm.zRot = -0.7f;
        } else if (pose == Pose.SPIN_ATTACK) {
            head.xRot = 0.35f;
            jaw.xRot = 0.7f;
        }
        if (state.deathTime > 0) {
            float t = Math.min(1f, state.deathTime / 14f);
            rightArm.zRot = -0.5f * t;
            leftArm.zRot = 0.5f * t;
            head.xRot = 0.5f * t;
            jaw.xRot = 0.6f * t;
        }
    }
}
