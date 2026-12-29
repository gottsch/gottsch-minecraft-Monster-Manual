package mod.gottsch.forge.gmm.core.entity.monster;

import mod.gottsch.forge.gmm.core.GMM;
import mod.gottsch.forge.gmm.core.config.MobConfig;
import mod.gottsch.forge.gmm.core.config.MobConfigHelper;
import mod.gottsch.forge.gmm.core.entity.ai.goal.CastSpellGoal;
import mod.gottsch.forge.gmm.core.entity.ai.goal.HoldSpellGoal;
import mod.gottsch.forge.gmm.core.entity.ai.goal.SeekDarknessGoal;
import mod.gottsch.forge.gmm.core.entity.ai.goal.WeightedChanceSummonGoal;
import mod.gottsch.forge.gmm.core.entity.ownership.Ownership;
import mod.gottsch.forge.gmm.core.entity.ownership.OwnershipType;
import mod.gottsch.forge.gmm.core.entity.projectile.EnervationSpell;
import mod.gottsch.forge.gmm.core.entity.projectile.GMMHurtingProjectile;
import mod.gottsch.forge.gmm.core.entity.projectile.HarmSpell;
import mod.gottsch.forge.gmm.core.sound.GMMSounds;
import mod.gottsch.forge.gmm.core.tag.GMMTags;
import mod.gottsch.forge.gmm.core.util.BlinkUtil;
import mod.gottsch.forge.gmm.core.util.CompanionSpawner;
import mod.gottsch.forge.gottschcore.random.WeightedCollection;
import mod.gottsch.forge.gottschcore.world.WorldInfo;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySelector;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.MobType;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FleeSunGoal;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.RestrictSunGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.Tier;
import net.minecraft.world.item.TieredItem;
import net.minecraft.world.item.Tiers;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.EnumSet;
import java.util.Iterator;
import java.util.List;
import java.util.function.Supplier;

/**
 * Generalized from Dungeon Denizens. Shares Shadow's anti-metal {@code hurt()} mechanic --
 * duplicated here rather than extracted to a shared base (a future "Shadowkin" extraction
 * remains an option, but is out of scope for this migration).
 *
 * @author Mark Gottschling on 7/1/2026
 */
public class Shadowlord extends GMMMonster implements ICastingMob {
	private static final int SUN_BURN_SECONDS = 2;
	protected static final double MELEE_DISTANCE_SQUARED = 16D;
	protected static final double SUMMON_DISTANCE_SQUARED = 1024D;
	protected static final double SHOOT_DISTANCE_SQUARED = 4096D;
	protected static final int SUMMON_CHARGE_TIME = 2400;

	/** Consumer-supplied single spell, for one that knows only one. See {@link #spells}. */
	public static CastSpellGoal.SpellLauncher spellCaster;

	/** Consumer-supplied weighted pool of spells. When set, {@link #spellCaster} is ignored. */
	public static WeightedCollection<Integer, CastSpellGoal.SpellLauncher> spells;
	/** Consumer-supplied weighted list of minions Shadowlord can conjure. */
	public static WeightedCollection<Double, EntityType<? extends Mob>> summonMobs;
	/** Consumer-supplied: what breaks off him at half health, usually the Shadow. */
	public static EntityType<? extends Mob> shedMob;
	/** @deprecated he no longer calls a Daemon, and this is ignored. Kept so that mods which set it still load. */
	@Deprecated
	public static EntityType<? extends Mob> summonDaemon;
	public static Supplier<SoundEvent> ambientSound = () -> GMMSounds.SHADOWLORD_AMBIENT.get();
	public static Supplier<SoundEvent> stepSound = () -> GMMSounds.SHADOWLORD_STEP.get();
	/** Consumer-supplied default weapon; GMM owns no concrete item. */
	public static Supplier<Item> weapon;

	/** Whether the dark is shielding him. For the client, which does not know how dark the sky is. */
	private static final EntityDataAccessor<Boolean> DATA_CLOAKED = SynchedEntityData.defineId(Shadowlord.class, EntityDataSerializers.BOOLEAN);
	/** Going down into the dark, or still down there. */
	private static final EntityDataAccessor<Boolean> DATA_SUNK = SynchedEntityData.defineId(Shadowlord.class, EntityDataSerializers.BOOLEAN);
	/** The pool of dark he sinks into, and rises out of, is open. */
	private static final EntityDataAccessor<Boolean> DATA_POOL = SynchedEntityData.defineId(Shadowlord.class, EntityDataSerializers.BOOLEAN);
	private static final EntityDataAccessor<Boolean> DATA_CASTING = SynchedEntityData.defineId(Shadowlord.class, EntityDataSerializers.BOOLEAN);
	private static final String SHED_TAG = "shed";
	private static final double SHOULDER_OUT = 0.52D;
	private static final double SHOULDER_UP = 1.9D;
	private static final double ARM_LENGTH = 1.4D;
	private static final int STEP_COLOR = 0x0A0C18;
	/** Ticks the pool of dark takes to spread under him, or to close. */
	private static final int POOL_TICKS = 8;
	private static final int SINK_TICKS = 14;
	/** How far he moves into the casting pose each tick, as a fraction of the whole. */
	private static final float POSE_STEP = 0.15F;
	/** Ticks the hand stays out after a cast. */
	private static final int FOLLOW_THROUGH = 12;

	private boolean casting;
	private boolean shed;
	/** When he may step again. */
	private int stepReadyAt = 60;
	private boolean stepping;
	// client: 0 is standing, 1 is gone into the floor
	private float sink;
	private float sinkO;
	private float pool;
	private float poolO;
	private float castPose;
	private float castPoseO;
	private int followThrough;
	private int sunkTicks;

	private double auraOfBlindessTime;
	private int drainCooldownTime;
	private final HeldSpell heldSpell = new HeldSpell();

	/** What it knows, at the usual weights, for {@link #spells}. */
	public static WeightedCollection<Integer, CastSpellGoal.SpellLauncher> createSpells(EntityType<EnervationSpell> enervation,
			EntityType<HarmSpell> harm) {
		WeightedCollection<Integer, CastSpellGoal.SpellLauncher> spells = new WeightedCollection<>();
		spells.add(2, EnervationSpell.launcher(enervation));
		spells.add(1, GMMHurtingProjectile.launcher(harm, HarmSpell.COLOR));
		return spells;
	}

	public Shadowlord(EntityType<? extends Monster> entityType, Level level) {
		super(entityType, level);
		this.xpReward = 40;
	}

	@Override
	public void defineSynchedData() {
		super.defineSynchedData();
		this.entityData.define(DATA_CLOAKED, true);
		this.entityData.define(DATA_SUNK, false);
		this.entityData.define(DATA_POOL, false);
		this.entityData.define(DATA_CASTING, false);
	}

	protected void registerGoals() {
		MobConfig config = MobConfigHelper.get(this);
		this.goalSelector.addGoal(2, new RestrictSunGoal(this));
		this.goalSelector.addGoal(3, new FleeSunGoal(this, 1.1D));
		WeightedCollection<Integer, CastSpellGoal.SpellLauncher> pool = CastSpellGoal.pool(spells, spellCaster);
		if (pool != null) {
			this.goalSelector.addGoal(4, new CastSpellGoal(this, (int) config.number("harmChargeTime", 50), MELEE_DISTANCE_SQUARED, pool));
		}

		if (summonMobs != null) {
			this.goalSelector.addGoal(7, new WeightedChanceSummonGoal(this, (int) config.number("summonCooldownTime", 1200), 100, summonMobs, (int) config.number("minSummonSpawns", 1), (int) config.number("maxSummonSpawns", 2)));
		}

		this.goalSelector.addGoal(1, new ShadowStepGoal());
		this.goalSelector.addGoal(4, new HoldSpellGoal(this));
		this.goalSelector.addGoal(5, new MeleeAttackGoal(this, 1.1D, false));

		this.goalSelector.addGoal(6, new WaterAvoidingRandomStrollGoal(this, 1.0D));
		this.goalSelector.addGoal(7, new LookAtPlayerGoal(this, Player.class, 16.0F));
		this.goalSelector.addGoal(7, new RandomLookAroundGoal(this));

		this.targetSelector.addGoal(1, new HurtByTargetGoal(this));
		// NOTE Boulder-targeting is injected consumer-side (gmm owns no Boulder); see DD CommonSetup.
		this.targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, true));
	}

	public static AttributeSupplier.Builder createAttributes() {
		return Monster.createMonsterAttributes()
				.add(Attributes.ATTACK_DAMAGE, 8.0D)
				.add(Attributes.MAX_HEALTH, 80.0D)
				.add(Attributes.ARMOR, 10.0D)
				.add(Attributes.ARMOR_TOUGHNESS, 1.0D)
				.add(Attributes.KNOCKBACK_RESISTANCE, 0.8)
				.add(Attributes.MOVEMENT_SPEED, 0.2F)
				.add(Attributes.FOLLOW_RANGE, 80D);
	}

	@Override
	public boolean requiresCustomPersistence() {
		return !MobConfigHelper.get(this).flag("despawn", false);
	}

	@Override
	public MobType getMobType() {
		return MobType.UNDEAD;
	}

	@Override
	public SpawnGroupData finalizeSpawn(ServerLevelAccessor level, DifficultyInstance difficulty,
			MobSpawnType spawnType, SpawnGroupData groupData, CompoundTag tag) {

		groupData = super.finalizeSpawn(level, difficulty, spawnType, groupData, tag);

		RandomSource randomSource = level.getRandom();
		this.populateDefaultEquipmentSlots(randomSource, difficulty);

		return groupData;
	}

	protected void populateDefaultEquipmentSlots(RandomSource randomSource, DifficultyInstance difficultyInstance) {
		this.handDropChances[EquipmentSlot.MAINHAND.getIndex()] = 0.75F;
		if (weapon != null) {
			this.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(weapon.get()));
		}
	}

	/**
	 * Only executed on server side.
	 */
	public void drain(LivingEntity entity, float amount) {
		if (drainCooldownTime > 0) {
			return;
		}
		drainCooldownTime = (int) MobConfigHelper.get(this).number("drainCooldownTime", 400);

		// add damage to Shadowlord's health
		setHealth(Math.min(getMaxHealth(), getHealth() + amount));
		if (!WorldInfo.isClientSide(this.level())) {
			for (int p = 0; p < 40; p++) {
				double xSpeed = random.nextGaussian() * 0.02D;
				double ySpeed = random.nextGaussian() * 0.02D;
				double zSpeed = random.nextGaussian() * 0.02D;
				((ServerLevel)level()).sendParticles(ParticleTypes.SOUL, blockPosition().getX() + 0.5D, blockPosition().getY(), blockPosition().getZ() + 0.5D, 1, xSpeed, ySpeed, zSpeed, (double)0.15F);
			}
		}
	}

	@Override
	public void aiStep() {
		/*
		 * Create a ring of smoke particles to delineate the boundary of the Aura of Blindness
		 */
		if (WorldInfo.isClientSide(this.level())) {
			// general particles around body
			for(int i = 0; i < (this.isCloaked() ? 3 : 0); ++i) {
				this.level().addParticle(ParticleTypes.SMOKE, this.getRandomX(0.5D), this.getRandomY(), this.getRandomZ(0.5D), 0.0D, 0.0D, 0.0D);
			}

			double x = Math.sin(auraOfBlindessTime);
			double z = Math.cos(auraOfBlindessTime);
			this.level().addParticle(ParticleTypes.SMOKE, this.position().x + x, position().y, position().z + z, 0, 0, 0);
			this.level().addParticle(ParticleTypes.SMOKE, this.position().x + (x*2D), position().y, position().z + (z*2D), 0, 0, 0);
			auraOfBlindessTime++;
			auraOfBlindessTime = auraOfBlindessTime % 360;
		}

		/*
		 * Apply Aura of Blindness to Players
		 */
		double distance = 2;
		AABB aabb = AABB.unitCubeFromLowerCorner(this.position()).inflate(distance, distance, distance);
		List<? extends Player> list = this.level().getEntitiesOfClass(Player.class, aabb, EntitySelector.NO_SPECTATORS);
		Iterator<? extends Player> iterator = list.iterator();
		while (iterator.hasNext()) {
			Player target = (Player)iterator.next();
			// test if player is wearing golden helmet
			ItemStack helmetStack = target.getItemBySlot(EquipmentSlot.HEAD);
			if (helmetStack.isEmpty() || helmetStack.getItem() != Items.GOLDEN_HELMET) {
				// inflict blindness for 1 second
				target.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, (int) MobConfigHelper.get(this).number("blindnessDuration", 40), 0), this);
			}
		}

		// decrement the drainCooldownTime
		drainCooldownTime = Math.max(--drainCooldownTime, 0);

		// set on fire if in sun
		if (this.isSunBurnTick()) {
			this.setSecondsOnFire(SUN_BURN_SECONDS);
		}
		super.aiStep();
	}

	// --- light and dark ---------------------------------------------------------------------------------

	/** Whether the dark is taking some of the harm meant for him. He smokes while it is. */
	public boolean isCloaked() {
		return this.entityData.get(DATA_CLOAKED);
	}

	private int light() {
		return SeekDarknessGoal.lightAt(this.level(), this.blockPosition());
	}

	/** The share of a blow that reaches him: least in the dark, all of it in bright light. */
	private float exposure() {
		MobConfig config = MobConfigHelper.get(this);
		double dark = config.number("darkLight", 2.0D);
		double bright = Math.max(dark + 1.0D, config.number("brightLight", 8.0D));
		return (float) Mth.clampedLerp(config.number("cloakedDamage", 0.5D), 1.0D, (this.light() - dark) / (bright - dark));
	}

	@Override
	protected void customServerAiStep() {
		super.customServerAiStep();
		this.entityData.set(DATA_CLOAKED, this.exposure() < 1.0F);
		this.entityData.set(DATA_CASTING, this.casting || this.isChanneling());
	}

	@Override
	public void tick() {
		super.tick();
		this.sunkTicks = this.entityData.get(DATA_SUNK) ? this.sunkTicks + 1 : 0;
		if (this.level().isClientSide) {
			this.sinkO = this.sink;
			boolean sunk = this.entityData.get(DATA_SUNK);
			this.sink = Mth.approach(this.sink, sunk ? 1.0F : 0.0F, 1.0F / SINK_TICKS);
			// it does not close on him while he is halfway through it
			boolean through = this.sink == (sunk ? 1.0F : 0.0F);
			this.poolO = this.pool;
			this.pool = Mth.approach(this.pool, this.entityData.get(DATA_POOL) || !through ? 1.0F : 0.0F, 1.0F / POOL_TICKS);
			this.followThrough = this.entityData.get(DATA_CASTING) ? FOLLOW_THROUGH : Math.max(0, this.followThrough - 1);
			this.castPoseO = this.castPose;
			this.castPose = Mth.approach(this.castPose, this.followThrough > 0 ? 1.0F : 0.0F, POSE_STEP);
		}
	}

	/** Client: how far he has gone into the floor, 0 to 1. */
	public float getSink(float partialTick) {
		return Mth.lerp(partialTick, this.sinkO, this.sink);
	}

	/** Client: how far the pool of dark under him has spread, 0 to 1. */
	public float getPool(float partialTick) {
		return Mth.lerp(partialTick, this.poolO, this.pool);
	}

	public boolean isPoolOpen() {
		return this.entityData.get(DATA_POOL);
	}

	/** Whether he is going down into the pool, or is down there. */
	public boolean isSunk() {
		return this.entityData.get(DATA_SUNK);
	}

	/** Whether he is altogether out of the world, where nothing can touch him. */
	public boolean isUnder() {
		return this.sunkTicks > SINK_TICKS;
	}

	@Override
	public boolean isPickable() {
		return !this.isUnder() && super.isPickable();
	}

	/** Client: how far into the casting pose he is, 0 to 1. */
	public float getCastPose(float partialTick) {
		return Mth.lerp(partialTick, this.castPoseO, this.castPose);
	}

	/** Whether he is on his way from one dark place to another. */
	public boolean isStepping() {
		return this.stepping;
	}

	/** He is far enough off, it is dark enough here, and he is in the middle of nothing else. */
	private boolean wantsStep() {
		LivingEntity target = this.getTarget();
		if (target == null || !target.isAlive() || this.tickCount < this.stepReadyAt || this.casting || this.isChanneling()
				|| !this.onGround() || this.isPassenger()) {
			return false;
		}
		MobConfig config = MobConfigHelper.get(this);
		double distance = this.distanceTo(target);
		return config.flag("shadowStep", true) && distance >= config.number("stepMinRange", 6.0D)
				&& distance <= config.number("stepRange", 20.0D) && this.light() < config.number("brightLight", 8.0D);
	}

	@Override
	public void addAdditionalSaveData(CompoundTag tag) {
		super.addAdditionalSaveData(tag);
		tag.putBoolean(SHED_TAG, this.shed);
	}

	@Override
	public void readAdditionalSaveData(CompoundTag tag) {
		super.readAdditionalSaveData(tag);
		this.shed = tag.getBoolean(SHED_TAG);
	}

	/** Once, when he is worn down far enough: pieces of him go on without him. */
	private void shedShadows() {
		MobConfig config = MobConfigHelper.get(this);
		if (this.shed || shedMob == null || !this.isAlive() || this.getHealth() > this.getMaxHealth() * config.number("shedHealth", 0.5D)) {
			return;
		}
		this.shed = true;
		for (int i = 0; i < (int) config.number("shedCount", 2.0D); i++) {
			Mob piece = CompanionSpawner.spawnNear(this, shedMob);
			if (piece != null) {
				Ownership.stampOwnership(piece, this, OwnershipType.SUMMONED, -1);
				piece.setTarget(this.getTarget());
				((ServerLevel) this.level()).sendParticles(ParticleTypes.LARGE_SMOKE, piece.getX(), piece.getY(0.5D), piece.getZ(), 12, 0.2D, 0.5D, 0.2D, 0.01D);
			}
		}
		this.playSound(SoundEvents.SOUL_ESCAPE, 2.0F, 0.6F);
	}

	/**
	 * A pool of dark spreads under him and he sinks into it. It closes, another opens in the dark near his target,
	 * behind it if he can, and he rises out of that. A blow before he is gone puts a stop to it.
	 *
	 * @author Mark Gottschling on 12/28/2026
	 */
	private class ShadowStepGoal extends Goal {
		private static final int TRIES = 24;
		private static final int GONE = POOL_TICKS + SINK_TICKS;
		private static final int MOVE = GONE + POOL_TICKS + 1;
		/** A few ticks for the client to catch up with where he is, so that the pool does not slide there. */
		private static final int OPEN = MOVE + 4;
		private static final int RISE = OPEN + POOL_TICKS + 2;
		private static final int TOTAL_TICKS = RISE + SINK_TICKS;
		private static final int RETRY_TICKS = 40;

		private Vec3 spot;
		private int ticks;

		ShadowStepGoal() {
			this.setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK, Flag.JUMP));
		}

		@Override
		public boolean canUse() {
			if (!wantsStep()) {
				return false;
			}
			this.spot = findDark(getTarget());
			if (this.spot == null) {
				stepReadyAt = tickCount + RETRY_TICKS;
			}
			return this.spot != null;
		}

		@Override
		public boolean canContinueToUse() {
			return stepping && this.ticks < TOTAL_TICKS;
		}

		@Override
		public boolean requiresUpdateEveryTick() {
			return true;
		}

		@Override
		public void start() {
			this.ticks = 0;
			stepping = true;
			getNavigation().stop();
			entityData.set(DATA_POOL, true);
			playSound(SoundEvents.SOUL_ESCAPE, 1.5F, 0.5F);
		}

		@Override
		public void tick() {
			this.ticks++;
			switch (this.ticks) {
				case POOL_TICKS -> entityData.set(DATA_SUNK, true);
				case GONE -> entityData.set(DATA_POOL, false);
				case MOVE -> {
					// a torch may have been put there since: then he comes up where he went down
					if (isDark(this.spot)) {
						BlinkUtil.blink(Shadowlord.this, this.spot, STEP_COLOR, SoundEvents.SOUL_ESCAPE, 1.5F, 0.8F);
					}
				}
				case OPEN -> entityData.set(DATA_POOL, true);
				case RISE -> entityData.set(DATA_SUNK, false);
				default -> { }
			}
			if (isPoolOpen() && this.ticks % 2 == 0) {
				((ServerLevel) level()).sendParticles(ParticleTypes.SMOKE, getX(), getY() + 0.1D, getZ(), 5, 0.6D, 0.02D, 0.6D, 0.01D);
			}
			if (getTarget() != null) {
				getLookControl().setLookAt(getTarget(), 30.0F, 30.0F);
			}
		}

		@Override
		public void stop() {
			stepping = false;
			stepReadyAt = tickCount + (int) MobConfigHelper.get(Shadowlord.this).number("stepCooldown", 200.0D);
			entityData.set(DATA_SUNK, false);
			entityData.set(DATA_POOL, false);
		}

		private boolean isDark(Vec3 at) {
			return SeekDarknessGoal.lightAt(level(), BlockPos.containing(at)) < MobConfigHelper.get(Shadowlord.this).number("brightLight", 8.0D);
		}

		@Nullable
		private Vec3 findDark(LivingEntity target) {
			double range = MobConfigHelper.get(Shadowlord.this).number("stepRange", 20.0D) + 6.0D;
			for (int i = 0; i < TRIES; i++) {
				// straight behind at first, then further and further round
				float angle = (target.getYRot() + 180.0F + (getRandom().nextFloat() - 0.5F) * 360.0F * (i + 1) / TRIES) * Mth.DEG_TO_RAD;
				double distance = 3.0D + getRandom().nextDouble() * 2.5D;
				Vec3 at = BlinkUtil.landingSpot(Shadowlord.this, target.getX() - Mth.sin(angle) * distance, target.getY(),
						target.getZ() + Mth.cos(angle) * distance, range);
				if (at != null && at.distanceTo(position()) > 3.0D && isDark(at)) {
					return at;
				}
			}
			return null;
		}
	}

	// --- combat -----------------------------------------------------------------------------------------

	/**
	 * The Shadowlord's signature defense, shared with Shadow: it resists metal weapons (higher
	 * tier -> less damage), takes full damage + a bonus from gold and the consumer-defined bane
	 * weapons (which also negate the attacker's WEAKNESS penalty), and a guaranteed minimum from
	 * non-weapon strikes. What is left is then cut by the dark he stands in (see {@link #isCloaked}),
	 * whatever it came from, except for gold and the bane weapons. A lesser bane cuts through half of it.
	 */
	@Override
	public boolean hurt(DamageSource damageSource, float amount) {
		if (WorldInfo.isClientSide(this.level())) {
			return false;
		}
		if (this.isUnder() && !damageSource.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) {
			return false;
		}

		/* how much of the cloak the weapon goes through */
		float pierce = damageSource.is(DamageTypeTags.BYPASSES_INVULNERABILITY) ? 1.0F : 0.0F;
		if (damageSource.getEntity() != null && damageSource.getEntity() instanceof Player player) {
			ItemStack heldStack = player.getItemInHand(InteractionHand.MAIN_HAND);

			if (!heldStack.isEmpty()) {
				if (heldStack.is(Items.GOLDEN_SWORD) || heldStack.is(GMMTags.Items.SHADOW_BANE)) {
					// increase damage to that of iron tier + negate the weakness from the strike power
					amount += 2.0F + weaknessNegation(player);
					pierce = 1.0F;
				} else if (heldStack.is(GMMTags.Items.SHADOW_MINOR_BANE)) {
					amount += 1.0F + weaknessNegation(player);
					pierce = 0.5F;
				}
				else {
					if (heldStack.getItem() instanceof TieredItem tieredItem) {
						int penalty = 0;
						Tier tier = tieredItem.getTier();
						if (tier == Tiers.NETHERITE) {
							penalty = -3;
						} else if (tier == Tiers.DIAMOND) {
							penalty = -2;
						} else if (tier == Tiers.IRON) {
							penalty = -1;
						} else if (tier == Tiers.STONE || tier == Tiers.WOOD) {
							// don't incur a penalty
						}
						amount += penalty;
					} else {
						// all other items
						amount = Math.max(amount, 4.0f); // same as stone sword
					}
				}
				GMM.LOGGER.debug("new strike amount -> {}", amount);
			}
		}
		float exposure = Mth.lerp(pierce, this.exposure(), 1.0F);
		boolean hurt = super.hurt(damageSource, amount * exposure);
		if (hurt) {
			this.heldSpell.struck(this, damageSource);
			if (exposure < 1.0F) {
				// the dark closes over the wound
				((ServerLevel) this.level()).sendParticles(ParticleTypes.LARGE_SMOKE, this.getX(), this.getY(0.6D), this.getZ(), 8, 0.4D, 0.5D, 0.4D, 0.02D);
				this.playSound(SoundEvents.WOOL_HIT, 1.0F, 0.5F);
			}
			if (this.stepping && damageSource.getDirectEntity() instanceof LivingEntity) {
				this.stepping = false;
			}
			this.shedShadows();
		}
		return hurt;
	}

	/** He holds out his left hand: there may be a weapon in the right. */
	@Override
	public void setCasting(boolean casting) {
		this.casting = casting;
	}

	/** The outstretched left hand: from the shoulder, along his line of sight. Goes with {@code ShadowlordModel}. */
	@Override
	public Vec3 getCastingPoint() {
		float yaw = this.yBodyRot * Mth.DEG_TO_RAD;
		return this.position().add(Mth.cos(yaw) * SHOULDER_OUT, SHOULDER_UP, Mth.sin(yaw) * SHOULDER_OUT)
				.add(this.calculateViewVector(this.getXRot(), this.yHeadRot).scale(ARM_LENGTH));
	}

	/** He does not start on another spell when he could be on his way. */
	@Override
	public boolean isTooBusyToCast() {
		return this.isChanneling() || this.stepping || this.wantsStep();
	}

	@Override
	public void channel(Entity spell) {
		this.heldSpell.hold(spell);
	}

	@Override
	public boolean isChanneling() {
		return this.heldSpell.isHeld();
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

	@Override
	protected void playStepSound(BlockPos pos, BlockState state) {
		this.playSound(this.getStepSound(), 0.15F, 1.0F);
	}

	@Nullable
	protected SoundEvent getStepSound() {
		return stepSound != null ? stepSound.get() : null;
	}
}
