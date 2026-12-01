
package online.remind.remind.ngplus;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonElement;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.SimpleJsonResourceReloadListener;
import net.minecraft.util.profiling.ProfilerFiller;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.AddReloadListenerEvent;
import online.remind.remind.KingdomKeysReMind;

import java.util.Map;

@EventBusSubscriber(modid = KingdomKeysReMind.MODID)
public class NGPlusRewardLoader
        extends SimpleJsonResourceReloadListener {

    private static final Gson GSON = new GsonBuilder()
            .registerTypeAdapter(
                    NGPlusRewardData.class,
                    new NGPlusRewardDataDeserializer()
            )
            .create();

    private static volatile NGPlusRewardData currentData =
            new NGPlusRewardData();

    public NGPlusRewardLoader() {
        super(GSON, "ng_plus");
    }

    @SubscribeEvent
    public static void register(AddReloadListenerEvent event) {
        event.addListener(new NGPlusRewardLoader());
    }

    @Override
    protected void apply(
            Map<ResourceLocation, JsonElement> jsonFiles,
            ResourceManager resourceManager,
            ProfilerFiller profiler
    ) {
        NGPlusRewardData loadedData = new NGPlusRewardData();

        int filesLoaded = 0;

        for (var entry : jsonFiles.entrySet()) {
            try {
                NGPlusRewardData parsed = GSON.fromJson(
                        entry.getValue(),
                        NGPlusRewardData.class
                );

                if (parsed != null) {
                    loadedData.merge(parsed);
                    filesLoaded++;
                }

            } catch (Exception e) {
                System.err.println(
                        "[Re:Mind NG+] Failed to load: "
                                + entry.getKey()
                );
                e.printStackTrace();
            }
        }

        currentData = loadedData;

        System.out.println(
                "[Re:Mind NG+] Loaded "
                        + filesLoaded
                        + " reward files containing "
                        + currentData.countRewards()
                        + " ability entries."
        );
    }

    public static NGPlusRewardData getData() {
        return currentData;
    }
}
