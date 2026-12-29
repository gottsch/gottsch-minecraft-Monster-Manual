package mod.gottsch.forge.gmm.core.entity.monster;

import mod.gottsch.forge.gmm.core.entity.ai.goal.target.AllyAlertHurtByTargetGoal;
import mod.gottsch.forge.gmm.core.entity.ai.goal.target.AllyAlertNearestAttackableTargetGoal;
import mod.gottsch.forge.gmm.core.tag.GMMTags;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.AvoidEntityGoal;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.monster.Creeper;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * Headless are about 20% better at everything than Zombies and are smart enough to avoid Creepers.
 * Alerts its allies (data-driven via the HEADLESS_*_ALLIES entity-type tags) when hurt or when it
 * acquires a target. Its arms are drawn wider than its hitbox, so it folds them in where there is no room.
 *
 * @author Mark Gottschling on Apr 1, 2022
 */
public class Headless extends GMMMonster {
    /** How far out from the middle an arm needs room, and how far ahead it looks, in blocks. */
    private static final double ARM_REACH = 0.72D;
    private static final double LOOK_AHEAD = 0.5D;
    private static final float FOLD_SPEED = 0.15F;

    // drawing only, so only kept on the client: 0 = held wide, 1 = folded in
    private float leftFold;
    private float leftFoldO;
    private float rightFold;
    private float rightFoldO;

    public Headless(EntityType<? extends Monster> entityType, Level level) {
        super(entityType, level);
    }

    @Override
    protected void registerGoals() {
        this.goalSelector.addGoal(0, new FloatGoal(this));
        this.goalSelector.addGoal(3, new AvoidEntityGoal<>(this, Creeper.class, 6.0F, 1.0D, 1.2D));
        this.goalSelector.addGoal(4, new MeleeAttackGoal(this, 1.0D, false));
        this.goalSelector.addGoal(5, new WaterAvoidingRandomStrollGoal(this, 0.8));
        this.goalSelector.addGoal(6, new RandomLookAroundGoal(this));

        // alerts only mobs whose EntityType is in the (consumer-populated) ally tags
        this.targetSelector.addGoal(1, new AllyAlertHurtByTargetGoal(this, GMMTags.EntityTypes.HEADLESS_HURT_ALLIES));
        this.targetSelector.addGoal(2, new AllyAlertNearestAttackableTargetGoal<>(this, Player.class, true, GMMTags.EntityTypes.HEADLESS_TARGET_ALLIES));
    }

    @Override
    public void tick() {
        super.tick();
        if (this.level().isClientSide) {
            this.leftFoldO = this.leftFold;
            this.rightFoldO = this.rightFold;
            this.leftFold = Mth.approach(this.leftFold, isArmCramped(HumanoidArm.LEFT) ? 1.0F : 0.0F, FOLD_SPEED);
            this.rightFold = Mth.approach(this.rightFold, isArmCramped(HumanoidArm.RIGHT) ? 1.0F : 0.0F, FOLD_SPEED);
        }
    }

    /** Whether there is a wall where this arm would be, held wide, here or a step ahead. */
    public boolean isArmCramped(HumanoidArm arm) {
        Vec3 ahead = Vec3.directionFromRotation(0.0F, this.yBodyRot);
        Vec3 out = new Vec3(ahead.z, 0.0D, -ahead.x).scale(arm == HumanoidArm.LEFT ? ARM_REACH : -ARM_REACH);
        for (int step = 0; step < 2; step++) {
            Vec3 at = this.position().add(out).add(ahead.scale(step * LOOK_AHEAD));
            AABB space = new AABB(at.x - 0.1D, at.y + 0.75D, at.z - 0.1D, at.x + 0.1D, at.y + 1.45D, at.z + 0.1D);
            if (this.level().getBlockCollisions(this, space).iterator().hasNext()) {
                return true;
            }
        }
        return false;
    }

    /** How far this arm is folded in, from 0 to 1. Client only. */
    public float getArmFold(HumanoidArm arm, float partialTick) {
        return arm == HumanoidArm.LEFT ? Mth.lerp(partialTick, this.leftFoldO, this.leftFold)
                : Mth.lerp(partialTick, this.rightFoldO, this.rightFold);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Monster.createMonsterAttributes()
                .add(Attributes.ATTACK_DAMAGE, 3.5)
                .add(Attributes.ATTACK_KNOCKBACK, 0.5D)
                .add(Attributes.ARMOR, 1.0D)
                .add(Attributes.ARMOR_TOUGHNESS, 1.0D)
                .add(Attributes.MAX_HEALTH, 24.0)
                .add(Attributes.FOLLOW_RANGE, 36.0)
                .add(Attributes.MOVEMENT_SPEED, 0.26F);
    }
}
