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
import mod.gottsch.forge.gmm.core.effect.GMMMobEffects;
import mod.gottsch.forge.gmm.core.tag.GMMTags;
import net.minecraft.core.particles.ItemParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import java.util.UUID;
import javax.annotation.Nullable;

/**
 * A web spider's web: a low net on the floor that slows whoever is in it, far less than a cobweb does. It is
 * an entity, so nothing is placed in the world. Any blow cuts at it, a weapon's in one or two; fire and lava
 * take it too, and it falls apart by itself.
 *
 * <p>{@code gmm:mob_config} keys, under the web's own type id: {@code duration} (300 ticks),
 * {@code slowness} (4, each a tenth of walking speed), {@code toughness} (3 damage).
 *
 * @author Mark Gottschling on 12/28/2026
 */
public class WebSnare extends Entity {
    public static final float WIDTH = 1.5F;
    public static final float HEIGHT = 0.4F;

    private static final String AGE_TAG = "age";
    private static final String CUT_TAG = "cut";
    private static final String OWNER_TAG = "owner";
    private static final int HOLD_TICKS = 8;

    private int age;
    /** Damage taken. */
    private float cut;
    @Nullable
    private UUID owner;

    public WebSnare(EntityType<? extends WebSnare> entityType, Level level) {
        super(entityType, level);
    }

    /** Put one down, or make one that is already there as good as new. */
    public static void spread(EntityType<? extends WebSnare> type, Level level, Vec3 at, @Nullable Entity owner) {
        WebSnare web = type.create(level);
        web.moveTo(at.x, at.y, at.z, 0.0F, 0.0F);
        web.owner = owner == null ? null : owner.getUUID();
        for (WebSnare old : level.getEntitiesOfClass(WebSnare.class, web.getBoundingBox())) {
            if (old.distanceToSqr(at) < 0.5D) {
                old.age = 0;
                old.cut = 0.0F;
                return;
            }
        }
        level.addFreshEntity(web);
        web.playSound(SoundEvents.WOOL_PLACE, 0.8F, 1.3F);
    }

    @Override
    protected void defineSynchedData() {
    }

    @Override
    public void tick() {
        super.tick();
        for (LivingEntity victim : this.level().getEntitiesOfClass(LivingEntity.class, this.getBoundingBox(), this::holds)) {
            hold(victim);
        }
        if (!this.level().isClientSide && (++this.age >= number("duration", 300.0D) || this.age % 10 == 0 && !isSupported())) {
            tear();
        }
    }

    /** Whether this web catches {@code victim}: not its spider, nor {@code gmm:web_immune}. */
    public boolean holds(LivingEntity victim) {
        return victim.isAlive() && !victim.isSpectator() && !victim.getUUID().equals(this.owner)
                && !victim.getType().is(GMMTags.EntityTypes.WEB_IMMUNE)
                && !(victim instanceof Player player && player.getAbilities().flying);
    }

    private void hold(LivingEntity victim) {
        // it clings, so it can't be hopped across
        if (victim.isControlledByLocalInstance() && victim.getDeltaMovement().y > 0.0D) {
            victim.setDeltaMovement(victim.getDeltaMovement().multiply(1.0D, 0.5D, 1.0D));
        }
        int slowness = (int) number("slowness", 4.0D);
        if (this.level().isClientSide || slowness < 1) {
            return;
        }
        // renewed a little before it runs out, rather than sent every tick
        MobEffectInstance held = victim.getEffect(GMMMobEffects.WEBBED.get());
        if (held == null || held.getDuration() <= HOLD_TICKS / 2) {
            victim.addEffect(new MobEffectInstance(GMMMobEffects.WEBBED.get(), HOLD_TICKS, Math.min(slowness, 9) - 1, false, false, true), this);
        }
    }

    private boolean isSupported() {
        return this.level().getBlockCollisions(this, this.getBoundingBox().move(0.0D, -0.1D, 0.0D)).iterator().hasNext();
    }

    private double number(String key, double fallback) {
        return MobConfigHelper.get(this).number(key, fallback);
    }

    private void tear() {
        if (this.level() instanceof ServerLevel level) {
            level.sendParticles(new ItemParticleOption(ParticleTypes.ITEM, new ItemStack(Items.STRING)), this.getX(), this.getY() + 0.1D,
                    this.getZ(), 12, 0.4D, 0.05D, 0.4D, 0.02D);
        }
        this.playSound(SoundEvents.WOOL_BREAK, 0.7F, 1.4F);
        this.discard();
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (this.isRemoved() || this.isInvulnerableTo(source)) {
            return false;
        }
        if (!this.level().isClientSide) {
            this.cut += amount;
            if (this.cut >= number("toughness", 3.0D)) {
                tear();
            } else {
                this.playSound(SoundEvents.WOOL_HIT, 0.7F, 1.4F);
            }
        }
        return true;
    }

    @Override
    public boolean isPickable() {
        return !this.isRemoved();
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
        tag.putInt(AGE_TAG, this.age);
        tag.putFloat(CUT_TAG, this.cut);
        if (this.owner != null) {
            tag.putUUID(OWNER_TAG, this.owner);
        }
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
        this.age = tag.getInt(AGE_TAG);
        this.cut = tag.getFloat(CUT_TAG);
        this.owner = tag.hasUUID(OWNER_TAG) ? tag.getUUID(OWNER_TAG) : null;
    }
}
