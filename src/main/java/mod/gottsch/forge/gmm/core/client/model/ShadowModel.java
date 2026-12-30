package mod.gottsch.forge.gmm.core.client.model;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import mod.gottsch.forge.gmm.core.GMM;
import mod.gottsch.forge.gmm.core.entity.monster.Shadow;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;

/**
 * A shadow with nothing to cast it: every part is a flat sheet facing the same way, so from the side there
 * is next to nothing to see. It does not step: it leans into its way and its legs, cut into short lengths, trail and
 * ripple behind it like cloth in the wind. The model holds both variants, on legs and floating, and draws whichever
 * the entity is.
 *
 * @author Mark Gottschling on Apr 12, 2022
 */
public class ShadowModel<T extends Shadow> extends EntityModel<T> {
    public static final ModelLayerLocation LAYER_LOCATION = new ModelLayerLocation(new ResourceLocation(GMM.MOD_ID, "shadow_model"), "main");

    private final ModelPart root;
    private final ModelPart head;
    private final ModelPart rightArm;
    private final ModelPart leftArm;
    private final ModelPart floatingBody;
    private final ModelPart leggedBody;
    /** From the top down. */
    private final ModelPart[] hem;
    private final ModelPart[] rightLeg;
    private final ModelPart[] leftLeg;
    private float opacity = 1.0F;

    public ShadowModel(ModelPart root) {
        super(RenderType::entityTranslucentCull);
        this.root = root;
        this.head = root.getChild("head");
        this.rightArm = root.getChild("right_arm");
        this.leftArm = root.getChild("left_arm");
        this.floatingBody = root.getChild("floating_body");
        this.leggedBody = root.getChild("legged_body");
        this.hem = lengths(root, "hem", 3);
        this.rightLeg = lengths(root, "right_leg", 4);
        this.leftLeg = lengths(root, "left_leg", 4);
    }

    private static ModelPart[] lengths(ModelPart root, String name, int count) {
        ModelPart[] lengths = new ModelPart[count];
        lengths[0] = root.getChild(name);
        for (int i = 1; i < count; i++) {
            lengths[i] = lengths[i - 1].getChild(name + (i + 1));
        }
        return lengths;
    }

    public static LayerDefinition createBodyLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        PartDefinition hem = root.addOrReplaceChild("hem", CubeListBuilder.create()
                .texOffs(0, 34).addBox(-6.0F, 0.0F, 0.0F, 12.0F, 5.0F, 0.0F), PartPose.offset(0.0F, 10.0F, 0.1F));
        PartDefinition hem2 = hem.addOrReplaceChild("hem2", CubeListBuilder.create()
                .texOffs(0, 39).addBox(-6.0F, 0.0F, 0.0F, 12.0F, 5.0F, 0.0F), PartPose.offset(0.0F, 5.0F, 0.0F));
        hem2.addOrReplaceChild("hem3", CubeListBuilder.create()
                .texOffs(0, 44).addBox(-6.0F, 0.0F, 0.0F, 12.0F, 4.0F, 0.0F), PartPose.offset(0.0F, 5.0F, 0.0F));
        PartDefinition right_leg = root.addOrReplaceChild("right_leg", CubeListBuilder.create()
                .texOffs(24, 34).addBox(-3.0F, 0.0F, 0.0F, 6.0F, 4.0F, 0.0F), PartPose.offsetAndRotation(-2.0F, 8.0F, 0.1F, 0.0F, 0.0F, 0.08F));
        PartDefinition right_leg2 = right_leg.addOrReplaceChild("right_leg2", CubeListBuilder.create()
                .texOffs(24, 38).addBox(-3.0F, 0.0F, 0.0F, 6.0F, 4.0F, 0.0F), PartPose.offset(0.0F, 4.0F, 0.0F));
        PartDefinition right_leg3 = right_leg2.addOrReplaceChild("right_leg3", CubeListBuilder.create()
                .texOffs(24, 42).addBox(-3.0F, 0.0F, 0.0F, 6.0F, 4.0F, 0.0F), PartPose.offset(0.0F, 4.0F, 0.0F));
        right_leg3.addOrReplaceChild("right_leg4", CubeListBuilder.create()
                .texOffs(24, 46).addBox(-3.0F, 0.0F, 0.0F, 6.0F, 4.0F, 0.0F), PartPose.offset(0.0F, 4.0F, 0.0F));
        PartDefinition left_leg = root.addOrReplaceChild("left_leg", CubeListBuilder.create()
                .texOffs(36, 34).addBox(-3.0F, 0.0F, 0.0F, 6.0F, 4.0F, 0.0F), PartPose.offsetAndRotation(2.0F, 8.0F, 0.1F, 0.0F, 0.0F, -0.08F));
        PartDefinition left_leg2 = left_leg.addOrReplaceChild("left_leg2", CubeListBuilder.create()
                .texOffs(36, 38).addBox(-3.0F, 0.0F, 0.0F, 6.0F, 4.0F, 0.0F), PartPose.offset(0.0F, 4.0F, 0.0F));
        PartDefinition left_leg3 = left_leg2.addOrReplaceChild("left_leg3", CubeListBuilder.create()
                .texOffs(36, 42).addBox(-3.0F, 0.0F, 0.0F, 6.0F, 4.0F, 0.0F), PartPose.offset(0.0F, 4.0F, 0.0F));
        left_leg3.addOrReplaceChild("left_leg4", CubeListBuilder.create()
                .texOffs(36, 46).addBox(-3.0F, 0.0F, 0.0F, 6.0F, 4.0F, 0.0F), PartPose.offset(0.0F, 4.0F, 0.0F));
        root.addOrReplaceChild("floating_body", CubeListBuilder.create()
                .texOffs(0, 16).addBox(-6.0F, -2.0F, 0.0F, 12.0F, 16.0F, 0.0F), PartPose.offset(0.0F, 0.0F, 0.0F));
        root.addOrReplaceChild("legged_body", CubeListBuilder.create()
                .texOffs(24, 20).addBox(-6.0F, -2.0F, 0.0F, 12.0F, 11.0F, 0.0F), PartPose.offset(0.0F, 0.0F, 0.0F));
        root.addOrReplaceChild("head", CubeListBuilder.create()
                .texOffs(0, 0).addBox(-5.0F, -10.0F, 0.0F, 10.0F, 11.0F, 0.0F), PartPose.offset(0.0F, 0.0F, -0.1F));
        root.addOrReplaceChild("right_arm", CubeListBuilder.create()
                .texOffs(32, 0).addBox(-4.0F, -1.0F, 0.0F, 6.0F, 19.0F, 0.0F), PartPose.offsetAndRotation(-6.0F, 1.0F, -0.2F, 0.0F, 0.0F, 0.3F));
        root.addOrReplaceChild("left_arm", CubeListBuilder.create()
                .texOffs(48, 0).addBox(-2.0F, -1.0F, 0.0F, 6.0F, 19.0F, 0.0F), PartPose.offsetAndRotation(6.0F, 1.0F, -0.2F, 0.0F, 0.0F, -0.3F));
        return LayerDefinition.create(mesh, 64, 64);
    }

    @Override
    public void prepareMobModel(T entity, float limbSwing, float limbSwingAmount, float partialTick) {
        this.opacity = entity.getFade(partialTick) * entity.getOpacity(partialTick);
    }

    @Override
    public void setupAnim(T entity, float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw, float headPitch) {
        this.root.getAllParts().forEach(ModelPart::resetPose);
        boolean legs = entity.hasLegs();
        this.floatingBody.visible = this.hem[0].visible = !legs;
        this.leggedBody.visible = this.rightLeg[0].visible = this.leftLeg[0].visible = legs;

        float stride = Math.min(limbSwingAmount, 1.0F);
        // it leans about the neck, so this moves it back over where it stands
        float lean = stride * 0.35F;
        this.root.xRot = lean;
        this.root.z = -Mth.sin(lean) * 10.0F;
        flutter(this.rightLeg, ageInTicks, 0.0F, stride);
        flutter(this.leftLeg, ageInTicks, 1.7F, stride);
        flutter(this.hem, ageInTicks, 0.8F, stride);

        float sway = Mth.sin(ageInTicks * 0.09F) * 0.05F;
        this.head.zRot = -sway;
        this.head.xRot = -lean * 0.6F; // it keeps looking ahead
        this.rightArm.zRot += sway;
        this.leftArm.zRot += sway;
        this.rightArm.xRot = stride * 0.2F + Mth.sin(ageInTicks * 0.25F) * 0.06F * stride;
        this.leftArm.xRot = stride * 0.2F + Mth.sin(ageInTicks * 0.25F + 1.7F) * 0.06F * stride;
        if (this.attackTime > 0.0F) {
            // both claws go up and come down
            float reach = Mth.sin(this.attackTime * Mth.PI) * 1.9F;
            this.rightArm.zRot += reach;
            this.leftArm.zRot -= reach;
        }
        if (!legs) {
            float bob = Mth.sin(ageInTicks * 0.08F) * 0.8F - 0.8F;
            this.head.y += bob;
            this.rightArm.y += bob;
            this.leftArm.y += bob;
            this.floatingBody.y += bob;
            this.hem[0].y += bob;
        }
    }

    /** A ripple that runs down the lengths, wider the lower it gets. Standing still it barely stirs. */
    private static void flutter(ModelPart[] lengths, float age, float phase, float stride) {
        float reach = 0.03F + 0.17F * stride;
        for (int i = 0; i < lengths.length; i++) {
            // slow at rest and quick on the move, blended, as one changing speed would make it jump
            float wave = Mth.lerp(stride, Mth.sin(age * 0.12F + phase - i * 1.1F), Mth.sin(age * 0.6F + phase - i * 1.1F));
            lengths[i].xRot = stride * 0.09F + wave * reach * (0.5F + 0.35F * i);
        }
    }

    @Override
    public void renderToBuffer(PoseStack poseStack, VertexConsumer consumer, int packedLight, int packedOverlay, float red, float green, float blue, float alpha) {
        this.root.render(poseStack, consumer, packedLight, packedOverlay, red, green, blue, alpha * this.opacity);
    }
}
