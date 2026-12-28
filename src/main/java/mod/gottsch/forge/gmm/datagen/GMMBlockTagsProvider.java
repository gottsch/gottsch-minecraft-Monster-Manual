package mod.gottsch.forge.gmm.datagen;

import mod.gottsch.forge.gmm.core.tag.GMMTags;
import net.minecraft.world.level.block.Blocks;
import mod.gottsch.forge.gmm.core.GMM;
import net.minecraft.core.HolderLookup.Provider;
import net.minecraft.data.PackOutput;
import net.minecraftforge.common.data.BlockTagsProvider;
import net.minecraftforge.common.data.ExistingFileHelper;

import java.util.concurrent.CompletableFuture;

/**
 * 
 * @author Mark Gottschling on 11/6/2025
 *
 */
public class GMMBlockTagsProvider extends BlockTagsProvider {

    public GMMBlockTagsProvider(PackOutput output, CompletableFuture<Provider> lookupProvider,
                                ExistingFileHelper existingFileHelper) {
    	super(output, lookupProvider, GMM.MOD_ID, existingFileHelper);
	}

	@Override
    protected void addTags(Provider provider) {
        tag(GMMTags.Blocks.BANSHEE_BREAKABLE_LIGHTS)
                .add(Blocks.TORCH, Blocks.WALL_TORCH, Blocks.SOUL_TORCH, Blocks.SOUL_WALL_TORCH);
 	}

}
