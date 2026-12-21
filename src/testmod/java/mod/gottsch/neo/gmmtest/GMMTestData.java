package mod.gottsch.neo.gmmtest;

import java.util.Map;
import java.util.List;
import java.util.LinkedHashMap;
import java.util.ArrayList;
import java.nio.file.Path;
import net.minecraft.data.DataProvider;
import net.minecraft.data.CachedOutput;
import com.google.gson.JsonObject;
import com.google.gson.JsonArray;
import mod.gottsch.neo.gmm.core.GMM;
import mod.gottsch.neo.gmm.core.tag.GMMVanillaTags;
import net.minecraft.core.HolderLookup;
import net.minecraft.data.PackOutput;
import net.minecraft.data.tags.EntityTypeTagsProvider;
import net.minecraft.resources.Identifier;
import net.neoforged.neoforge.common.data.LanguageProvider;
import net.neoforged.neoforge.data.event.GatherDataEvent;

import java.util.concurrent.CompletableFuture;

/**
 * gmmtest's datagen ({@code runTestmodData}): the vanilla category tags, through
 * {@link GMMVanillaTags} exactly as a consumer would use it, plus egg/item models and names.
 */
public final class GMMTestData {

    private GMMTestData() { }

    public static void gatherData(GatherDataEvent.Client event) {
        if (!event.getModContainer().getModId().equals(GMMTest.MOD_ID)) {
            return;
        }
        // the item models come back in the client stage, with 26.1's model generators
        event.createProvider(Tags::new);
        event.createProvider(Lang::new);
        event.createProvider(ItemFiles::new);
    }

    private static final class Tags extends EntityTypeTagsProvider {
        Tags(PackOutput output, CompletableFuture<HolderLookup.Provider> lookup) {
            super(output, lookup, GMMTest.MOD_ID);
        }

        @Override
        protected void addTags(HolderLookup.Provider provider) {
            for (GMMTestEntities.MobEntry<?> mob : GMMTestEntities.MOBS) {
                GMMVanillaTags.addTo(this::tag, mob.type().get(), mob.entityClass());
            }
        }
    }

    /**
     * The test items' models and {@code items/<id>.json} files. 26.1 has no item model provider for a
     * mod, and no spawn egg template: an egg is a shared egg-and-spots model coloured by two constant
     * tints, the mob's 1.21.1 egg colours.
     */
    private static final class ItemFiles implements DataProvider {
        private static final String[] SPELLS = {"paralysis_spell", "harm_spell", "disintegrate_spell", "disarm_spell", "withering_gaze_spell", "rock"};
        private final Path assets;

        ItemFiles(PackOutput output) {
            this.assets = output.getOutputFolder(PackOutput.Target.RESOURCE_PACK).resolve(GMMTest.MOD_ID);
        }

        @Override
        public CompletableFuture<?> run(CachedOutput cache) {
            Map<String, JsonObject> files = new LinkedHashMap<>();
            files.put("models/item/spawn_egg", generated(GMMTest.MOD_ID + ":item/spawn_egg", GMMTest.MOD_ID + ":item/spawn_egg_overlay"));
            for (GMMTestEntities.MobEntry<?> mob : GMMTestEntities.MOBS) {
                files.put("items/" + mob.name() + "_egg", item(GMMTest.MOD_ID + ":item/spawn_egg", mob.eggBase(), mob.eggSpots()));
            }
            for (String spell : SPELLS) {
                files.put("models/item/" + spell, generated(GMM.MOD_ID + ":item/" + spell));
                files.put("items/" + spell, item(GMMTest.MOD_ID + ":item/" + spell));
            }
            files.put("items/shadow_blade", item("minecraft:item/iron_sword"));
            List<CompletableFuture<?>> writes = new ArrayList<>();
            files.forEach((path, json) -> writes.add(DataProvider.saveStable(cache, json, this.assets.resolve(path + ".json"))));
            return CompletableFuture.allOf(writes.toArray(CompletableFuture[]::new));
        }

        private static JsonObject generated(String... layers) {
            JsonObject model = new JsonObject();
            model.addProperty("parent", "minecraft:item/generated");
            JsonObject textures = new JsonObject();
            for (int i = 0; i < layers.length; i++) {
                textures.addProperty("layer" + i, layers[i]);
            }
            model.add("textures", textures);
            return model;
        }

        private static JsonObject item(String modelId, int... tints) {
            JsonObject model = new JsonObject();
            model.addProperty("type", "minecraft:model");
            model.addProperty("model", modelId);
            if (tints.length > 0) {
                JsonArray array = new JsonArray();
                for (int color : tints) {
                    JsonObject tint = new JsonObject();
                    tint.addProperty("type", "minecraft:constant");
                    tint.addProperty("value", color);
                    array.add(tint);
                }
                model.add("tints", array);
            }
            JsonObject item = new JsonObject();
            item.add("model", model);
            return item;
        }

        @Override
        public String getName() {
            return "gmmtest item models";
        }
    }

    private static final class Lang extends LanguageProvider {
        Lang(PackOutput output) {
            super(output, GMMTest.MOD_ID, "en_us");
        }

        @Override
        protected void addTranslations() {
            for (GMMTestEntities.MobEntry<?> mob : GMMTestEntities.MOBS) {
                String title = title(mob.name());
                add(mob.type().get(), title);
                add(GMMTest.EGGS.get(mob.name()).get(), title + " Spawn Egg");
            }
            GMMTestEntities.PROJECTILES.forEach(p -> add(p.get(), title(p.getId().getPath())));
            add(GMMTest.SHADOW_BLADE.get(), "Shadow Blade");
            add(GMMTest.PARALYSIS_SPELL_ITEM.get(), "Paralysis Spell");
            add(GMMTest.HARM_SPELL_ITEM.get(), "Harm Spell");
            add(GMMTest.DISINTEGRATE_SPELL_ITEM.get(), "Disintegrate Spell");
            add(GMMTest.DISARM_SPELL_ITEM.get(), "Disarm Spell");
            add(GMMTest.WITHERING_GAZE_SPELL_ITEM.get(), "Withering Gaze Spell");
            add(GMMTest.ROCK_ITEM.get(), "Rock");
        }

        private static String title(String id) {
            StringBuilder b = new StringBuilder();
            for (String word : id.split("_")) {
                b.append(b.isEmpty() ? "" : " ").append(Character.toUpperCase(word.charAt(0))).append(word.substring(1));
            }
            return b.toString();
        }
    }
}
