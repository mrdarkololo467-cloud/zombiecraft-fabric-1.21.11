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
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;

/** Tripod, pedestal and a rotating twin barrel head. */
public class TurretModel extends EntityModel<LivingEntityRenderState> {
    public static final ModelLayerLocation LAYER = new ModelLayerLocation(ZombieCraft.id("turret"), "main");
    private final ModelPart head;

    public TurretModel(ModelPart root) {
        super(root);
        this.head = root.getChild("head");
    }

    // texture bands: 0 gun metal, 32 black steel, 64 brass, 96 red glow
    private static CubeListBuilder box(int band, float x, float y, float z, float w, float h, float d) {
        return CubeListBuilder.create().texOffs(0, band).addBox(x, y, z, w, h, d);
    }

    public static LayerDefinition create() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        int n = 0;
        // feet and legs
        for (int i = 0; i < 4; i++) {
            PartDefinition leg = root.addOrReplaceChild("leg" + i, CubeListBuilder.create(),
                    PartPose.offsetAndRotation(0, 14, 0, 0, (float) (Math.PI / 4 + i * Math.PI / 2), 0));
            leg.addOrReplaceChild("upper", box(0, -1.5f, -1, 1, 3, 3, 6), PartPose.rotation(-0.55f, 0, 0));
            leg.addOrReplaceChild("lower", box(32, -1, 2, 7, 2, 7, 2), PartPose.ZERO);
            leg.addOrReplaceChild("foot", box(0, -2.5f, 9, 5.5f, 5, 1, 5), PartPose.ZERO);
            leg.addOrReplaceChild("bolt", box(64, -0.5f, 8.4f, 8, 1, 1, 1), PartPose.ZERO);
        }
        // pedestal
        root.addOrReplaceChild("column", box(32, -2.5f, 8, -2.5f, 5, 9, 5), PartPose.ZERO);
        root.addOrReplaceChild("collar", box(0, -4, 7, -4, 8, 2, 8), PartPose.ZERO);
        root.addOrReplaceChild("ring", box(64, -3, 15, -3, 6, 1, 6), PartPose.ZERO);
        root.addOrReplaceChild("swivel", box(32, -3, 5, -3, 6, 2, 6), PartPose.ZERO);

        PartDefinition head = root.addOrReplaceChild("head", CubeListBuilder.create(), PartPose.offset(0, 1, 0));
        head.addOrReplaceChild("body", box(0, -5, -5, -6, 10, 9, 14), PartPose.ZERO);
        head.addOrReplaceChild("top", box(32, -4, -6.5f, -4, 8, 2, 10), PartPose.ZERO);
        head.addOrReplaceChild("rear", box(32, -3, -3, 8, 6, 6, 2), PartPose.ZERO);
        head.addOrReplaceChild("drum", box(64, 5, -3, -3, 5, 7, 8), PartPose.ZERO);
        head.addOrReplaceChild("drumcap", box(32, 10, -2, -2, 1, 5, 6), PartPose.ZERO);
        head.addOrReplaceChild("feed", box(64, 4, -4, -2, 3, 2, 5), PartPose.ZERO);
        head.addOrReplaceChild("shield_left", box(0, -11, -7, -7, 5, 12, 1), PartPose.ZERO);
        head.addOrReplaceChild("shield_right", box(0, 6, -7, -7, 5, 12, 1), PartPose.ZERO);
        head.addOrReplaceChild("shield_top", box(32, -6, -7, -7, 12, 2, 1), PartPose.ZERO);
        for (float x : new float[]{-4f, 2f}) {
            String s = x < 0 ? "l" : "r";
            head.addOrReplaceChild("sleeve_" + s, box(32, x - 0.5f, -1, -13, 3, 3, 7), PartPose.ZERO);
            head.addOrReplaceChild("barrel_" + s, box(0, x, -0.5f, -22, 2, 2, 10), PartPose.ZERO);
            head.addOrReplaceChild("brake_" + s, box(32, x - 0.5f, -1, -24, 3, 3, 2), PartPose.ZERO);
        }
        head.addOrReplaceChild("sight", box(32, -1.5f, -10, -3, 3, 4, 6), PartPose.ZERO);
        head.addOrReplaceChild("lens", box(96, -1, -9.5f, -3.6f, 2, 2, 1), PartPose.ZERO);
        head.addOrReplaceChild("antenna", box(32, -4.5f, -14, 5, 1, 9, 1), PartPose.ZERO);
        head.addOrReplaceChild("beacon", box(96, -5, -15.5f, 4.5f, 2, 2, 2), PartPose.ZERO);
        return LayerDefinition.create(mesh, 128, 128);
    }

    @Override
    public void setupAnim(LivingEntityRenderState state) {
        super.setupAnim(state);
        head.yRot = state.yRot * ((float) Math.PI / 180f);
        head.xRot = state.xRot * ((float) Math.PI / 180f);
    }
}
