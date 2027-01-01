package dev.projectnull.item;

import dev.projectnull.ProjectNull;
import dev.projectnull.entity.ModEntities;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.SpawnEggItem;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.DeferredItem;

/** Registered items and the mod's small item tab. */
public final class ModItems {
    private static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(ProjectNull.MOD_ID);
    private static final DeferredRegister<CreativeModeTab> TABS =
            DeferredRegister.create(Registries.CREATIVE_MODE_TAB, ProjectNull.MOD_ID);

    public static final DeferredItem<Item> STABILIZER =
            ITEMS.register("stabilizer", key -> new StabilizerItem(
                    new Item.Properties().setId(ResourceKey.create(Registries.ITEM, key)).stacksTo(1)));

    public static final DeferredItem<Item> DISTORTED_SPAWN_EGG =
            ITEMS.register("distorted_spawn_egg", key -> new SpawnEggItem(
                    new Item.Properties().setId(ResourceKey.create(Registries.ITEM, key)).stacksTo(64)
                            .spawnEgg(ModEntities.DISTORTED.get())));

    public static final DeferredItem<Item> OBSERVER_SPAWN_EGG =
            ITEMS.register("observer_spawn_egg", key -> new SpawnEggItem(
                    new Item.Properties().setId(ResourceKey.create(Registries.ITEM, key)).stacksTo(64)
                            .spawnEgg(ModEntities.OBSERVER.get())));

    public static final DeferredHolder<CreativeModeTab, CreativeModeTab> MAIN_TAB = TABS.register(
            "main",
            () -> CreativeModeTab.builder()
                    .title(Component.translatable("itemGroup.project_null"))
                    .icon(() -> new ItemStack(STABILIZER.get()))
                    .displayItems((parameters, output) -> {
                        output.accept(STABILIZER.get());
                        output.accept(DISTORTED_SPAWN_EGG.get());
                        output.accept(OBSERVER_SPAWN_EGG.get());
                    })
                    .build()
    );

    private ModItems() {
    }

    public static void register(IEventBus modEventBus) {
        ITEMS.register(modEventBus);
        TABS.register(modEventBus);
    }
}
