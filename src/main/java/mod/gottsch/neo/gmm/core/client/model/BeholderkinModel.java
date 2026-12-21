package mod.gottsch.neo.gmm.core.client.model;

import net.minecraft.world.entity.LivingEntity;
import mod.gottsch.neo.gmm.core.client.renderer.state.GMMRenderState;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;

import java.util.function.Function;

/**
 * Generalized from Dungeon Denizens.
 *
 * @author Mark Gottschling on 7/1/2026
 *
 * @param <T>
 */
public abstract class BeholderkinModel<T extends LivingEntity> extends EntityModel<GMMRenderState> {

    public BeholderkinModel(ModelPart root) {
        super(root);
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

    /** Poses the model for {@code entity}, as 1.21.1's {@code EntityModel.setupAnim} did. */
    public abstract void setupAnim(T entity, float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw, float headPitch);

    public BeholderkinModel(ModelPart root, Function<Identifier, RenderType> renderType) {
        super(root, renderType);
    }

    public void setRestrictedEyeRotations(float netYaw, float pitch, float minYaw, float maxYaw, float minPitch, float maxPitch) {
        // reset head
        getEye().xRot = getBody().xRot;

        if (netYaw < 0) {
            getEye().yRot = Math.max(minYaw, netYaw) * ((float)Math.PI / 180F);
        }
        else {
            getEye().yRot = Math.min(maxYaw, netYaw) * ((float)Math.PI / 180F);
        }

        if (pitch < 0) {
            getEye().xRot = Math.max(minPitch, pitch) * ((float)Math.PI / 180F);
        }
        else {
            getEye().xRot = Math.min(maxPitch, pitch) * ((float)Math.PI / 180F);
        }
    }

    public void resetTopEyeStalk(ModelPart eyeStalk, float xRot, float zRot) {
        eyeStalk.xRot = xRot;
        eyeStalk.zRot = zRot;
    }

    public void resetSideEyeStalk(ModelPart eyeStalk, float yRot, float zRot) {
        eyeStalk.yRot = yRot;
        eyeStalk.zRot = zRot;
    }

    public void bobTopEyeStalk(ModelPart stalk, ModelPart eye, float age, float radians, float direction, int stalkOffset, float stalkSpeed) {
        stalk.xRot += direction * (Mth.cos((age + stalkOffset) * stalkSpeed) * radians + 0.05F);
        stalk.zRot += direction * (Mth.cos((age + stalkOffset) * stalkSpeed) * radians + 0.05F);

        float eyeSpeed = 0.1F;
        eye.yRot = -direction * (Mth.cos((age + stalkOffset) * eyeSpeed) * 0.3490659F + 0.05F);
    }

    public void bobSideEyeStalk(ModelPart stalk, ModelPart eye, float age, float radians, float direction, int stalkOffset, float stalkSpeed, float eyeDirection) {
        stalk.yRot += direction * (Mth.sin((age + stalkOffset) * stalkSpeed) * radians + 0.05F);
        stalk.zRot += direction * (Mth.sin((age + stalkOffset) * stalkSpeed) *  radians + 0.05F);

        float eyeSpeed = 0.1F;
        eye.yRot = eyeDirection * (Mth.cos((age + stalkOffset) * eyeSpeed) * 0.3490659F + 0.05F);
    }

    public void bobMouthPart(ModelPart mouth, float age, float speed, float radians) {
        mouth.xRot -= Mth.cos(age * speed) * radians + 0.05F;
    }

    public abstract ModelPart getBody();
    public abstract ModelPart getEye();
}
