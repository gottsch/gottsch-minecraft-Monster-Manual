package mod.gottsch.neo.gmm.core.client.particle;

import com.mojang.blaze3d.pipeline.BlendFunction;
import com.mojang.blaze3d.pipeline.ColorTargetState;
import com.mojang.blaze3d.pipeline.DepthStencilState;
import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.platform.CompareOp;
import mod.gottsch.neo.gmm.core.GMM;
import net.minecraft.client.particle.SingleQuadParticle;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.resources.Identifier;
import net.neoforged.neoforge.client.event.RegisterRenderPipelinesEvent;

/**
 * gmm's particle layers. 1.21.1 set the GL state for a glowing particle by hand in a
 * {@code ParticleRenderType}; 26.1 draws a particle layer with a render pipeline.
 *
 * @author Mark Gottschling on 12/18/2026
 */
public final class GMMParticleLayers {
    private GMMParticleLayers() {}

    /** Additive (glow-blended), and writes no depth, so overlapping glows add up instead of hiding each other. */
    private static final RenderPipeline GLOW_PIPELINE = RenderPipeline.builder(RenderPipelines.PARTICLE_SNIPPET)
            .withLocation(Identifier.fromNamespaceAndPath(GMM.MOD_ID, "pipeline/particle_glow"))
            .withColorTargetState(new ColorTargetState(BlendFunction.LIGHTNING))
            .withDepthStencilState(new DepthStencilState(CompareOp.LESS_THAN_OR_EQUAL, false))
            .build();

    /** Flames, sparks and orbs: additive and full-bright. */
    public static final SingleQuadParticle.Layer ADDITIVE_GLOW =
            new SingleQuadParticle.Layer(true, TextureAtlas.LOCATION_PARTICLES, GLOW_PIPELINE);

    /** Called from the client setup on the mod bus. */
    public static void registerPipelines(RegisterRenderPipelinesEvent event) {
        event.registerPipeline(GLOW_PIPELINE);
    }
}
