package mod.gottsch.neo.gmm.core.client.model;

import net.minecraft.world.entity.LivingEntity;
import mod.gottsch.neo.gmm.core.client.renderer.state.GMMRenderState;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;

import java.util.Optional;
import java.util.function.Function;

/**
 * @author by Mark Gottschling on 11/6/2025
 */
public abstract class HumanlikeModel<T extends LivingEntity> extends EntityModel<GMMRenderState> implements IHumanlikeModel {

    public HumanlikeModel(ModelPart root) {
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

    public HumanlikeModel(ModelPart root, Function<Identifier, RenderType> renderType) {
        super(root, renderType);
    }

    public abstract void resetSwing(T entity);

    public Optional<ModelPart> getAttackArm() {
        return getRightArm();
    }

    /**
     * from vanilla
     * @param entity
     * @param age
     */
    protected void setupAttackAnimation(T entity, float age) {
        resetSwing(entity);
        if (!(this.attackTime <= 0.0F)) {
            getAttackArm().ifPresent(attachArm -> {
                float f = this.attackTime;
                getBody().ifPresent(body -> {
                    body.yRot = Mth.sin(Mth.sqrt(f) * ((float)Math.PI * 2F)) * 0.2F;
                    getLeftArm().ifPresent(leftArm -> {
                        if (attachArm == leftArm) {
                            body.yRot *= -1.0F;
                        }
                    });
                });
            });

            getRightArm().ifPresent(rightArm -> {
                getBody().ifPresent(body -> {
                    rightArm.z = Mth.sin(body.yRot) * 5.0F;
                    rightArm.x = -Mth.cos(body.yRot) * 5.0F;
                    rightArm.yRot += body.yRot;
                });
            });

            getLeftArm().ifPresent(leftArm -> {
                getBody().ifPresent(body -> {
                    leftArm.z = -Mth.sin(body.yRot) * 5.0F;
                    leftArm.x = Mth.cos(body.yRot) * 5.0F;
                    leftArm.yRot += body.yRot;
                    leftArm.xRot += body.yRot;
                });
            });

            float f = 1.0F - this.attackTime;
            f *= f;
            f *= f;
            f = 1.0F - f;
            float f1 = Mth.sin(f * (float)Math.PI);
            getAttackArm().ifPresent(attackArm -> {
                getHead().ifPresent(head -> {
                    float f2 = Mth.sin(this.attackTime * (float)Math.PI) * -(head.xRot - 0.7F) * 0.75F;
                    attackArm.xRot = (float)((double)attackArm.xRot - ((double)f1 * 1.2D + (double)f2));
                    getBody().ifPresent(body -> attackArm.yRot += body.yRot * 2.0F);
                    attackArm.zRot += Mth.sin(this.attackTime * (float)Math.PI) * -0.4F;
                });
            });
        }
    }
}
