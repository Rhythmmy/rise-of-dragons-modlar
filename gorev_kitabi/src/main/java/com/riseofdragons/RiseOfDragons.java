package com.riseofdragons;

import com.riseofdragons.client.ClientInit;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.loading.FMLEnvironment;
import net.neoforged.neoforge.attachment.AttachmentType;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NeoForgeRegistries;

import java.util.function.Supplier;

@Mod(RiseOfDragons.ID)
public class RiseOfDragons {
    public static final String ID = "riseofdragons";

    private static final DeferredRegister<AttachmentType<?>> ATTACHMENTS =
            DeferredRegister.create(NeoForgeRegistries.ATTACHMENT_TYPES, ID);
    private static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(ID);

    /** Oyuncunun gorev ilerlemesi. Dunyaya kaydedilir, olunce kaybolmaz. */
    public static final Supplier<AttachmentType<CompoundTag>> PROGRESS = ATTACHMENTS.register("progress",
            () -> AttachmentType.builder(() -> new CompoundTag()).serialize(CompoundTag.CODEC).copyOnDeath().build());

    public static final DeferredItem<QuestBookItem> QUEST_BOOK = ITEMS.register("quest_book",
            () -> new QuestBookItem(new Item.Properties().stacksTo(1)));

    /** Istemci tarafinda kitabi acar; sunucuda bos kalir. */
    public static Runnable openBook = () -> { };

    public RiseOfDragons(IEventBus modBus) {
        QuestBook.load();
        ATTACHMENTS.register(modBus);
        ITEMS.register(modBus);
        modBus.addListener(Net::register);
        modBus.addListener((BuildCreativeModeTabContentsEvent event) -> {
            if (event.getTabKey() == CreativeModeTabs.TOOLS_AND_UTILITIES) {
                event.accept(QUEST_BOOK.get());
            }
        });

        NeoForge.EVENT_BUS.addListener(Tracker::onTick);
        NeoForge.EVENT_BUS.addListener(Tracker::onLogin);
        NeoForge.EVENT_BUS.addListener(Tracker::onLogout);
        NeoForge.EVENT_BUS.addListener(Tracker::onRespawn);
        NeoForge.EVENT_BUS.addListener(Tracker::onDimension);
        NeoForge.EVENT_BUS.addListener(Tracker::onEntityInteract);
        NeoForge.EVENT_BUS.addListener(Tracker::onUseItem);
        NeoForge.EVENT_BUS.addListener(Tracker::onUseOnBlock);
        NeoForge.EVENT_BUS.addListener(Tracker::onPlace);
        NeoForge.EVENT_BUS.addListener(Tracker::onDeath);
        NeoForge.EVENT_BUS.addListener(Tracker::onCommand);
        NeoForge.EVENT_BUS.addListener(Tracker::onTame);
        NeoForge.EVENT_BUS.addListener(Tracker::onServerStarted);

        if (FMLEnvironment.dist.isClient()) {
            ClientInit.init(modBus);
        }
    }
}
