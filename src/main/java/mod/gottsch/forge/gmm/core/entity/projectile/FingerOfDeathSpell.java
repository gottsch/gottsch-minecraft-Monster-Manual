/*
 * This file is part of gottsch's Monster Manual.
 * Copyright (c) 2026 Mark Gottschling (gottsch)
 *
 * gottsch's Monster Manual is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Lesser General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 *
 * gottsch's Monster Manual is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 * GNU Lesser General Public License for more details.
 *
 * You should have received a copy of the GNU Lesser General Public License
 * along with gottsch's Monster Manual.  If not, see <http://www.gnu.org/licenses/lgpl>.
 */
package mod.gottsch.forge.gmm.core.entity.projectile;

import mod.gottsch.forge.gmm.core.config.MobConfigHelper;
import mod.gottsch.forge.gmm.core.damagesource.GMMDamageTypes;
import mod.gottsch.forge.gmm.core.effect.GMMMobEffects;
import mod.gottsch.forge.gmm.core.entity.ai.goal.CastSpellGoal;
import mod.gottsch.forge.gmm.core.entity.monster.ICastingMob;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/**
 * D&amp;D's Finger of Death: after a long charge that nobody could miss, a fast bolt that goes through
 * armor. What stops it:
 * <ul>
 *     <li>a melee hit on the caster during the charge, or cover from it;</li>
 *     <li>a raised shield, which is then knocked out for five seconds, as by an axe;</li>
 *     <li>{@link GMMMobEffects#DEATH_WARD}, which cancels one and is used up. The shield goes first.</li>
 * </ul>
 * Protection and Resistance reduce it, and it does the same damage at every difficulty.
 *
 * <p>Uses {@code gmm:finger_of_death_spell}, which is in {@code minecraft:bypasses_armor}. That puts it
 * past vanilla's shields as well, so the shield is this class's own doing. {@code gmm:mob_config} keys,
 * under this projectile's own type id: {@code damage} (14), {@code chargeTime} (100 ticks),
 * {@code speed} (1.6 blocks a tick) and {@code lifetime} (30 ticks).
 *
 * @author Mark Gottschling on 12/27/2026
 */
public class FingerOfDeathSpell extends StraightSpell {
    /** The color a caster's hand glows for this spell: a cold, pale green. */
    public static final int COLOR = 0xB6FFC4;

    private static final ParticleOptions MOTE = new DustParticleOptions(Vec3.fromRGB24(COLOR).toVector3f(), 1.0F);
    /** Motes to a tick of flight: at its speed one would leave dots, not a streak. */
    private static final int STREAK = 6;

    private static final byte SHIELD_DISABLED_EVENT = 30;
    /** Ticks between the bells that count the charge down. */
    private static final int BELL_INTERVAL = 20;

    public FingerOfDeathSpell(EntityType<FingerOfDeathSpell> entityType, Level level) {
        super(entityType, level);
    }

    public static void cast(EntityType<FingerOfDeathSpell> type, LivingEntity caster, LivingEntity target) {
        FingerOfDeathSpell bolt = new FingerOfDeathSpell(type, caster.level());
        launch(bolt, caster, target);
        bolt.playSound(SoundEvents.WITHER_SHOOT, 1.0F, 0.6F);
    }

    /** For a caster's pool: its own long charge, and never at someone a {@link DarkStarSpell} has hold of. */
    public static CastSpellGoal.SpellLauncher launcher(EntityType<FingerOfDeathSpell> type) {
        return new CastSpellGoal.SpellLauncher() {
            @Override
            public void cast(Mob caster, LivingEntity target, double x, double y, double z) {
                FingerOfDeathSpell.cast(type, caster, target);
            }

            @Override
            public int chargeColor() {
                return COLOR;
            }

            @Override
            public boolean canCast(Mob caster, LivingEntity target) {
                return !DarkStarSpell.isNear(target);
            }

            @Override
            public int chargeTime(Mob caster, int usual) {
                return (int) MobConfigHelper.get(caster.level(), EntityType.getKey(type)).number("chargeTime", 100);
            }

            @Override
            public void charging(Mob caster, LivingEntity target, int tick, int total) {
                warn(caster, target, tick, total);
            }
        };
    }

    /** A bell that climbs as the time runs out, and a ring of motes closing on the hand. None leave it: that would look like the bolt. */
    private static void warn(Mob caster, LivingEntity target, int tick, int total) {
        if (tick % BELL_INTERVAL == 1) {
            caster.playSound(SoundEvents.BELL_BLOCK, 2.0F, 0.5F + 0.5F * tick / total);
        }
        if (caster.level() instanceof ServerLevel level) {
            Vec3 hand = caster instanceof ICastingMob mob ? mob.getCastingPoint() : null;
            Vec3 from = hand == null ? caster.getEyePosition() : hand;
            double out = 0.15D + 0.75D * (1.0D - (double) tick / total);
            for (int i = 0; i < 2; i++) {
                double angle = tick * 0.35D + i * Math.PI;
                level.sendParticles(MOTE, from.x + Math.cos(angle) * out, from.y + Math.sin(angle * 0.7D) * out * 0.5D,
                        from.z + Math.sin(angle) * out, 1, 0.0D, 0.0D, 0.0D, 0.0D);
            }
        }
    }

    @Override
    protected double getSpeed() {
        return MobConfigHelper.get(this).number("speed", 1.6D);
    }

    @Override
    protected int getLifetime() {
        return (int) MobConfigHelper.get(this).number("lifetime", 30);
    }

    @Override
    protected void onHitEntity(EntityHitResult hitResult) {
        super.onHitEntity(hitResult);
        if (this.level() instanceof ServerLevel level) {
            if (hitResult.getEntity() instanceof LivingEntity victim && stopped(level, victim)) {
                return;
            }
            hitResult.getEntity().hurt(GMMDamageTypes.source(level, GMMDamageTypes.FINGER_OF_DEATH_SPELL, this, this.getOwner()),
                    (float) MobConfigHelper.get(this).number("damage", 14.0D));
        }
    }

    private boolean stopped(ServerLevel level, LivingEntity victim) {
        if (victim.isInvulnerable() || victim instanceof Player player && player.getAbilities().invulnerable) {
            return false;       // it does nothing to them, so it must not use up what they have
        }
        if (isShieldedFrom(victim)) {
            if (victim instanceof Player player) {
                player.disableShield(true);
            } else {
                victim.stopUsingItem();
                level.broadcastEntityEvent(victim, SHIELD_DISABLED_EVENT);
            }
            return true;
        }
        return GMMMobEffects.spendDeathWard(victim);
    }

    /** Vanilla's own test of a shield: raised, and facing where the bolt came from. */
    private boolean isShieldedFrom(LivingEntity victim) {
        Vec3 heading = getHeading().multiply(1.0D, 0.0D, 1.0D);
        Vec3 view = victim.getViewVector(1.0F).multiply(1.0D, 0.0D, 1.0D);
        return victim.isBlocking() && heading.normalize().dot(view) < 0.0D;
    }

    @Override
    protected void onHit(HitResult hitResult) {
        super.onHit(hitResult);
        if (this.level() instanceof ServerLevel level) {
            Vec3 at = hitResult.getLocation();
            level.sendParticles(ParticleTypes.SOUL, at.x, at.y, at.z, 12, 0.2D, 0.2D, 0.2D, 0.05D);
            this.playSound(SoundEvents.SOUL_ESCAPE, 2.0F, 0.6F);
            this.discard();
        }
    }

    @Override
    protected ParticleOptions getTrailParticle() {
        return MOTE;
    }

    @Override
    protected void fly() {
        Vec3 from = this.position();
        super.fly();
        if (this.level().isClientSide) {
            for (int i = 1; i < STREAK; i++) {
                Vec3 at = from.lerp(this.position(), (double) i / STREAK);
                this.level().addParticle(MOTE, at.x, at.y + this.getBbHeight() / 2.0D, at.z, 0.0D, 0.0D, 0.0D);
            }
        }
    }
}
