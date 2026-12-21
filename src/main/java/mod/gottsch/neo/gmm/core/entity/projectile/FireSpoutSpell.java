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
package mod.gottsch.neo.gmm.core.entity.projectile;




import java.util.List;
import com.mojang.serialization.Codec;
import mod.gottsch.neo.gmm.core.util.SaveData;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.damagesource.DamageSource;
import mod.gottsch.neo.gmm.core.config.MobConfigHelper;
import mod.gottsch.neo.gmm.core.damagesource.GMMDamageTypes;
import mod.gottsch.neo.gottschcore.world.WorldInfo;
import net.minecraft.util.Util;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.ItemSupplier;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/**
 * A fire-spout spell: instead of travelling toward the target it rises vertically, then explodes
 * (uses the {@code gmm:firespout_spell} damage type). Explosion radius, damage, and max height are
 * read from the {@code gmm:mob_config} codec. The in-flight visual is the vanilla fire charge.
 *
 * @author Mark Gottschling on 7/2/2026
 */
public class FireSpoutSpell extends GMMHurtingProjectile implements ItemSupplier {
	private static final String ORIGINAL_POSITION_TAG = "originalPosition";

	private static final EntityDataAccessor<ItemStack> DATA_ITEM_STACK = SynchedEntityData.defineId(FireSpoutSpell.class, EntityDataSerializers.ITEM_STACK);
	private static final EntityDataAccessor<Integer> ORIGINAL_Y = SynchedEntityData.defineId(FireSpoutSpell.class, EntityDataSerializers.INT);

	/** explosion radius; -1 = not yet resolved from the codec (see {@link #getExplosionPower()}). */
	private int explosionPower = -1;

	/*
	 * the original position of the projectile entity.
	 */
	private Vec3 originalPosition;

	public FireSpoutSpell(EntityType<FireSpoutSpell> entityType, Level level) {
		super(entityType, level);
	}

	@Override
	public void init(LivingEntity owner, double x, double y, double z, double x2, double y2, double z2) {
		super.init(owner, x, y, z, x2, y2, z2);
		setOriginalPosition(new Vec3(x, y, z));
	}

	@Override
	public void init(LivingEntity owner, double x, double y, double z) {
		super.init(owner, x, y, z);
		setOriginalPosition(new Vec3(x, y, z));
	}

	/**
	 *
	 * @param origin
	 */
	public void setOrigin(double x, double y, double z) {
		setOriginalPosition(new Vec3(x, y, z));
		setPos(x, y, z);
	}

	public void setOrigin(Vec3 origin) {
		setOriginalPosition(origin);
		setPos(origin);
	}

	@Override
	public boolean isOnFire() {
		return true;
	}

	/**
	 * Instead of travelling towards the target, FireJet travels upwards for a number of blocks.
	 */
	@Override
	public void clientSideTick() {

		if (this.shouldBurn()) {
			this.igniteForSeconds(1);
		}

		HitResult hitresult = ProjectileUtil.getHitResultOnMoveVector(this, this::canHitEntity);
		if (hitresult.getType() != HitResult.Type.MISS && !net.neoforged.neoforge.event.EventHooks.onProjectileImpact(this, hitresult)) {
			this.onHit(hitresult);
		}

		this.applyEffectsFromBlocks();
		Vec3 vec3 = this.getDeltaMovement();
		double d0 = this.getX();
		double d1 = this.getY() + vec3.y;
		double d2 = this.getZ();

		ProjectileUtil.rotateTowardsMovement(this, 0.2F);
		float f = this.getInertia();
		this.setDeltaMovement(vec3.add(this.xPower, this.yPower, this.zPower).scale((double)f));
		this.level().addParticle(this.getTrailParticle(), d0, d1 + 0.5D, d2, 0.0D, 0.0D, 0.0D);
		for (int i = 0; i < 2; i++) {
			this.level().addParticle(ParticleTypes.LARGE_SMOKE, d0, d1, d2, 0.0D, 0.0D, 0.0D);
		}
		this.setPos(d0, d1, d2);

		if (d1 > getOriginalY() + (int) MobConfigHelper.get(this).number("maxHeight", 5.0)) {
			this.discard();
		}
	}

	@Override
	protected void onHit(HitResult hitResult) {
		super.onHit(hitResult);
		if (!WorldInfo.isClientSide(level())) {
			boolean flag = net.neoforged.neoforge.event.EventHooks.canEntityGrief((ServerLevel) this.level(), this.getOwner());
			this.level().explode((Entity)null, this.getX(), this.getY(), this.getZ(), (float)getExplosionPower(), flag, flag ? Level.ExplosionInteraction.BLOCK : Level.ExplosionInteraction.NONE);
			this.discard();
		}
	}

	@Override
	protected void onHitEntity(EntityHitResult hitResult) {
		super.onHitEntity(hitResult);
		if (!WorldInfo.isClientSide(level())) {
			Entity target = hitResult.getEntity();
			Entity ownerEntity = this.getOwner();

			DamageSource damageSource = GMMDamageTypes.source(level(), GMMDamageTypes.FIRESPOUT_SPELL, this, ownerEntity);
			target.hurtOrSimulate(damageSource, (int) MobConfigHelper.get(this).number("damage", 6.0));
			if (target instanceof LivingEntity) {
				EnchantmentHelper.doPostAttackEffects((ServerLevel) this.level(), target, damageSource);
			}
		}
	}

	public void setItem(ItemStack stack) {
		if (!stack.is(Items.FIRE_CHARGE) || !stack.isComponentsPatchEmpty()) {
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
		return ParticleTypes.FLAME;
	}

	@Override
	public ItemStack getItem() {
		ItemStack stack = this.getItemRaw();
		return stack.isEmpty() ? new ItemStack(Items.FIRE_CHARGE) : stack;
	}

	@Override
	protected void defineSynchedData(SynchedEntityData.Builder builder) {
		builder.define(DATA_ITEM_STACK, ItemStack.EMPTY);
		builder.define(ORIGINAL_Y, -1000);
	}

	@Override
	public void addAdditionalSaveData(ValueOutput tag) {
		super.addAdditionalSaveData(tag);
		ItemStack itemStack = this.getItemRaw();
		if (!itemStack.isEmpty()) {
			tag.store("Item", ItemStack.CODEC, itemStack);
		}
		tag.putByte("ExplosionPower", (byte)getExplosionPower());

		if (getOriginalPosition()  != null) {
			tag.store(ORIGINAL_POSITION_TAG, Codec.DOUBLE.listOf(), List.of(getOriginalPosition().x, getOriginalPosition().y, getOriginalPosition().z));
		}
	}

	@Override
	public void readAdditionalSaveData(ValueInput tag) {
		super.readAdditionalSaveData(tag);
		ItemStack itemStack = tag.read("Item", ItemStack.CODEC).orElse(ItemStack.EMPTY);
		this.setItem(itemStack);
		if (SaveData.has(tag, "ExplosionPower")) {
			this.explosionPower = tag.getByteOr("ExplosionPower", (byte) 0);
		}
		tag.read(ORIGINAL_POSITION_TAG, Codec.DOUBLE.listOf()).filter(list -> list.size() == 3)
				.ifPresent(list -> setOriginalPosition(new Vec3(list.get(0), list.get(1), list.get(2))));
	}

	public int getExplosionPower() {
		if (explosionPower < 0) {
			explosionPower = (int) MobConfigHelper.get(this).number("explosionRadius", 1.0);
		}
		return explosionPower;
	}

	public void setExplosionPower(int explosionPower) {
		this.explosionPower = explosionPower;
	}

	/**
	 * Convenience method
	 * @return
	 */
	public int getOriginalY() {
		return this.entityData.get(ORIGINAL_Y);
	}

	public Vec3 getOriginalPosition() {
		return originalPosition;
	}

	public void setOriginalPosition(Vec3 originalPosition) {
		this.originalPosition = originalPosition;
		this.entityData.set(ORIGINAL_Y, (int)Math.floor(originalPosition.y()));
	}
}
