package me.gv0id.arbalests.loader;

//? if neoforge {
/*import me.gv0id.arbalests.Arbalests;
import me.gv0id.arbalests.item.ModItems;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent;
import net.neoforged.neoforge.event.brewing.RegisterBrewingRecipesEvent;
import net.neoforged.neoforge.registries.RegisterEvent;

@Mod(Arbalests.MOD_ID)
public class ArbalestsNeoForge {
    public ArbalestsNeoForge(IEventBus modBus, ModContainer container) {
        // Vanilla registries are only writable while RegisterEvent fires; the mod registers its
        // entries with plain Registry.register calls, so run the common init during the first one.
        modBus.addListener(RegisterEvent.class, event -> Arbalests.init());

        modBus.addListener(BuildCreativeModeTabContentsEvent.class, event ->
                ModItems.fillCreativeTab(event.getTabKey(), new ModItems.CreativeTabOutput() {
                    @Override
                    public void addAfter(ItemStack anchor, ItemStack stack) {
                        event.insertAfter(anchor, stack, CreativeModeTab.TabVisibility.PARENT_AND_SEARCH_TABS);
                    }

                    @Override
                    public void add(ItemStack stack) {
                        event.accept(stack);
                    }
                }));

        NeoForge.EVENT_BUS.addListener(RegisterBrewingRecipesEvent.class, event -> ModItems.registerBrewing(event.getBuilder()));
    }
}
*///?}
