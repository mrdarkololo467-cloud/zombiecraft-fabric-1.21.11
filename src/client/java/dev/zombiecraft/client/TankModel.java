package dev.zombiecraft.client;

import dev.zombiecraft.ZombieCraft;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.util.Mth;

/** Hull, tracks with turning wheels, a turning turret with cannon and machine gun, skulls and spikes. */
public class TankModel extends EntityModel<TankRenderState> {
    public static final ModelLayerLocation LAYER = new ModelLayerLocation(ZombieCraft.id("tank"), "main");
    private static final int WHEELS = 5;
    private static final int ARMOR = 0;
    private static final int STEEL = 1;
    private static final int BONE = 2;
    private static final int EMBER = 3;
    private static int count;

    private final ModelPart turret;
    private final ModelPart cannon;
    private final ModelPart gun;
    private final ModelPart sea;
    private final ModelPart propeller;
    private final ModelPart[] wheels = new ModelPart[WHEELS * 2];

    public TankModel(ModelPart root) {
        super(root);
        this.turret = root.getChild("turret");
        this.cannon = turret.getChild("cannon");
        this.gun = turret.getChild("gun");
        this.sea = root.getChild("sea");
        this.propeller = sea.getChild("propeller");
        for (int i = 0; i < wheels.length; i++) wheels[i] = root.getChild("wheel" + i);
    }

    private static void box(PartDefinition part, int material, float x, float y, float z, float w, float h, float d) {
        part.addOrReplaceChild("b" + count++, CubeListBuilder.create()
                .texOffs(material % 2 * 256, material / 2 * 256).addBox(x, y, z, w, h, d), PartPose.ZERO);
    }

    private static void turned(PartDefinition part, int material, PartPose pose, float x, float y, float z, float w, float h, float d) {
        part.addOrReplaceChild("b" + count++, CubeListBuilder.create()
                .texOffs(material % 2 * 256, material / 2 * 256).addBox(x, y, z, w, h, d), pose);
    }

    private static PartDefinition group(PartDefinition part, String name, float x, float y, float z) {
        return part.addOrReplaceChild(name, CubeListBuilder.create(), PartPose.offset(x, y, z));
    }

    private static void skull(PartDefinition part, float x, float y, float z) {
        box(part, BONE, x - 3, y - 3, z - 2, 6, 5, 3);
        box(part, BONE, x - 2, y + 2, z - 2, 4, 2, 2);
        box(part, EMBER, x - 2, y - 1.5f, z - 2.3f, 1.5f, 1.5f, 0.5f);
        box(part, EMBER, x + 0.5f, y - 1.5f, z - 2.3f, 1.5f, 1.5f, 0.5f);
        box(part, STEEL, x - 0.5f, y + 0.4f, z - 2.2f, 1, 1.2f, 0.3f);
    }

    // model space: y grows downwards, the ground is at 24 and the front is towards -z
    public static LayerDefinition create() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();

        PartDefinition hull = group(root, "hull", 0, 0, 0);
        box(hull, ARMOR, -15, 9, -26, 30, 10, 52);
        box(hull, ARMOR, -13, 7, -20, 26, 2, 44);
        box(hull, STEEL, -12, 19, -24, 24, 2, 48);
        // sloped nose and a plough of teeth
        turned(hull, ARMOR, PartPose.offsetAndRotation(0, 10, -26, 0.75f, 0, 0), -15, 0, -1, 30, 12, 3);
        turned(hull, STEEL, PartPose.offsetAndRotation(0, 19, -31, -0.5f, 0, 0), -17, 0, -2, 34, 4, 2);
        for (int i = -3; i <= 3; i++) {
            turned(hull, BONE, PartPose.offsetAndRotation(i * 5f, 20, -32, -0.35f, 0, 0), -1, -1, -6, 2, 2, 7);
        }
        skull(hull, 0, 13, -30);
        // glowing vents, exhaust stacks and back armour
        for (int i = 0; i < 4; i++) box(hull, EMBER, -9 + i * 5, 8.6f, 18, 3, 0.6f, 7);
        box(hull, EMBER, -15.3f, 14, -8, 0.4f, 2, 16);
        box(hull, EMBER, 14.9f, 14, -8, 0.4f, 2, 16);
        for (int s = -1; s <= 1; s += 2) {
            box(hull, STEEL, s * 13 - 2.5f, -1, 25, 5, 14, 5);
            box(hull, EMBER, s * 13 - 1.5f, -1.6f, 26, 3, 0.8f, 3);
            box(hull, STEEL, s * 13 - 3, 1, 24.5f, 6, 2, 6);
            // side skirts with spikes
            box(hull, ARMOR, s < 0 ? -25.5f : 23.5f, 9, -27, 2, 5, 54);
            for (int i = 0; i < 7; i++) {
                box(hull, BONE, s < 0 ? -30 : 25.5f, 10.5f, -24 + i * 8, 4.5f, 1.5f, 1.5f);
                box(hull, STEEL, s < 0 ? -26 : 25, 9.5f, -25 + i * 8, 1, 3.5f, 3.5f);
            }
            // side hatches for the window shooters
            box(hull, STEEL, s * 19 - 5, 6, 10, 10, 2, 11);
            box(hull, ARMOR, s < 0 ? -25 : 23, 0, 10, 2, 7, 11);
        }
        // driver hatch
        box(hull, STEEL, 4, 6, -23, 12, 2, 10);
        turned(hull, ARMOR, PartPose.offsetAndRotation(10, 6, -24, -0.4f, 0, 0), -6, -4, 0, 12, 4, 1.5f);

        for (int s = 0; s < 2; s++) {
            float x = s == 0 ? -24 : 15;
            PartDefinition track = group(root, "track" + s, 0, 0, 0);
            box(track, STEEL, x, 13, -28, 9, 2, 56);
            box(track, STEEL, x, 22, -26, 9, 2, 52);
            turned(track, STEEL, PartPose.offsetAndRotation(0, 14, -28, 0.75f, 0, 0), x, 0, -1, 9, 12, 2);
            turned(track, STEEL, PartPose.offsetAndRotation(0, 14, 28, -0.75f, 0, 0), x, 0, -1, 9, 12, 2);
            for (int i = 0; i < 14; i++) {
                box(track, STEEL, x - 0.5f, 12.3f, -27 + i * 4, 10, 0.8f, 2);
                box(track, STEEL, x - 0.5f, 23.4f, -26 + i * 4, 10, 0.8f, 2);
            }
            for (int w = 0; w < WHEELS; w++) {
                PartDefinition wheel = group(root, "wheel" + (s * WHEELS + w), x + 4.5f, 18.5f, -20 + w * 10);
                box(wheel, ARMOR, -4, -3.5f, -3.5f, 8, 7, 7);
                turned(wheel, ARMOR, PartPose.rotation(Mth.PI / 4, 0, 0), -3.8f, -3.5f, -3.5f, 7.6f, 7, 7);
                box(wheel, BONE, -4.6f, -1, -1, 9.2f, 2, 2);
                box(wheel, STEEL, -4.3f, -3.6f, -0.6f, 8.6f, 7.2f, 1.2f);
            }
        }

        PartDefinition turret = group(root, "turret", 0, 7, 4);
        box(turret, ARMOR, -12, -10, -12, 24, 10, 22);
        box(turret, ARMOR, -10, -12, -9, 20, 2, 16);
        turned(turret, ARMOR, PartPose.offsetAndRotation(0, -10, -12, 0.6f, 0, 0), -11, 0, -1, 22, 11, 2);
        skull(turret, -7, -6, -13);
        skull(turret, 7, -6, -13);
        for (int s = -1; s <= 1; s += 2) {
            box(turret, STEEL, s * 12 - 1, -8, -8, 2, 6, 14);
            for (int i = 0; i < 3; i++) {
                turned(turret, BONE, PartPose.offsetAndRotation(s * 12, -9, -7 + i * 7, 0, 0, s * 0.7f), -0.8f, -7, -0.8f, 1.6f, 7, 1.6f);
            }
        }
        // ammunition boxes, a rear basket and a banner pole
        box(turret, STEEL, -10, -8, 10, 20, 7, 5);
        box(turret, EMBER, -7, -6, 14.8f, 3, 2, 0.4f);
        box(turret, STEEL, 9, -30, 12, 1, 20, 1);
        box(turret, EMBER, 10, -30, 12.2f, 9, 6, 0.4f);
        skull(turret, 9.5f, -32, 13);

        PartDefinition cannon = group(turret, "cannon", 0, -5, -12);
        box(cannon, STEEL, -5, -4, -4, 10, 8, 5);
        box(cannon, ARMOR, -2.5f, -2.5f, -34, 5, 5, 31);
        box(cannon, STEEL, -3.5f, -3.5f, -22, 7, 7, 5);
        box(cannon, STEEL, -4, -4, -40, 8, 8, 7);
        box(cannon, EMBER, -1.5f, -1.5f, -40.3f, 3, 3, 0.5f);
        for (int s = -1; s <= 1; s += 2) box(cannon, BONE, s * 4 - 0.5f, -1, -41, 1, 2, 5);

        PartDefinition gun = group(turret, "gun", -5, -12, -2);
        box(gun, STEEL, -1.5f, -3, -1.5f, 3, 3, 3);
        box(gun, ARMOR, -2, -6, -3, 4, 3, 7);
        box(gun, STEEL, -0.8f, -5.5f, -16, 1.6f, 1.6f, 13);
        box(gun, STEEL, -4, -8, -3.5f, 8, 5, 0.8f);
        box(gun, EMBER, 2, -5.5f, -1, 2, 2.5f, 4);

        // only the amphibious tank shows these: floats, a snorkel and a propeller
        PartDefinition sea = group(root, "sea", 0, 0, 0);
        for (int s = -1; s <= 1; s += 2) {
            box(sea, ARMOR, s < 0 ? -31 : 25, 14, -24, 6, 8, 48);
            turned(sea, ARMOR, PartPose.offsetAndRotation(s * 28, 14, -24, 0.7f, 0, 0), -3, 0, -1, 6, 10, 2);
            box(sea, EMBER, s < 0 ? -31.3f : 30.9f, 17, -14, 0.4f, 2, 28);
        }
        box(sea, STEEL, -13, -12, 20, 3, 20, 3);
        box(sea, STEEL, -13, -12, 16, 3, 3, 4);
        box(sea, STEEL, -2, 15, 26, 4, 3, 5);
        PartDefinition propeller = group(sea, "propeller", 0, 16.5f, 32);
        box(propeller, BONE, -7, -1, 0, 14, 2, 1);
        box(propeller, BONE, -1, -7, 0, 2, 14, 1);
        box(propeller, STEEL, -1.5f, -1.5f, -1, 3, 3, 3);

        return LayerDefinition.create(mesh, 512, 512);
    }

    @Override
    public void setupAnim(TankRenderState state) {
        super.setupAnim(state);
        turret.yRot = state.turretYaw * Mth.DEG_TO_RAD;
        cannon.xRot = Mth.clamp(state.cannonPitch, -22f, 8f) * Mth.DEG_TO_RAD;
        gun.yRot = state.gunYaw * Mth.DEG_TO_RAD;
        gun.xRot = Mth.clamp(state.gunPitch, -50f, 20f) * Mth.DEG_TO_RAD;
        float roll = state.walkAnimationPos * 1.4f;
        for (ModelPart wheel : wheels) wheel.xRot = roll;
        sea.visible = state.amphibious;
        propeller.zRot = roll * 2f + state.ageInTicks * 0.2f;
    }
}
