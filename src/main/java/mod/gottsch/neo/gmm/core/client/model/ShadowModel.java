package mod.gottsch.neo.gmm.core.client.model;

import net.minecraft.client.renderer.rendertype.RenderTypes;
import mod.gottsch.neo.gmm.core.client.renderer.state.GMMRenderState;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import mod.gottsch.neo.gmm.core.GMM;
import mod.gottsch.neo.gmm.core.client.model.attribute.Rotation;

import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Mob;

/**
 * @author Mark Gottschling on Apr 12, 2022
 *
 * @param <T>
 */
public class ShadowModel<T extends Mob> extends HumanoidModel<GMMRenderState> {

	public static final ModelLayerLocation LAYER_LOCATION = new ModelLayerLocation(Identifier.fromNamespaceAndPath(GMM.MOD_ID, "shadow_model"), "main");

	public ModelPart leftHip;
	public ModelPart rightHip;
	protected Rotation rightArmRots;
	protected Rotation leftArmRots;

	protected Rotation rightHipRots;
	protected Rotation leftHipRots;

	public ShadowModel(ModelPart root) {
		super(root, RenderTypes::entityTranslucent);

		this.leftHip = leftLeg.getChild("leftHip");
		this.rightHip = rightLeg.getChild("rightHip");

		rightArmRots = new Rotation(this.rightArm);
		leftArmRots = new Rotation(this.leftArm);
		rightHipRots = new Rotation(this.rightHip);
		leftHipRots = new Rotation(this.leftHip);
		GMMModels.drawOnly(root, head, body, leftArm, rightArm, rightLeg, leftLeg);
		// 1.21.1 never drew the hat; in 26.1 it is under the head
		this.hat.visible = false;
	}

	public static LayerDefinition createBodyLayer() {
		MeshDefinition meshdefinition = HumanoidModel.createMesh(CubeDeformation.NONE, 0.0F);

		PartDefinition partdefinition = meshdefinition.getRoot();

		// overwrite base body parts
		PartDefinition head = partdefinition.addOrReplaceChild("head", CubeListBuilder.create().texOffs(0, 0).addBox(-4.0F, -8.0F, -4.0F, 8.0F, 8.0F, 8.0F, new CubeDeformation(0.0F)), PartPose.offset(0.0F, 0.0F, 0.0F));

		PartDefinition body = partdefinition.addOrReplaceChild("body", CubeListBuilder.create().texOffs(0, 17).addBox(-4.0F, 0.0F, -2.0F, 8.0F, 12.0F, 4.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.3927F, 0.0F, 0.0F));

		PartDefinition right_arm = partdefinition.addOrReplaceChild("right_arm", CubeListBuilder.create().texOffs(0, 34).addBox(-3.0F, -2.0F, -2.0F, 4.0F, 12.0F, 4.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(-5.0F, 2.0F, 0.0F, -0.9599F, 0.0F, 0.0F));

		PartDefinition left_arm = partdefinition.addOrReplaceChild("left_arm", CubeListBuilder.create().texOffs(17, 34).addBox(-1.0F, -2.0F, -2.0F, 4.0F, 12.0F, 4.0F, new CubeDeformation(0.0F)), PartPose.offsetAndRotation(5.0F, 2.0F, 0.0F, -0.8727F, 0.0F, 0.0F));

		PartDefinition right_leg = partdefinition.addOrReplaceChild("right_leg", CubeListBuilder.create(), PartPose.offsetAndRotation(-2.0F, 0.0F, 0.0F, 0.3927F, 0.0F, 0.0F));

		PartDefinition rightHip = right_leg.addOrReplaceChild("rightHip", CubeListBuilder.create().texOffs(25, 17).addBox(-2.0F, 0.0F, -2.0F, 4.0F, 12.0F, 4.0F, new CubeDeformation(0.0F)), PartPose.offset(0.0F, 12.0F, 0.0F));

		PartDefinition left_leg = partdefinition.addOrReplaceChild("left_leg", CubeListBuilder.create(), PartPose.offsetAndRotation(2.0F, 0.0F, 0.0F, 0.3927F, 0.0F, 0.0F));

		PartDefinition leftHip = left_leg.addOrReplaceChild("leftHip", CubeListBuilder.create().texOffs(33, 0).addBox(-2.0F, 0.0F, -2.0F, 4.0F, 12.0F, 4.0F, new CubeDeformation(0.0F)), PartPose.offset(0.0F, 12.0F, 0.0F));

		return LayerDefinition.create(meshdefinition, 64, 64);
	}

    /** The state being drawn; set by {@link #setupAnim(GMMRenderState)}. */
    protected GMMRenderState state;
    /** 1.21.1's attack swing and riding flag, from the state. */
    protected float attackTime;
    protected boolean riding;

    /**
     * 26.1 poses a model from a render state. gmm's models still read the mob, which the state
     * carries, so this hands the state's values to 1.21.1's {@code setupAnim}.
     */
    @Override
    public void setupAnim(GMMRenderState state) {
        this.state = state;
        this.attackTime = state.attackTime;
        this.riding = state.isPassenger;
        this.resetPose();
        T entity = state.entity();
        this.prepareMobModel(entity, state.walkAnimationPos, state.walkAnimationSpeed, state.partialTick);
        this.setupAnim(entity, state.walkAnimationPos, state.walkAnimationSpeed, state.ageInTicks, state.yRot, state.xRot);
    }

    /** 1.21.1's hook before posing; nothing by default. */
    protected void prepareMobModel(T entity, float limbSwing, float limbSwingAmount, float partialTick) {
    }

	public void setupAnim(T entity, float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw, float headPitch) {
		// head
		this.head.yRot = netHeadYaw * ((float)Math.PI / 180F);
		this.head.xRot = headPitch * ((float)Math.PI / 180F);

		// reset arm rotations before bobbing, because bobbing is an addition to current rotation
		resetArm(rightArm, rightArmRots);
		resetArm(leftArm, leftArmRots);

		this.leftHip.xRot = leftHipRots.x();
		this.rightHip.xRot = rightHipRots.x();

		// bob the arms
		bobModelPart(this.rightArm, ageInTicks, 1.0F);
		bobModelPart(this.leftArm, ageInTicks, -1.0F);
		bobModelPart(this.rightHip, ageInTicks, 1.0F);
		bobModelPart(this.leftHip, ageInTicks, -1.0F);

		setupAttackAnimation(this.state);
	}

	public void resetArm(ModelPart part, Rotation rotations) {
		part.xRot = rotations.x();
		part.yRot = rotations.y();
		part.zRot = rotations.z();
	}

	/**
	 *
	 * @param part
	 * @param age
	 * @param direction
	 */
	public static void bobModelPart(ModelPart part, float age, float direction) {
		part.xRot += direction * (Mth.cos(age * /*0.09F*/ 0.15F) * 0.15F + 0.05F);
	}


}
