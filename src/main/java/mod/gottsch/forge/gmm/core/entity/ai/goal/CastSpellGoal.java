package mod.gottsch.forge.gmm.core.entity.ai.goal;

import mod.gottsch.forge.gmm.core.entity.monster.ICastingMob;
import net.minecraft.core.particles.DustParticleOptions;
import org.jetbrains.annotations.Nullable;
import mod.gottsch.forge.gottschcore.random.WeightedCollection;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.phys.Vec3;

import java.util.function.BooleanSupplier;

/**
 * A reusable "charge up, then cast" spell goal for any {@link Mob}. The goal handles the
 * range/line-of-sight check and the charge-up timer; the consumer supplies a {@link SpellLauncher}
 * that creates and launches whatever spell projectile it likes, so this class has no knowledge of
 * any concrete spell and can live in the shared library.
 * <p>
 * Generalized from Dungeon Denizens' WeightedCastProjectileGoal (multi-spell, weighted) and
 * CastParalysisGoal (its single-spell special case) -- {@link #CastSpellGoal(Mob, int, SpellLauncher)}
 * covers the latter by wrapping a single-entry {@link WeightedCollection}.
 * <p>
 * The charge-up telegraph particle ({@link ParticleTypes#WITCH} by default, or {@code null} to disable
 * the telegraph entirely) and the post-cast cooldown (0 ticks by default, i.e. it can start charging
 * again immediately) are both consumer-tunable via the full constructor -- added when Bodak's Withering
 * Gaze needed a real gap between casts instead of firing again the instant a charge completes, and
 * turned out to also need the telegraph disabled outright (Bodak already has its own dedicated smoke
 * telegraph tied to Death Gaze; layering the goal's own particle on top -- even recolored to match --
 * read as a second, redundant cue rather than reusing the existing one). Every pre-existing constructor
 * still defaults to {@code ParticleTypes.WITCH} / no cooldown, so every existing caster (Beholder,
 * Gazer, DeathTyrant, Spectator, Shadowlord, OrcShaman) is unaffected.
 *
 * <p>
 * A spell wrapped in {@link #telegraphed(int, SpellLauncher)} colors its own motes. A caster that
 * implements {@link ICastingMob} is told when a charge starts and ends and in what color, and may
 * supply the point the motes gather at. {@link #interrupt()} breaks a charge.
 *
 * @author Mark Gottschling on 7/1/2026
 */
public class CastSpellGoal extends Goal {
    private static final int DEFAULT_CHARGE_TIME = 80;
    /** Draws from the pool in search of a spell that can be cast now, before giving up until next tick. */
    private static final int MAX_DRAWS = 20;

    /**
     * Creates and launches a spell projectile from the given spawn point toward the target.
     * The goal computes the spawn point (in front of the caster, at half-height); the launcher
     * owns the projectile type and computes its own direction/velocity toward the target.
     */
    @FunctionalInterface
    public interface SpellLauncher {
        void cast(Mob caster, LivingEntity target, double x, double y, double z);

        /** RGB of this spell's charge-up motes, or -1 to use the goal's own telegraph particle. */
        default int chargeColor() {
            return -1;
        }

        /** Asked as a charge is about to begin. False passes this spell over for another in the pool. */
        default boolean canCast(Mob caster, LivingEntity target) {
            return true;
        }

        /** Ticks this spell takes to charge; {@code usual} is the goal's own. */
        default int chargeTime(Mob caster, int usual) {
            return usual;
        }

        /** Called on each tick of the charge, from 1 to {@code total}, for a spell with a warning of its own. */
        default void charging(Mob caster, LivingEntity target, int tick, int total) {
        }
    }

    /** {@code launcher}, with charge-up motes in the given RGB so a player can read which spell is coming. */
    public static SpellLauncher telegraphed(int rgb, SpellLauncher launcher) {
        return new SpellLauncher() {
            @Override
            public void cast(Mob caster, LivingEntity target, double x, double y, double z) {
                launcher.cast(caster, target, x, y, z);
            }

            @Override
            public int chargeColor() {
                return rgb;
            }
        };
    }

    /** {@code spells} if there are any, or else a pool of only {@code single}, or null for neither. */
    @Nullable
    public static WeightedCollection<Integer, SpellLauncher> pool(@Nullable WeightedCollection<Integer, SpellLauncher> spells,
                                                                 @Nullable SpellLauncher single) {
        return spells != null || single == null ? spells : new WeightedCollection<Integer, SpellLauncher>().add(1, single);
    }

    private final Mob mob;
    private final WeightedCollection<Integer, SpellLauncher> spells;
    private final int chargeTime;
    /** Extra "don't cast in melee" buffer beyond the caster's own attack reach; 0 = attack reach only. */
    private final double meleeDistance;
    /** Ticks of cooldown after a completed cast before charging can start again; 0 = no cooldown. */
    private final int cooldownTime;
    private final ParticleOptions particle;
    private int chargeTimeCount;
    /** Ticks the spell being charged takes. */
    private int chargeTimeNeeded;
    /** The spell being charged, chosen as the charge begins so the telegraph can show which it is. */
    @Nullable
    private SpellLauncher charging;
    /**
     * Game-time (see {@code Level#getGameTime()}) at which the cooldown from the last cast expires.
     * A timestamp rather than a decrementing counter, since this goal isn't guaranteed to keep ticking
     * while it's not the selected/running goal (canUse() is what needs to see the cooldown, not tick()).
     */
    private long cooldownUntilTime;
    /** A spell outside the weighted pool, cast in its place whenever {@link #firstReady} allows. */
    @Nullable
    private SpellLauncher first;
    private BooleanSupplier firstReady = () -> false;

    public CastSpellGoal(Mob caster, WeightedCollection<Integer, SpellLauncher> spells) {
        this(caster, DEFAULT_CHARGE_TIME, spells);
    }

    public CastSpellGoal(Mob caster, int chargeTime, WeightedCollection<Integer, SpellLauncher> spells) {
        this(caster, chargeTime, 0D, spells);
    }

    public CastSpellGoal(Mob caster, int chargeTime, double meleeDistance, WeightedCollection<Integer, SpellLauncher> spells) {
        this(caster, chargeTime, meleeDistance, 0, ParticleTypes.WITCH, spells);
    }

    public CastSpellGoal(Mob caster, int chargeTime, SpellLauncher singleSpell) {
        this(caster, chargeTime, 0D, singleSpell);
    }

    public CastSpellGoal(Mob caster, int chargeTime, double meleeDistance, SpellLauncher singleSpell) {
        this(caster, chargeTime, meleeDistance, new WeightedCollection<Integer, SpellLauncher>().add(1, singleSpell));
    }

    /** Full constructor: consumer-tunable cooldown and charge-telegraph particle. */
    public CastSpellGoal(Mob caster, int chargeTime, double meleeDistance, int cooldownTime, ParticleOptions particle,
                          WeightedCollection<Integer, SpellLauncher> spells) {
        this.mob = caster;
        this.spells = spells;
        this.chargeTime = chargeTime;
        this.meleeDistance = meleeDistance;
        this.cooldownTime = cooldownTime;
        this.particle = particle;
    }

    /** Full constructor, single-spell convenience. */
    public CastSpellGoal(Mob caster, int chargeTime, double meleeDistance, int cooldownTime, ParticleOptions particle,
                          SpellLauncher singleSpell) {
        this(caster, chargeTime, meleeDistance, cooldownTime, particle,
                new WeightedCollection<Integer, SpellLauncher>().add(1, singleSpell));
    }

    /** Cast {@code spell} ahead of the pool whenever {@code ready} says so, as a charge begins. */
    public CastSpellGoal castFirst(SpellLauncher spell, BooleanSupplier ready) {
        this.first = spell;
        this.firstReady = ready;
        return this;
    }

    @Override
    public boolean canUse() {
        if (this.mob.getTarget() == null) {
            return false;
        }
        if (this.mob instanceof ICastingMob caster && caster.isTooBusyToCast()) {
            // the cooldown runs from the end of a spell that is held
            this.cooldownUntilTime = this.mob.level().getGameTime() + this.cooldownTime;
            return false;
        }
        if (this.cooldownTime > 0 && this.mob.level().getGameTime() < this.cooldownUntilTime) {
            return false;
        }
        double minDistSqr = Math.max(this.meleeDistance, this.getAttackReachSqr(mob.getTarget()));
        return this.mob.distanceToSqr(mob.getTarget().getX(), mob.getTarget().getY(), mob.getTarget().getZ()) > minDistSqr;
    }

    @Override
    public void start() {
        this.chargeTimeCount = 0;
        this.charging = null;
    }

    @Override
    public void stop() {
        endCharge();
    }

    private void endCharge() {
        this.chargeTimeCount = 0;
        this.charging = null;
        if (this.mob instanceof ICastingMob caster) {
            caster.setCasting(false);
        }
    }

    /**
     * Break the spell being charged and start the cooldown, for a caster whose concentration can be
     * broken. Nothing calls this by default. Returns false when there was no charge to break.
     */
    public boolean interrupt() {
        if (this.charging == null) {
            return false;
        }
        endCharge();
        this.cooldownUntilTime = this.mob.level().getGameTime() + this.cooldownTime;
        return true;
    }

    @Override
    public boolean requiresUpdateEveryTick() {
        return true;
    }

    @Override
    public void tick() {
        LivingEntity target = this.mob.getTarget();
        if (target != null) {
            if (target.distanceToSqr(this.mob) < 4096.0D && this.mob.hasLineOfSight(target)) {
                if (this.charging == null) {
                    if (isResting()) {
                        return;
                    }
                    this.charging = this.first != null && this.firstReady.getAsBoolean() ? this.first : choose(target);
                    if (this.charging == null) {
                        return;
                    }
                    this.chargeTimeNeeded = this.charging.chargeTime(this.mob, this.chargeTime);
                    if (this.mob instanceof ICastingMob caster) {
                        caster.setCastColor(this.charging.chargeColor());
                        caster.setCasting(true);
                    }
                }
                ++this.chargeTimeCount;
                this.charging.charging(this.mob, target, this.chargeTimeCount, this.chargeTimeNeeded);

                // charge-up telegraph: a few motes around the caster every few ticks, same idiom as
                // EnthrallGoal, generalized here so every CastSpellGoal-driven spell gets a cast tell
                // for free rather than each spell/goal re-adding its own. A null particle turns this
                // off entirely -- for a consumer (e.g. Bodak) that already has its own dedicated
                // charge telegraph and doesn't want a second, unrelated one layered on top.
                int color = this.charging.chargeColor();
                ParticleOptions motes = color < 0 ? this.particle
                        : new DustParticleOptions(Vec3.fromRGB24(color).toVector3f(), 1.0F);
                if (motes != null && this.chargeTimeCount % 5 == 0 && mob.level() instanceof ServerLevel serverLevel) {
                    Vec3 focus = this.mob instanceof ICastingMob caster ? caster.getCastingPoint() : null;
                    if (focus != null) {
                        serverLevel.sendParticles(motes, focus.x, focus.y, focus.z, 4, 0.15D, 0.15D, 0.15D, 0.01D);
                    } else {
                        serverLevel.sendParticles(motes, mob.getX(), mob.getY() + mob.getBbHeight() * 0.7D, mob.getZ(),
                                3, mob.getBbWidth() * 0.3D, 0.2D, mob.getBbWidth() * 0.3D, 0.01D);
                    }
                }

                if (this.chargeTimeCount >= this.chargeTimeNeeded) {
                    Vec3 view = this.mob.getViewVector(1.0F);
                    double x = this.mob.getX() + view.x * 2.0D;
                    double y = this.mob.getY(0.5D);
                    double z = this.mob.getZ() + view.z * 2.0D;

                    SpellLauncher spell = this.charging;
                    endCharge();
                    spell.cast(this.mob, target, x, y, z);
                    if (this.cooldownTime > 0) {
                        this.cooldownUntilTime = this.mob.level().getGameTime() + this.cooldownTime;
                    }
                    this.mob.playSound(SoundEvents.SPLASH_POTION_THROW, 0.5F, 0.4F / (mob.getRandom().nextFloat() * 0.4F + 0.8F));
                }
            } else if (this.chargeTimeCount > 0 && --this.chargeTimeCount == 0) {
                endCharge();
            }
        }
    }

    /**
     * Holding a spell already cast, or cooling down from the last. The goal can tick once more after a cast
     * before {@link #canUse} is asked again, and must not begin another charge then.
     */
    private boolean isResting() {
        return this.mob instanceof ICastingMob caster && caster.isTooBusyToCast()
                || this.cooldownTime > 0 && this.mob.level().getGameTime() < this.cooldownUntilTime;
    }

    /** A spell from the pool that can be cast now, or null if none was drawn. */
    @Nullable
    private SpellLauncher choose(LivingEntity target) {
        for (int i = 0; i < MAX_DRAWS; i++) {
            SpellLauncher spell = this.spells.next();
            if (spell.canCast(this.mob, target)) {
                return spell;
            }
        }
        return null;
    }

    protected double getAttackReachSqr(LivingEntity entity) {
        return (double) (this.mob.getBbWidth() * 2.0F * this.mob.getBbWidth() * 2.0F + entity.getBbWidth());
    }
}
