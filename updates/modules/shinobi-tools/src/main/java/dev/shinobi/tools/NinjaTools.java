package dev.shinobi.tools;

import java.util.function.Supplier;
import net.minecraft.core.registries.Registries;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

@Mod(NinjaTools.ID)
public final class NinjaTools {
    public static final String ID = "shinobi_tools";
    private static final DeferredRegister<SoundEvent> SOUNDS = DeferredRegister.create(Registries.SOUND_EVENT, ID);
    static final Supplier<SoundEvent> FLYING_RAIJIN_SOUND = SOUNDS.register(
            "flying_raijin", SoundEvent::createVariableRangeEvent);
    private static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(ID);
    private static final DeferredRegister<EntityType<?>> ENTITIES =
            DeferredRegister.create(Registries.ENTITY_TYPE, ID);

    public static final DeferredItem<ThrowingItem> SHURIKEN = item("shuriken", ToolKind.SHURIKEN);
    public static final DeferredItem<ThrowingItem> KUNAI = item("kunai", ToolKind.KUNAI);
    public static final Supplier<EntityType<ThrownTool>> THROWN_SHURIKEN = projectile("thrown_shuriken", 6);
    public static final Supplier<EntityType<ThrownTool>> THROWN_KUNAI = projectile("thrown_kunai", 12);

    public NinjaTools(IEventBus bus) {
        SOUNDS.register(bus);
        ITEMS.register(bus);
        ENTITIES.register(bus);
        KunaiMarks.register(bus);
        bus.addListener(this::combatTab);
        bus.addListener(this::network);
    }

    private void network(RegisterPayloadHandlersEvent event) {
        var packets = event.registrar("2");
        packets.playToServer(RaijinRequest.ID, RaijinRequest.CODEC, RaijinRequest::handle);
        packets.playToClient(MarkUpdate.ID, MarkUpdate.CODEC,
                (mark, context) -> dev.shinobi.tools.client.RaijinClient.updateMark(mark));
    }

    private static DeferredItem<ThrowingItem> item(String path, ToolKind kind) {
        return ITEMS.registerItem(path, props -> new ThrowingItem(props, kind),
                new Item.Properties().stacksTo(16));
    }

    private static Supplier<EntityType<ThrownTool>> projectile(String path, int range) {
        return ENTITIES.register(path, () -> EntityType.Builder.<ThrownTool>of(ThrownTool::new, MobCategory.MISC)
                .sized(.32f, .32f).eyeHeight(.08f).clientTrackingRange(range)
                .updateInterval(4).build(ID + ":" + path));
    }

    private void combatTab(BuildCreativeModeTabContentsEvent event) {
        if (CreativeModeTabs.COMBAT.equals(event.getTabKey())) {
            event.accept(SHURIKEN.get());
            event.accept(KUNAI.get());
        }
    }
}
