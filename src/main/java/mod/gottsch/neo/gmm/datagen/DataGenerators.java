
package mod.gottsch.neo.gmm.datagen;

import mod.gottsch.neo.gmm.core.GMM;
import net.neoforged.neoforge.data.event.GatherDataEvent;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;


/**
 * 
 * @author Mark Gottschling on 11/6/2025
 *
 */
@EventBusSubscriber(modid = GMM.MOD_ID)
public class DataGenerators {

    @SubscribeEvent
    public static void gatherData(GatherDataEvent.Client event) {
        // server data only: the tags (the client stage adds the assets)
        event.createProvider(GMMBlockTagsProvider::new);
        event.createProvider(GMMItemTagsProvider::new);
        event.createProvider(GMMEntityTypeTagsProvider::new);
    }
}
