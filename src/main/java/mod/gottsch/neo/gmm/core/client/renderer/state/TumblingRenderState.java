package mod.gottsch.neo.gmm.core.client.renderer.state;

import net.minecraft.client.renderer.entity.state.EntityRenderState;

/**
 * The render state of a thrown piece that tumbles along its flight (bone shards, bloater arms).
 *
 * @author Mark Gottschling on 12/18/2026
 */
public class TumblingRenderState extends EntityRenderState {
    /** Heading and pitch, interpolated, in degrees. */
    public float yRot;
    public float xRot;
    /** Tumble about the long axis, in degrees. */
    public float spin;
    /** Size, for pieces thrown bigger than normal. */
    public float scale = 1.0F;
    /** Which shape the piece has. */
    public int variant;
}
