package mod.gottsch.neo.gmm.core.client.renderer.entity;

import java.util.List;
import java.util.ArrayList;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.block.BlockModelResolver;
import net.minecraft.client.renderer.block.model.BlockDisplayContext;
import net.minecraft.client.renderer.block.BlockModelRenderState;
import net.minecraft.client.renderer.SubmitNodeCollector;
import com.mojang.blaze3d.vertex.PoseStack;
import mod.gottsch.neo.gmm.core.config.MobConfig;
import mod.gottsch.neo.gmm.core.config.MobConfigHelper;
import mod.gottsch.neo.gmm.core.entity.projectile.SpikeGrowthSpell;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.PointedDripstoneBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.DripstoneThickness;

/**
 * Renders a {@link SpikeGrowthSpell} as a tapered stalagmite — a {@code BASE} block at the ground, an
 * optional stretch of {@code MIDDLE} blocks, a {@code FRUSTUM} taper, and a {@code TIP} at the top —
 * using vanilla's own {@code pointed_dripstone} block states (block-entity rendering, no new texture,
 * see the spell dev guide §2) rather than stacking identical copies of one shape, which reads as
 * repeated cones instead of a single natural spike.
 *
 * @author Mark Gottschling on 7/9/2026
 */
public class SpikeGrowthSpellRenderer extends EntityRenderer<SpikeGrowthSpell, SpikeGrowthSpellRenderer.State> {
	private static final BlockDisplayContext DISPLAY = BlockDisplayContext.create();
	private final BlockModelResolver blockModelResolver;

	public SpikeGrowthSpellRenderer(EntityRendererProvider.Context context) {
		super(context);
		this.blockModelResolver = context.getBlockModelResolver();
	}

	/** The spike column: how far it has risen, and the model of each block in it. */
	public static class State extends EntityRenderState {
		float riseProgress;
		final List<BlockModelRenderState> blocks = new ArrayList<>();
		int height;
	}

	@Override
	public State createRenderState() {
		return new State();
	}

	@Override
	public void extractRenderState(SpikeGrowthSpell entity, State state, float partialTick) {
		super.extractRenderState(entity, state, partialTick);
		MobConfig config = MobConfigHelper.get(entity);
		int telegraphTicks = (int) config.number("telegraphTicks", 40.0);
		int riseTicks = (int) config.number("riseTicks", 6.0);
		int columnHeight = Math.max(1, (int) config.number("columnHeight", 2.0));

		// nothing has erupted yet during the telegraph -- don't draw a spike that "already happened"
		float ticksSinceErupt = (entity.tickCount - telegraphTicks) + partialTick;
		if (ticksSinceErupt < 0.0F) {
			state.height = 0;
			return;
		}
		state.riseProgress = Mth.clamp(ticksSinceErupt / riseTicks, 0.0F, 1.0F);
		state.height = columnHeight;
		while (state.blocks.size() < columnHeight) {
			state.blocks.add(new BlockModelRenderState());
		}
		for (int i = 0; i < columnHeight; i++) {
			this.blockModelResolver.update(state.blocks.get(i), thicknessAt(i, columnHeight), DISPLAY);
		}
	}

	@Override
	public void submit(State state, PoseStack poseStack, SubmitNodeCollector collector, CameraRenderState camera) {
		if (state.height > 0) {
			poseStack.pushPose();
			// BlockState models are drawn from a corner, not centered; the buried offset shrinks to 0 as
			// riseProgress goes 0 -> 1, so the stack visually pushes up out of the ground rather than
			// popping in at full height.
			poseStack.translate(-0.5D, -state.height * (1.0D - state.riseProgress), -0.5D);
			for (int i = 0; i < state.height; i++) {
				state.blocks.get(i).submit(poseStack, collector, state.lightCoords, OverlayTexture.NO_OVERLAY, state.outlineColor);
				poseStack.translate(0.0D, 1.0D, 0.0D);
			}
			poseStack.popPose();
		}
		super.submit(state, poseStack, collector, camera);
	}

	/** Bottom layer = BASE, top layer = TIP, one FRUSTUM taper just under the tip, MIDDLE for any rest. */
	private static BlockState thicknessAt(int index, int total) {
		DripstoneThickness thickness;
		if (total == 1) {
			thickness = DripstoneThickness.TIP;
		} else if (index == 0) {
			thickness = DripstoneThickness.BASE;
		} else if (index == total - 1) {
			thickness = DripstoneThickness.TIP;
		} else if (index == total - 2) {
			thickness = DripstoneThickness.FRUSTUM;
		} else {
			thickness = DripstoneThickness.MIDDLE;
		}
		return Blocks.POINTED_DRIPSTONE.defaultBlockState()
				.setValue(PointedDripstoneBlock.TIP_DIRECTION, Direction.UP)
				.setValue(PointedDripstoneBlock.THICKNESS, thickness);
	}
}
