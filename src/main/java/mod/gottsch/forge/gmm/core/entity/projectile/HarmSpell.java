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
import mod.gottsch.forge.gmm.core.damagesource.GMMDamageTypes;
import net.minecraft.Util;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.ItemSupplier;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;

import java.util.function.Supplier;

/**
 * A direct-damage harm spell (uses the {@code gmm:harm_spell} damage type). Damage is read from the
 * {@code gmm:mob_config} codec; the in-flight visual item is supplied by the consumer via
 * {@link #itemSupplier}.
 *
 * <p>A stronger caster can also have it take levels of {@code gmm:withered} off the victim's maximum
 * health: see {@link #empower}. Every other caster's Harm is unchanged.
 *
 * @author Mark Gottschling on 7/2/2026
 */
public class HarmSpell extends GMMHurtingProjectile implements ItemSupplier {
	/** The color a caster's hand glows for this spell: dark red. */
	public static final int COLOR = 0xC01830;

	private static final ParticleOptions TRAIL = new DustParticleOptions(Vec3.fromRGB24(COLOR).toVector3f(), 0.8F);

	private static final EntityDataAccessor<ItemStack> DATA_ITEM_STACK = SynchedEntityData.defineId(HarmSpell.class, EntityDataSerializers.ITEM_STACK);

	/** Consumer-supplied in-flight visual item (GMM registers no items). May be null until wired. */
	public static Supplier<Item> itemSupplier;

	private static final String TAG_DAMAGE = "Damage";
	private static final String TAG_WITHER = "Wither";

	/** The caster's own damage, or below 0 for the usual. */
	private float damage = -1.0F;
	/** Levels of Withered a hit takes, the most it may reach, and for how many ticks. */
	private int[] wither = {0, 0, 0};

	public HarmSpell(EntityType<HarmSpell> entityType, Level level) {
		super(entityType, level);
	}

	private static Item defaultItem() {
		return itemSupplier != null ? itemSupplier.get() : Items.FIRE_CHARGE;
	}

	/**
	 * Give this one its caster's strength. Call before it is launched.
	 *
	 * @param witherLevels levels of {@code gmm:withered} (one heart each) a hit takes, added to any already there
	 * @param maxWither    the most levels it may take them to
	 */
	public HarmSpell empower(float damage, int witherLevels, int maxWither, int witherTicks) {
		this.damage = damage;
		this.wither = new int[] {witherLevels, maxWither, witherTicks};
		return this;
	}

	@Override
	public boolean isOnFire() {
		return false;
	}

	@Override
	protected void onHit(HitResult hitResult) {
		super.onHit(hitResult);
		this.playSound(SoundEvents.PLAYER_SPLASH_HIGH_SPEED, 0.4F, 2.0F + this.random.nextFloat() * 0.4F);
		if (!this.level().isClientSide) {
			this.discard();
		}
	}

	@Override
	protected void onHitEntity(EntityHitResult hitResult) {
		super.onHitEntity(hitResult);
		if (!this.level().isClientSide) {
			Entity target = hitResult.getEntity();
			Entity ownerEntity = this.getOwner();
			float amount = this.damage >= 0.0F ? this.damage : (int) MobConfigHelper.get(this).number("damage", 6.0);
			boolean hurt = target.hurt(GMMDamageTypes.source(level(), GMMDamageTypes.HARM_SPELL, this, ownerEntity), amount);
			if (hurt && target instanceof LivingEntity living) {
				GMMMobEffects.wither(living, this.wither[0], this.wither[1], this.wither[2], ownerEntity);
			}
			if (target instanceof LivingEntity) {
				this.doEnchantDamageEffects((LivingEntity)ownerEntity, target);
			}
		}
	}

	@Override
	protected boolean canHitEntity(Entity entity) {
		return super.canHitEntity(entity) && !spares(entity);
	}

	public void setItem(ItemStack stack) {
		if (!stack.is(defaultItem()) || stack.hasTag()) {
			this.getEntityData().set(DATA_ITEM_STACK, Util.make(stack.copy(), (itemStack) -> {
				itemStack.setCount(1);
			}));
		}
	}

	protected ItemStack getItemRaw() {
		return this.getEntityData().get(DATA_ITEM_STACK);
	}

	@Override
	protected ParticleOptions getTrailParticle() {
		return TRAIL;
	}

	@Override
	public ItemStack getItem() {
		ItemStack stack = this.getItemRaw();
		return stack.isEmpty() ? new ItemStack(defaultItem()) : stack;
	}

	@Override
	protected void defineSynchedData() {
		this.getEntityData().define(DATA_ITEM_STACK, ItemStack.EMPTY);
	}

	@Override
	public void addAdditionalSaveData(CompoundTag tag) {
		super.addAdditionalSaveData(tag);
		ItemStack itemstack = this.getItemRaw();
		if (!itemstack.isEmpty()) {
			tag.put("Item", itemstack.save(new CompoundTag()));
		}
		tag.putFloat(TAG_DAMAGE, this.damage);
		tag.putIntArray(TAG_WITHER, this.wither);

	}

	@Override
	public void readAdditionalSaveData(CompoundTag tag) {
		super.readAdditionalSaveData(tag);
		ItemStack itemStack = ItemStack.of(tag.getCompound("Item"));
		this.setItem(itemStack);
		if (tag.contains(TAG_DAMAGE)) {
			this.damage = tag.getFloat(TAG_DAMAGE);
		}
		int[] saved = tag.getIntArray(TAG_WITHER);
		if (saved.length == 3) {
			this.wither = saved;
		}
	}
}
