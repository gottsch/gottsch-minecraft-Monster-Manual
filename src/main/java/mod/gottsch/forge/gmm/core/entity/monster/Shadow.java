package mod.gottsch.forge.gmm.core.entity.monster;

import mod.gottsch.forge.gmm.core.GMM;
import mod.gottsch.forge.gmm.core.config.MobConfig;
import mod.gottsch.forge.gmm.core.config.MobConfigHelper;
import mod.gottsch.forge.gmm.core.entity.ai.goal.CircleHeldLightGoal;
import mod.gottsch.forge.gmm.core.entity.ai.goal.FleeLightGoal;
import mod.gottsch.forge.gmm.core.entity.ai.goal.SeekDarknessGoal;
import mod.gottsch.forge.gmm.core.sound.GMMSounds;
import mod.gottsch.forge.gmm.core.tag.GMMTags;
import mod.gottsch.forge.gottschcore.random.RandomHelper;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FleeSunGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.RestrictSunGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.*;
import net.minecraft.world.level.Level;
import net.minecraftforge.registries.ForgeRegistries;
import org.jetbrains.annotations.Nullable;

import java.util.function.Supplier;

/**
 * A nimble, sun-fearing undead that lives in the dark and weakens its victims (blindness/weakness).
 *
 * <h2>Light</h2>
 * <p>Light here is what the level says, blocks and sky together. {@code fleeLight} (8) and up sends it running
 * for somewhere darker; in {@code vanishLight} (2) and down it cannot be seen at all. In between it is plain
 * to see. Hunting, it braves the light for {@code lightNerve} (80) ticks before it must get out, and gets its nerve back
 * at the same pace in the dark; until it has all of it, it leaves a target in the light alone.
 *
 * <p>It strikes once and is off into the dark again, to come back from another side; being hit sends it
 * off too. It always shows itself before it strikes: {@code revealRange} (3) blocks from a player or its target, with
 * a whisper, and then {@code strikeDelay} (10) ticks before it can land a blow.
 *
 * <p>A light held in the hand ({@code gmm:shadow/repellents}) counts, though it lights nothing: within
 * {@code lightRange} (5) blocks of one it can be seen, and it will not come at its holder from the front.
 *
 * <p>With nowhere to run to, from the light or from whoever is upon it, it is cornered: for {@code corneredTicks}
 * (100) it stands and fights, whatever the light.
 *
 * <h2>Weapons</h2>
 * Defining trait: it RESISTS metal -- higher tiers do progressively less damage -- so players are
 * pushed toward gold or the special "shadow-bane" weapons. The metal resistance + gold handling are
 * intrinsic (default GMM behavior); consumer mods add their own bane weapons via the {@code gmm:shadow/bane}
 * and {@code gmm:shadow/minor_bane} item tags, so this class references no consumer items.
 *
 * @author Mark Gottschling on Apr 12, 2022
 */
public class Shadow extends GMMMonster {

    /**
     * Ambient sound: defaults to GMM's own {@link GMMSounds#SHADOW_AMBIENT} (shipped with the mob),
     * overridable by a consumer that wants its own sound; set to null to silence.
     */
    public static Supplier<SoundEvent> ambientSound = () -> GMMSounds.SHADOW_AMBIENT.get();

    public static final int DEFAULT_VANISH_LIGHT = 2;
    public static final int DEFAULT_FLEE_LIGHT = 8;
    private static final float FADE = 0.15F;
    /** How solid it looks where it is about to vanish, and where it is bright enough to send it running. */
    private static final float FAINT = 0.45F;
    private static final float SOLID = 0.8F;

    private static final EntityDataAccessor<Boolean> DATA_VANISHED = SynchedEntityData.defineId(Shadow.class, EntityDataSerializers.BOOLEAN);
    /** The light it stands in. The client cannot tell by itself: it does not know how dark the sky is. */
    private static final EntityDataAccessor<Byte> DATA_LIGHT = SynchedEntityData.defineId(Shadow.class, EntityDataSerializers.BYTE);

    /** Someone this close leaves it no room to wait in. */
    private static final double PRESSED = 6.0D;

    private int retreatUntil;
    /** Ticks it has been in the light, less those it has had since to get over it. */
    private int lightTicks;
    private boolean scared;
    private int corneredUntil;
    private int shownUntil;
    /** When it was last seen to appear. */
    private int shownSince = -1000;

    // client: 1 is there to see, 0 gone
    private float fade = 1.0F;
    private float fadeO = 1.0F;
    private float opacity = SOLID;
    private float opacityO = SOLID;

    public Shadow(EntityType<? extends Monster> entityType, Level level) {
        super(entityType, level);
    }

    @Override
    protected void registerGoals() {
        // NOTE Boulder-avoidance is injected consumer-side (gmm owns no Boulder); see DD CommonSetup.
        this.goalSelector.addGoal(1, new SeekDarknessGoal(this, this::wantsDark, this::fleeLight,
                () -> MobConfigHelper.get(this).number("fleeSpeed", 1.5D), () -> this.retreatUntil = 0, this::cannotHide));
        this.goalSelector.addGoal(2, new CircleHeldLightGoal(this, GMMTags.Items.SHADOW_REPELLENTS,
                this::lightRange, () -> !this.isCornered(), 1.2D));
        this.goalSelector.addGoal(2, new FleeLightGoal(this, FleeLightGoal.holding(GMMTags.Items.SHADOW_REPELLENTS),
                this::lightRange, () -> this.getTarget() == null && !this.isCornered(), 1.5D));
        this.goalSelector.addGoal(2, new RestrictSunGoal(this));
        this.goalSelector.addGoal(3, new FleeSunGoal(this, 1.0D));
        this.goalSelector.addGoal(4, new StrikeGoal(this));
        this.goalSelector.addGoal(6, new WaterAvoidingRandomStrollGoal(this, 1.0D));
        this.goalSelector.addGoal(7, new LookAtPlayerGoal(this, Player.class, 8.0F));
        this.goalSelector.addGoal(7, new RandomLookAroundGoal(this));

        this.targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, true)
                .setUnseenMemoryTicks(300)); // it is out of sight a good deal
    }

    @Override
    public void defineSynchedData() {
        super.defineSynchedData();
        this.entityData.define(DATA_VANISHED, false);
        this.entityData.define(DATA_LIGHT, (byte) DEFAULT_FLEE_LIGHT);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Monster.createMonsterAttributes()
                .add(Attributes.ATTACK_DAMAGE, 7.0D)
                .add(Attributes.MAX_HEALTH)
                .add(Attributes.KNOCKBACK_RESISTANCE, 0.5)
                .add(Attributes.MOVEMENT_SPEED, 0.28F);
    }

    @Override
    public MobType getMobType() {
        return MobType.UNDEAD;
    }

    /** It fights with its claws, but it may leave one of {@code gmm:shadow/weapons} behind. */
    @Override
    protected void dropCustomDeathLoot(DamageSource source, int looting, boolean recentlyHit) {
        super.dropCustomDeathLoot(source, looting, recentlyHit);
        if (recentlyHit && this.random.nextFloat() < MobConfigHelper.get(this).number("weaponDropChance", 0.75D) + 0.01F * looting) {
            ForgeRegistries.ITEMS.tags().getTag(GMMTags.Items.SHADOW_WEAPONS).getRandomElement(this.random).ifPresent(item -> {
                ItemStack stack = new ItemStack(item);
                if (stack.isDamageableItem()) {
                    // worn, as a weapon dropped from the hand is
                    stack.setDamageValue(stack.getMaxDamage() - this.random.nextInt(1 + this.random.nextInt(Math.max(stack.getMaxDamage() - 3, 1))));
                }
                this.spawnAtLocation(stack);
            });
        }
    }

    /** One saved while they still carried a weapon would hit with that and its claws. */
    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        if (this.getMainHandItem().is(GMMTags.Items.SHADOW_WEAPONS)) {
            this.setItemSlot(EquipmentSlot.MAINHAND, ItemStack.EMPTY);
        }
    }

    // --- light and dark ------------------------------------------------------------------------------

    /** Whether it has gone into the dark, where nobody can see it. */
    public boolean isVanished() {
        return this.entityData.get(DATA_VANISHED);
    }

    /** Whether it is fighting for want of anywhere dark to go. */
    public boolean isCornered() {
        return this.tickCount < this.corneredUntil;
    }

    /** Its arms reach well outside its hitbox, so a blow aimed at them counts. It still fits through doors. */
    @Override
    public float getPickRadius() {
        return 0.35F;
    }

    /** One in two walks; the others float. It goes by the UUID, so there is nothing to save or sync. */
    public boolean hasLegs() {
        return (this.getUUID().getLeastSignificantBits() & 1L) == 0L;
    }

    private int fleeLight() {
        return (int) MobConfigHelper.get(this).number("fleeLight", DEFAULT_FLEE_LIGHT);
    }

    private double lightRange() {
        return MobConfigHelper.get(this).number("lightRange", 5.0D);
    }

    private boolean isLit(Entity entity) {
        return SeekDarknessGoal.lightAt(this.level(), entity.blockPosition()) >= this.fleeLight();
    }

    private boolean isRetreating() {
        return this.tickCount < this.retreatUntil;
    }

    private void retreat() {
        if (!this.isCornered()) {
            this.retreatUntil = this.tickCount + 100;
        }
    }

    private boolean wantsDark() {
        if (this.isCornered()) {
            return false;
        }
        LivingEntity target = this.getTarget();
        return this.isRetreating() || this.isLit(this) && (this.scared || target == null)
                || this.scared && target != null && this.isLit(target);
    }

    private boolean isPressed() {
        return this.getTarget() != null && this.distanceToSqr(this.getTarget()) < PRESSED * PRESSED;
    }

    private void cannotHide() {
        boolean pressed = this.isRetreating() || this.isPressed();
        this.retreatUntil = 0;
        if (pressed || this.isLit(this)) {
            this.corneredUntil = this.tickCount + (int) MobConfigHelper.get(this).number("corneredTicks", 100);
        }
    }

    @Override
    protected void customServerAiStep() {
        super.customServerAiStep();
        MobConfig config = MobConfigHelper.get(this);
        int light = SeekDarknessGoal.lightAt(this.level(), this.blockPosition());
        this.entityData.set(DATA_LIGHT, (byte) light);
        if (light < this.fleeLight()) {
            this.lightTicks = Math.max(0, this.lightTicks - 1);
            this.scared &= this.lightTicks > 0;
            if (!this.isPressed()) {
                this.corneredUntil = 0; // it found some dark after all
            }
        } else {
            int nerve = Math.max(0, (int) config.number("lightNerve", 80));
            this.lightTicks = Math.min(nerve, this.lightTicks + 1);
            this.scared |= this.lightTicks >= nerve;
        }
        boolean seen = this.tickCount < this.shownUntil || this.isOnFire()
                || light > config.number("vanishLight", DEFAULT_VANISH_LIGHT);
        boolean near = false;
        if (!seen) {
            near = this.isNearSomeone(config.number("revealRange", 3.0D), this.lightRange());
        }
        boolean vanish = !seen && !near;
        if (vanish != this.isVanished()) {
            this.entityData.set(DATA_VANISHED, vanish);
            ((ServerLevel) this.level()).sendParticles(ParticleTypes.SMOKE, this.getX(), this.getY(0.5D), this.getZ(),
                    8, 0.2D, 0.5D, 0.2D, 0.01D);
            if (!vanish) {
                this.shownSince = this.tickCount;
                if (near && ambientSound != null) {
                    this.playSound(ambientSound.get(), 0.6F, 1.5F);
                }
            }
        }
    }

    private boolean isNearSomeone(double range, double lightRange) {
        LivingEntity target = this.getTarget();
        if (target != null && this.isNear(target, range, lightRange)) {
            return true;
        }
        for (Player player : this.level().players()) {
            if (!player.isSpectator() && this.isNear(player, range, lightRange)) {
                return true;
            }
        }
        return false;
    }

    private boolean isNear(LivingEntity entity, double range, double lightRange) {
        double distance = this.distanceToSqr(entity);
        return distance < range * range
                || distance < lightRange * lightRange && FleeLightGoal.holding(GMMTags.Items.SHADOW_REPELLENTS).test(entity);
    }

    @Override
    public void tick() {
        super.tick();
        if (this.level().isClientSide) {
            this.fadeO = this.fade;
            this.fade = Mth.approach(this.fade, this.isVanished() ? 0.0F : 1.0F, FADE);
            this.opacityO = this.opacity;
            float light = Mth.inverseLerp(this.entityData.get(DATA_LIGHT), DEFAULT_VANISH_LIGHT, DEFAULT_FLEE_LIGHT);
            this.opacity = Mth.approach(this.opacity, Mth.clampedLerp(FAINT, SOLID, light), 0.03F);
        }
    }

    /** Client: how solid it looks, less so the darker it is. Its eyes do not go by this. */
    public float getOpacity(float partialTick) {
        return Mth.lerp(partialTick, this.opacityO, this.opacity);
    }

    /** Client: how much of it there is to see, 1 to 0. */
    public float getFade(float partialTick) {
        return Mth.lerp(partialTick, this.fadeO, this.fade);
    }

    // --- combat ---------------------------------------------------------------------------------------

    @Override
    public void aiStep() {
        // set on fire if in sun
        if (this.isSunBurnTick()) {
            this.setSecondsOnFire(4);
        }
        super.aiStep();
    }

    @Override
    public boolean doHurtTarget(Entity target) {
        if (super.doHurtTarget(target)) {
            this.retreat();
            if (target instanceof Player) {
                // inflict blindness and/or weakness (tuning from the gmm:mob_config datapack)
                MobConfig config = MobConfigHelper.get(this);
                ItemStack helmetStack = ((Player) target).getItemBySlot(EquipmentSlot.HEAD);
                if (helmetStack.isEmpty() || helmetStack.getItem() != Items.GOLDEN_HELMET) {
                    if (RandomHelper.checkProbability(this.random, config.number("blindnessProbability", 75.0))) {
                        int blindnessDuration = (int) config.number("blindnessDuration", 60);
                        if (blindnessDuration > 0) {
                            ((LivingEntity) target).addEffect(new MobEffectInstance(MobEffects.BLINDNESS, blindnessDuration, 0), this);
                        }
                    }
                }
                if (RandomHelper.checkProbability(this.random, config.number("weaknessProbability", 20.0))) {
                    int weaknessDuration = (int) config.number("weaknessDuration", 100);
                    if (weaknessDuration > 0) {
                        ((LivingEntity) target).addEffect(new MobEffectInstance(MobEffects.WEAKNESS, weaknessDuration, 0), this);
                    }
                }
            }
            return true;
        } else {
            return false;
        }
    }

    /**
     * The Shadow's signature defense: it resists metal weapons (higher tier -> less damage), takes
     * full damage + a bonus from gold and the consumer-defined bane weapons, and a guaranteed minimum
     * from non-weapon strikes. Bane weapons also negate the attacker's WEAKNESS penalty. Being struck
     * shows it for a moment and sends it off into the dark. (Shadows have no armor, so adjusting the raw amount here is the final word.)
     */
    @Override
    public boolean hurt(DamageSource damageSource, float amount) {
        if (this.level().isClientSide()) {
            return false;
        }

        if (damageSource.getEntity() instanceof Player player) {
            ItemStack heldStack = player.getItemInHand(InteractionHand.MAIN_HAND);
            if (!heldStack.isEmpty()) {
                if (heldStack.is(Items.GOLDEN_SWORD) || heldStack.is(GMMTags.Items.SHADOW_BANE)) {
                    // full damage + gold-tier bane bonus
                    amount += 2.0F + weaknessNegation(player);
                } else if (heldStack.is(GMMTags.Items.SHADOW_MINOR_BANE)) {
                    amount += 1.0F + weaknessNegation(player);
                } else if (heldStack.getItem() instanceof TieredItem tieredItem) {
                    // metal resistance: higher tiers are absorbed more
                    Tier tier = tieredItem.getTier();
                    if (tier == Tiers.NETHERITE) {
                        amount += -3;
                    } else if (tier == Tiers.DIAMOND) {
                        amount += -2;
                    } else if (tier == Tiers.IRON) {
                        amount += -1;
                    }
                    // stone / wood: no penalty
                } else {
                    // all other items (incl. fists): a guaranteed minimum (stone-sword equivalent)
                    amount = Math.max(amount, 4.0f);
                }
                GMM.LOGGER.debug("strike with [{}] -> new amount {}", heldStack.getHoverName().getString(), amount);
            }
        }
        boolean hurt = super.hurt(damageSource, amount);
        if (hurt && damageSource.getEntity() != null) {
            this.shownUntil = this.tickCount + 10;
            this.retreat();
        }
        return hurt;
    }

    /** Bonus that cancels out the attacker's WEAKNESS penalty so bane weapons always land full force. */
    private static float weaknessNegation(Player player) {
        if (player.hasEffect(MobEffects.WEAKNESS)) {
            return 4.0F * (player.getEffect(MobEffects.WEAKNESS).getAmplifier() + 1);
        }
        return 0.0F;
    }

    @Nullable
    @Override
    protected SoundEvent getAmbientSound() {
        return ambientSound != null ? ambientSound.get() : null;
    }

    /**
     * Comes in for a blow, but not while it would sooner be in the dark, and not before it has been in plain sight
     * for a moment.
     *
     * @author Mark Gottschling on 12/28/2026
     */
    private static class StrikeGoal extends MeleeAttackGoal {
        private final Shadow shadow;

        StrikeGoal(Shadow shadow) {
            super(shadow, 1.0D, true);
            this.shadow = shadow;
        }

        @Override
        public boolean canUse() {
            return !this.shadow.wantsDark() && super.canUse();
        }

        @Override
        public boolean canContinueToUse() {
            return !this.shadow.wantsDark() && super.canContinueToUse();
        }

        /** Its arms are long: about half a block more than its width gives it. */
        @Override
        protected double getAttackReachSqr(LivingEntity target) {
            double reach = this.shadow.getBbWidth() * 2.0D + 0.6D;
            return reach * reach + target.getBbWidth();
        }

        @Override
        protected void checkAndPerformAttack(LivingEntity target, double distance) {
            if (!this.shadow.isVanished() && this.shadow.tickCount - this.shadow.shownSince
                    >= MobConfigHelper.get(this.shadow).number("strikeDelay", 10)) {
                super.checkAndPerformAttack(target, distance);
            }
        }
    }
}
