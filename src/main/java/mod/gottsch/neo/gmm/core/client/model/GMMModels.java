package mod.gottsch.neo.gmm.core.client.model;

import net.minecraft.client.model.geom.ModelPart;

import java.util.ArrayList;
import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Set;

/**
 * Helpers for gmm's models on 26.1.
 *
 * @author Mark Gottschling on 12/18/2026
 */
public final class GMMModels {
    private GMMModels() {}

    /**
     * Draws only {@code drawn} (and everything under them) when the model is drawn. 1.21.1 models
     * chose their parts in an override of {@code renderToBuffer}; in 26.1 that is final and the whole
     * root is drawn. Every other part is hidden, and a part that only holds drawn parts keeps its
     * children but skips its own cubes, which is what drawing the chosen parts alone did.
     */
    public static void drawOnly(ModelPart root, ModelPart... drawn) {
        Set<ModelPart> kept = Collections.newSetFromMap(new IdentityHashMap<>());
        for (ModelPart part : drawn) {
            kept.addAll(part.getAllParts());
        }
        List<ModelPart> all = new ArrayList<>(root.getAllParts());
        for (ModelPart part : all) {
            if (kept.contains(part)) {
                continue;
            }
            boolean holdsDrawn = false;
            for (ModelPart d : drawn) {
                if (part.getAllParts().contains(d)) {
                    holdsDrawn = true;
                    break;
                }
            }
            if (holdsDrawn) {
                part.skipDraw = true;
            } else {
                part.visible = false;
            }
        }
    }
}
