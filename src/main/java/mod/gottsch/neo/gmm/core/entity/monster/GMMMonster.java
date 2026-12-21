package mod.gottsch.neo.gmm.core.entity.monster;




import mod.gottsch.neo.gmm.core.util.SaveData;
import mod.gottsch.neo.gmm.core.util.LegacyMobData;
import mod.gottsch.neo.gmm.core.GMM;
import net.minecraft.resources.Identifier;
import net.minecraft.core.Holder;
import mod.gottsch.neo.gmm.core.config.MobConfig;
import mod.gottsch.neo.gmm.core.config.MobConfigHelper;
import mod.gottsch.neo.gmm.core.entity.ownership.Ownership;
import mod.gottsch.neo.gmm.core.util.Anchor;
import mod.gottsch.neo.gmm.core.entity.ownership.OwnershipType;
import mod.gottsch.neo.gmm.core.entity.ownership.ThrallOrder;
import mod.gottsch.neo.gmm.core.util.CompanionSpawner;
import mod.gottsch.neo.gmm.core.util.SunBurn;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.entity.EntityReference;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.players.OldUsersConverter;
import net.minecraft.tags.TagKey;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.OwnableEntity;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.targeting.TargetingConditions;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Predicate;

/**
 * @author by Mark Gottschling on 11/2/2025
 */
public abstract class GMMMonster extends Monster implements OwnableEntity, IGMMMonster {
    /**
     * Id of the permanent random stat bonus rolled in {@code finalizeSpawn} (Orc, ghouls, Iron Skeleton).
     * 1.21 identifies attribute modifiers by id, not by a random UUID; one id is enough because each
     * mob adds at most one bonus per attribute. Mirrors vanilla's {@code minecraft:random_spawn_bonus}.
     */
    public static final Identifier RANDOM_SPAWN_BONUS_ID = Identifier.fromNamespaceAndPath(GMM.MOD_ID, "random_spawn_bonus");

    /* the owner's UUID.
     * an owner in GMM is any entity that summons or conjures another entity.
     */
    protected static final EntityDataAccessor<Optional<EntityReference<LivingEntity>>> DATA_OWNERUUID_ID = SynchedEntityData.defineId(GMMMonster.class, EntityDataSerializers.OPTIONAL_LIVING_ENTITY_REFERENCE);

    // ownership kind + summon lifespan are server-side only (see Ownership); the owner UUID above is
    // synced because it predates this and may be wanted client-side.
    private OwnershipType ownershipType = OwnershipType.NONE;
    private int remainingLifespan = -1;
    private ThrallOrder thrallOrder = ThrallOrder.FOLLOW;
    @Nullable
    private BlockPos guardPos;
    private final List<UUID> thralls = new ArrayList<>();

    protected GMMMonster(EntityType<? extends Monster> entityType, Level level) {
        super(entityType, level);
    }

    public final TargetingConditions.Selector playerNotOwner = (entity, level) -> {
        if (entity instanceof Player) {
            return getOwnerId() == null || !getOwnerId().equals(entity.getUUID());
        }
        return true;
    };

    @Override
    public void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DATA_OWNERUUID_ID, Optional.empty());
    }

    @Override
    protected void customServerAiStep(ServerLevel level) {
        super.customServerAiStep(level);
        Ownership.tickLifespan(this);
    }

    /**
     * Every GMM monster reads optional vanilla-attribute overrides from its own {@code gmm:mob_config}
     * entry, applied on top of whatever {@code createAttributes()} set. A key is only touched when the
     * config explicitly sets it, so a mob with no overrides behaves exactly as before. Subclasses that
     * already override {@code finalizeSpawn} pick this up automatically as long as they call
     * {@code super.finalizeSpawn(...)}, which all of GMM's mobs do.
     *
     * <p>Also the single hook point for spawn-time companions (see {@link #getCompanionPool()}).
     */
    @Override
    public SpawnGroupData finalizeSpawn(ServerLevelAccessor level, DifficultyInstance difficulty,
                                         EntitySpawnReason spawnType, @Nullable SpawnGroupData spawnGroupData) {
        spawnGroupData = super.finalizeSpawn(level, difficulty, spawnType, spawnGroupData);
        applyConfigAttributes(MobConfigHelper.get(level, EntityType.getKey(this.getType())));
        trySpawnCompanions(level, spawnType);
        return spawnGroupData;
    }

    /**
     * Overwrites an attribute's base value with the config entry when present, leaving the
     * code-side {@code createAttributes()} default untouched otherwise. Max health also heals the
     * mob to its (possibly new) max, since this only ever runs once, at spawn.
     */
    private void applyConfigAttributes(MobConfig config) {
        applyAttribute(Attributes.MAX_HEALTH, config, "maxHealth", true);
        applyAttribute(Attributes.MOVEMENT_SPEED, config, "movementSpeed", false);
        applyAttribute(Attributes.ATTACK_DAMAGE, config, "attackDamage", false);
        applyAttribute(Attributes.ATTACK_KNOCKBACK, config, "attackKnockback", false);
        applyAttribute(Attributes.KNOCKBACK_RESISTANCE, config, "knockbackResistance", false);
        applyAttribute(Attributes.ARMOR, config, "armor", false);
        applyAttribute(Attributes.ARMOR_TOUGHNESS, config, "armorToughness", false);
    }

    private void applyAttribute(Holder<Attribute> attribute, MobConfig config, String key, boolean healToFull) {
        Double value = config.properties().get(key);
        if (value == null) {
            return;
        }
        AttributeInstance instance = this.getAttribute(attribute);
        if (instance == null) {
            return;
        }
        instance.setBaseValue(value);
        if (healToFull) {
            this.setHealth(this.getMaxHealth());
        }
    }

    /**
     * Opt-in hook for spawn-time companions/escorts (e.g. a Beholder's minions). {@code null} by
     * default (no companions); a subclass overrides it to return its own {@code gmm:<mob>/companions}
     * tag (see {@code GMMTags.EntityTypes} for the per-caster reasoning). Tunable via
     * {@code gmm:mob_config}: {@code spawnCompanions} (flag, default {@code true}), {@code
     * companionChance} (0.0-1.0, default {@code 1.0}), {@code companionMin}/{@code companionMax}
     * (default 1/2).
     */
    @Nullable
    protected TagKey<EntityType<?>> getCompanionPool() {
        return null;
    }

    /**
     * Spawn types that may trigger the tag-driven auto-spawn: real wild spawns, plus the two ways a
     * person deliberately places one (spawn egg, {@code /summon}). <b>The actual runaway/cyclical-
     * spawning guard is not this list</b> — it's that {@link CompanionSpawner} always finalizes a
     * companion with {@code EntitySpawnReason.MOB_SUMMONED}, a type deliberately left out of this list. As
     * long as {@code MOB_SUMMONED} is never in here, recursion is capped at exactly one level by
     * construction (no depth counter or NBT marker needed) no matter how permissive the rest of this
     * list is — so it's safe to widen this further later (e.g. mob spawners) without touching the
     * safety guarantee at all. A consumer that wants a hand-picked, one-off escort (e.g. a mini-boss
     * room spawner) can bypass this entirely and call {@link CompanionSpawner} directly instead.
     */
    private static boolean triggersCompanions(EntitySpawnReason spawnType) {
        return spawnType == EntitySpawnReason.NATURAL;
    }

    private void trySpawnCompanions(ServerLevelAccessor level, EntitySpawnReason spawnType) {
        TagKey<EntityType<?>> pool = getCompanionPool();
        if (pool == null || !triggersCompanions(spawnType)) {
            return;
        }
        MobConfig config = MobConfigHelper.get(this);
        if (!config.flag("spawnCompanions", true) || this.random.nextDouble() >= config.number("companionChance", 1.0D)) {
            return;
        }
        int min = (int) config.number("companionMin", 1);
        int max = Math.max(min, (int) config.number("companionMax", 2));
        int count = min >= max ? min : min + this.random.nextInt(max - min + 1);
        CompanionSpawner.spawnNear(this, pool, count);
    }

    @Override
    public void addAdditionalSaveData(ValueOutput tag) {
        super.addAdditionalSaveData(tag);
        Ownership.save(tag, this);
        Ownership.saveThralls(tag, thralls);
    }

    @Override
    public void readAdditionalSaveData(ValueInput tag) {
        super.readAdditionalSaveData(tag);
        LegacyMobData.upgrade(this, tag);
        Ownership.load(tag, this);
        Ownership.loadThralls(tag, thralls);
        Anchor.loadLegacy(tag, this);
        // legacy fallback: a pre-UUID "Owner" stored as a player name string.
        String legacyOwner = SaveData.stringIfString(tag, Ownership.TAG_OWNER);
        if (getOwnerId() == null && !legacyOwner.isEmpty() && this.level().getServer() != null) {
            UUID uuid = OldUsersConverter.convertMobOwnerIfNecessary(this.level().getServer(), legacyOwner);
            if (uuid != null) {
                try {
                    this.setOwnerId(uuid);
                } catch (Throwable throwable) {
                }
            }
        }
    }

    /** Satisfies vanilla {@link OwnableEntity}, which fixes this exact method name -- {@link #getOwnerId()}
     * (GMM's own {@link mod.gottsch.neo.gmm.core.entity.ownership.IOwnable} contract) just delegates here. */
    @Override
    @Nullable
    public EntityReference<LivingEntity> getOwnerReference() {
        return this.entityData.get(DATA_OWNERUUID_ID).orElse(null);
    }

    @Nullable
    public UUID getOwnerUUID() {
        EntityReference<LivingEntity> owner = getOwnerReference();
        return owner == null ? null : owner.getUUID();
    }

    @Override
    @Nullable
    public UUID getOwnerId() {
        return getOwnerUUID();
    }

    @Override
    public void setOwnerId(@Nullable UUID uuid) {
        this.entityData.set(DATA_OWNERUUID_ID, Optional.ofNullable(uuid).map(EntityReference::of));
    }

    @Override
    public OwnershipType getOwnershipType() {
        return ownershipType;
    }

    @Override
    public void setOwnershipType(OwnershipType type) {
        this.ownershipType = type == null ? OwnershipType.NONE : type;
    }

    @Override
    public int getRemainingLifespan() {
        return remainingLifespan;
    }

    @Override
    public void setRemainingLifespan(int ticks) {
        this.remainingLifespan = ticks;
    }

    @Override
    public ThrallOrder getThrallOrder() {
        return thrallOrder;
    }

    @Override
    public void setThrallOrder(ThrallOrder order) {
        this.thrallOrder = order == null ? ThrallOrder.FOLLOW : order;
    }

    @Nullable
    @Override
    public BlockPos getGuardPos() {
        return guardPos;
    }

    @Override
    public void setGuardPos(@Nullable BlockPos pos) {
        this.guardPos = pos;
    }

    @Override
    public List<UUID> getThralls() {
        return thralls;
    }

    /** Undead behaviour a class can give itself without a tag; see {@link IGMMMonster#isUndead}. */
    @Override
    public boolean isInvertedHealAndHarm() {
        return isUndead() || super.isInvertedHealAndHarm();
    }

    @Override
    public boolean canBeAffected(MobEffectInstance effect) {
        if (isUndead() && (effect.is(MobEffects.POISON) || effect.is(MobEffects.REGENERATION))) {
            return false;
        }
        return super.canBeAffected(effect);
    }

    /**
     * Resolves the owner (the entity that summoned/conjured this mob) from the stored UUID.
     * Handles both player owners and mob owners (the latter only resolvable server-side).
     *
     * @return the owning LivingEntity, or null if there is no owner or it can't be resolved.
     */
    @Nullable
    public LivingEntity getSummonedOwner() {
        return Ownership.resolveOwner(this);
    }

    // --- anchoring (a mob posted to guard a position) ---------------------------------------------
    //
    // See Anchor for the whole of why this is not just restrictTo(): vanilla neither persists the
    // restriction nor lets it gate despawning. Everything here is inert on a mob nobody anchored.

    /**
     * An anchored mob never despawns. The restriction IS the persistence flag, so a consumer that
     * posts a guardian gets both from one call and there is no second thing to remember.
     */
    @Override
    public void checkDespawn() {
        if (this.hasHome()) {
            return;
        }
        super.checkDespawn();
    }

    /**
     * The anchor holds while idle and lets go while engaged.
     *
     * <p>{@code WaterAvoidingRandomStrollGoal} picks its candidate positions through this method, so
     * an unqualified restriction does not merely fail to leash a mob mid-fight &mdash; it makes one
     * that chased an intruder out of its room keep trying to wander back for the rest of its life.
     * {@code hasRestriction()}/{@code getRestrictCenter()}/{@code getRestrictRadius()} are left
     * untouched, so {@link #checkDespawn} and anything else reading the post keep working off the
     * original placement however far combat has dragged the mob since.</p>
     */
    @Override
    public boolean isWithinHome(BlockPos pos) {
        if (isAnchorSuspended()) {
            return true;
        }
        return super.isWithinHome(pos);
    }

    /**
     * Whether the anchor is currently suspended. Default: while the mob has a target.
     *
     * <p>Overridden by mobs with a dormant/active split of their own, where "engaged" is a phase
     * rather than a target &mdash; a buried grave zombie and an unactivated suit of armour both have
     * an anchor that must hold through more than just "no target yet".</p>
     */
    protected boolean isAnchorSuspended() {
        return this.getTarget() != null;
    }

    /** Vanilla's daylight-burn test, which 26.1 made private to {@code Mob}; see {@link SunBurn}. */
    protected boolean isSunBurnTick() {
        return SunBurn.isSunBurnTick(this);
    }
}
