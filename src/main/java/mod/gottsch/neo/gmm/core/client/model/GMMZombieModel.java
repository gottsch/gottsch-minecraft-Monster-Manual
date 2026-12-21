package mod.gottsch.neo.gmm.core.client.model;

import mod.gottsch.neo.gmm.core.client.renderer.state.GMMRenderState;
import net.minecraft.client.model.AnimationUtils;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.world.entity.Mob;

/**
 * Shared vanilla-zombie rig for GMM's zombie/husk-recolor mob family (Bloater and, later, Grave
 * Zombie / Wight / husk-based Mummy) — the zombie-side analog of {@link SkeletonWarriorModel}. A
 * variant reuses this directly: its renderer bakes {@link net.minecraft.client.model.geom.ModelLayers#ZOMBIE}
 * (no new layer definition), adds a {@link net.minecraft.client.renderer.entity.layers.HumanoidArmorLayer},
 * and only supplies its own texture.
 *
 * <p>It exists (rather than reusing vanilla {@link net.minecraft.client.model.ZombieModel}) because
 * that class is generically constrained to {@code Zombie} and so can't parameterize on our GMM
 * entity types. Keeps the signature "arms-out" undead shamble for every variant by default; the arm
 * pose is factored out into the overridable {@link #animateArms(Mob, float)} hook (entity included so
 * a subclass can key the pose off synced entity state, e.g. "is this mob mid-spellcast") so a variant
 * that isn't mindless (e.g. {@code WightModel}, which keeps the normal humanoid swing/attack animation
 * instead — a Wight fights like a person, not a shambling corpse) can opt out without duplicating
 * this class.
 *
 * @author Mark Gottschling on 7/3/2026
 */
public class GMMZombieModel<T extends Mob> extends HumanoidModel<GMMRenderState> {

    public GMMZombieModel(ModelPart root) {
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

    public void setupAnim(T entity, float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw, float headPitch) {
        super.setupAnim(this.state);
        animateArms(entity, ageInTicks);
    }

    /**
     * A mindless undead always lurches forward, arms out to the front (the shambling-zombie
     * signature). isAggressive=false keeps the arms level/forward (~-80deg); passing true would raise
     * them to the ~-120deg aggro-lunge pose (angled up toward the sky).
     */
    protected void animateArms(T entity, float ageInTicks) {
        GMMAnimationUtils.animateZombieArms(this.leftArm, this.rightArm, false, this.attackTime, ageInTicks);
    }
}
