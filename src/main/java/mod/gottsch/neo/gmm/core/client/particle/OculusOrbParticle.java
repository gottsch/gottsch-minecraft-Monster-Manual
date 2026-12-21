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
package mod.gottsch.neo.gmm.core.client.particle;

import net.minecraft.util.RandomSource;
import net.minecraft.client.particle.SingleQuadParticle;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleProvider;
import net.minecraft.client.particle.SpriteSet;
import net.minecraft.core.particles.SimpleParticleType;

/**
 * A small glowing eye-orb mote used for the Beholder's Enthrall charm ability (see
 * {@code EnthrallGoal}): drifts gently rather than falling or launching, and fades in then out over
 * its life so a cluster of them reads as a hypnotic shimmer around the caster/target rather than a
 * spark or splash. Additively lit like {@link ElectricSparkParticle} — an eye-charm is its own light.
 *
 * @author Mark Gottschling on 7/9/2026
 */
public class OculusOrbParticle extends SingleQuadParticle {

	protected OculusOrbParticle(ClientLevel level, double x, double y, double z,
								 double dx, double dy, double dz, SpriteSet sprites) {
		super(level, x, y, z, 0.0D, 0.0D, 0.0D, sprites.first());
		this.gravity = 0.0F;
		this.friction = 0.98F;
		this.hasPhysics = false;
		this.lifetime = 20 + this.random.nextInt(12);
		this.quadSize = 0.15F + this.random.nextFloat() * 0.1F;
		// a slow, lazy drift rather than a launch — plus whatever seed velocity was passed
		this.xd = dx + (this.random.nextDouble() - 0.5D) * 0.01D;
		this.yd = dy + 0.01D + (this.random.nextDouble() - 0.5D) * 0.01D;
		this.zd = dz + (this.random.nextDouble() - 0.5D) * 0.01D;
		this.setSprite(sprites.get(this.random));
	}

	@Override
	public void tick() {
		super.tick();
		if (!this.removed) {
			// fade in quickly, then fade out over the back half of its life
			float lifeFraction = (float) this.age / this.lifetime;
			this.alpha = lifeFraction < 0.15F ? lifeFraction / 0.15F
					: (lifeFraction < 0.5F ? 1.0F : 1.0F - (lifeFraction - 0.5F) / 0.5F);
		}
	}

	/** Full-bright: a charm-eye mote is its own light source. */
	@Override
	protected int getLightCoords(float partialTick) {
		return 0xF000F0;
	}

	@Override
	public SingleQuadParticle.Layer getLayer() {
		return GMMParticleLayers.ADDITIVE_GLOW;
	}


	public static class Provider implements ParticleProvider<SimpleParticleType> {
		private final SpriteSet sprites;

		public Provider(SpriteSet sprites) {
			this.sprites = sprites;
		}

		@Override
		public Particle createParticle(SimpleParticleType type, ClientLevel level,
									   double x, double y, double z, double dx, double dy, double dz, RandomSource random) {
			return new OculusOrbParticle(level, x, y, z, dx, dy, dz, this.sprites);
		}
	}
}
