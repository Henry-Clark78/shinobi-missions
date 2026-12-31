package dev.shinobi.accessories;

import java.util.function.Supplier;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.flag.FeatureFlags;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.EnchantmentEffectComponents;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.level.GameRules;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.attachment.AttachmentType;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent;
import net.neoforged.neoforge.event.entity.living.LivingDropsEvent;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NeoForgeRegistries;

@Mod(Accessories.ID)
public final class Accessories {
    public static final String ID = "shinobi_accessories";
    public static final TagKey<Item> EYES = TagKey.create(Registries.ITEM, id("eyes"));
    private static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(ID);
    private static final DeferredRegister<MenuType<?>> MENUS = DeferredRegister.create(Registries.MENU, ID);
    private static final DeferredRegister<AttachmentType<?>> DATA =
            DeferredRegister.create(NeoForgeRegistries.ATTACHMENT_TYPES, ID);

    public static final DeferredItem<Item> SHARINGAN = ITEMS.registerSimpleItem("sharingan",
            new Item.Properties().stacksTo(1));
    public static final Supplier<MenuType<AccessoryMenu>> MENU = MENUS.register("accessories",
            () -> new MenuType<>(AccessoryMenu::new, FeatureFlags.VANILLA_SET));
    static final Supplier<AttachmentType<ItemStack>> EYE = DATA.register("eye",
            () -> AttachmentType.builder(() -> ItemStack.EMPTY)
                    .serialize(ItemStack.OPTIONAL_CODEC, stack -> !stack.isEmpty())
                    .copyOnDeath()
                    .sync((holder, recipient) -> holder == recipient, ItemStack.OPTIONAL_STREAM_CODEC)
                    .build());

    public Accessories(IEventBus bus) {
        ITEMS.register(bus);
        MENUS.register(bus);
        DATA.register(bus);
        bus.addListener(this::creativeTab);
        bus.addListener(this::network);
        NeoForge.EVENT_BUS.addListener(EventPriority.HIGHEST, true, LivingDropsEvent.class, this::onDrops);
    }

    static ResourceLocation id(String path) {
        return ResourceLocation.fromNamespaceAndPath(ID, path);
    }

    public static boolean accepts(ItemStack stack) {
        return !stack.isEmpty() && stack.is(EYES);
    }

    static ItemStack stored(Player player) {
        ItemStack eye = player.getExistingDataOrNull(EYE.get());
        return eye == null ? ItemStack.EMPTY : eye;
    }

    /** Read-only snapshot for other mods. The server owns equipment changes. */
    public static ItemStack equipped(Player player) {
        return stored(player).copy();
    }

    private void creativeTab(BuildCreativeModeTabContentsEvent event) {
        if (event.getTabKey() == CreativeModeTabs.COMBAT) event.accept(SHARINGAN.get());
    }

    private void network(RegisterPayloadHandlersEvent event) {
        event.registrar("1").playToServer(OpenAccessories.TYPE, OpenAccessories.CODEC, OpenAccessories::handle);
    }

    private void onDrops(LivingDropsEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || player.isSpectator()
                || player.level().getGameRules().getBoolean(GameRules.RULE_KEEPINVENTORY)) return;
        // Remove before NeoForge copies attachments to the respawned player.
        // Adding to the normal drop list also respects mods that capture drops.
        ItemStack stack = player.removeData(EYE.get());
        if (stack == null || stack.isEmpty()
                || EnchantmentHelper.has(stack, EnchantmentEffectComponents.PREVENT_EQUIPMENT_DROP)) return;
        var drop = new ItemEntity(player.level(), player.getX(), player.getEyeY() - .3, player.getZ(), stack);
        drop.setPickUpDelay(40);
        event.getDrops().add(drop);
    }
}
