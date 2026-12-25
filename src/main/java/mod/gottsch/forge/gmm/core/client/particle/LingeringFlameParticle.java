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
package mod.gottsch.forge.gmm.core.client.particle;

import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleProvider;
import net.minecraft.client.particle.ParticleRenderType;
import net.minecraft.client.particle.SpriteSet;
import net.minecraft.client.particle.TextureSheetParticle;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.util.Mth;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;

/**
 * A small flame that stays where it was left and burns for about three seconds: the Hellhound's
 * footprints. Vanilla's flame drifts and is gone within a second or two, too soon to leave a trail.
 * It flickers while it burns and shrinks away over the last third of its life.
 *
 * @author Mark Gottschling on 12/25/2026
 */
@OnlyIn(Dist.CLIENT)
public class LingeringFlameParticle extends TextureSheetParticle {
	private static final int MIN_LIFETIME = 50;
	private static final int LIFETIME_SPREAD = 21;
	/** Fraction of its life after which it starts to burn down. */
	private static final float BURN_DOWN = 0.67F;

	private final float flickerOffset;

	protected LingeringFlameParticle(ClientLevel level, double x, double y, double z, SpriteSet sprites) {
		super(level, x, y, z);
		this.gravity = 0.0F;
		this.hasPhysics = false;
		this.lifetime = MIN_LIFETIME + this.random.nextInt(LIFETIME_SPREAD);
		this.quadSize = 0.10F + this.random.nextFloat() * 0.04F;
		this.flickerOffset = this.random.nextFloat() * Mth.TWO_PI;
		this.pickSprite(sprites);
	}

	@Override
	public float getQuadSize(float partialTick) {
		float time = this.age + partialTick;
		float life = time / this.lifetime;
		float burn = life < BURN_DOWN ? 1.0F : Mth.clamp((1.0F - life) / (1.0F - BURN_DOWN), 0.0F, 1.0F);
		return this.quadSize * burn * (1.0F + 0.15F * Mth.sin(time * 0.9F + this.flickerOffset));
	}

	/** Full-bright: a flame is its own light source. */
	@Override
	public int getLightColor(float partialTick) {
		return 0xF000F0;
	}

	@Override
	public ParticleRenderType getRenderType() {
		return ParticleRenderType.PARTICLE_SHEET_OPAQUE;
	}

	@OnlyIn(Dist.CLIENT)
	public static class Provider implements ParticleProvider<SimpleParticleType> {
		private final SpriteSet sprites;

		public Provider(SpriteSet sprites) {
			this.sprites = sprites;
		}

		@Override
		public Particle createParticle(SimpleParticleType type, ClientLevel level,
									   double x, double y, double z, double dx, double dy, double dz) {
			return new LingeringFlameParticle(level, x, y, z, this.sprites);
		}
	}
}
