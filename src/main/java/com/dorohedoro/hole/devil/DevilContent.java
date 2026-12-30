package com.dorohedoro.hole.devil;

import com.dorohedoro.hole.Dorohedoro;
import com.dorohedoro.hole.registry.ModBlocks;
import com.dorohedoro.hole.registry.ModEntities;
import com.dorohedoro.hole.registry.ModItems;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ArmorMaterial;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.attachment.AttachmentType;
import net.neoforged.neoforge.common.DeferredSpawnEggItem;
import net.neoforged.neoforge.event.entity.EntityAttributeCreationEvent;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NeoForgeRegistries;

/**
 * What the Devil Exam adds to the game: the heavy training suit, the fruit of the church trees, the giant bat, Devil
 * meat and the certificate. The suit, the foods and the certificate wear vanilla textures until the owner has approved
 * drawings of their own ({@code docs/DEVIL_EXAM.md}).
 */
public final class DevilContent {
    private DevilContent() {}

    private static final DeferredRegister<ArmorMaterial> MATERIALS = DeferredRegister.create(Registries.ARMOR_MATERIAL, Dorohedoro.MOD_ID);
    private static final DeferredRegister<AttachmentType<?>> ATTACHMENTS = DeferredRegister.create(NeoForgeRegistries.ATTACHMENT_TYPES, Dorohedoro.MOD_ID);

    static final DeferredHolder<AttachmentType<?>, AttachmentType<DevilRecord>> RECORD = ATTACHMENTS.register("devil_record",
            () -> AttachmentType.builder(() -> DevilRecord.NONE).serialize(DevilRecord.CODEC).copyOnDeath().build());

    /** Iron's protection and enchanting, netherite's toughness against wear, and a weight nothing else has. */
    private static final DeferredHolder<ArmorMaterial, ArmorMaterial> SUIT_MATERIAL = MATERIALS.register("devil_training_armor", () -> {
        Map<ArmorItem.Type, Integer> defense = new EnumMap<>(ArmorItem.Type.class);
        defense.put(ArmorItem.Type.HELMET, 2);
        defense.put(ArmorItem.Type.CHESTPLATE, 6);
        defense.put(ArmorItem.Type.LEGGINGS, 5);
        defense.put(ArmorItem.Type.BOOTS, 2);
        defense.put(ArmorItem.Type.BODY, 5);
        return new ArmorMaterial(defense, 9, SoundEvents.ARMOR_EQUIP_NETHERITE, () -> Ingredient.of(Items.IRON_INGOT),
                List.of(new ArmorMaterial.Layer(ResourceLocation.withDefaultNamespace("netherite"))), 1.0F, 0.1F);
    });

    public static final DeferredItem<TrainingArmorItem> HELMET = piece("devil_training_helmet", ArmorItem.Type.HELMET);
    public static final DeferredItem<TrainingArmorItem> CHESTPLATE = piece("devil_training_chestplate", ArmorItem.Type.CHESTPLATE);
    public static final DeferredItem<TrainingArmorItem> LEGGINGS = piece("devil_training_leggings", ArmorItem.Type.LEGGINGS);
    public static final DeferredItem<TrainingArmorItem> BOOTS = piece("devil_training_boots", ArmorItem.Type.BOOTS);
    public static final List<DeferredItem<TrainingArmorItem>> SUIT = List.of(HELMET, CHESTPLATE, LEGGINGS, BOOTS);

    /** The fruit on its stalk under the leaves; it has no item of its own, so it grows only where the churches keep it. */
    public static final DeferredBlock<ChurchFruitBlock> CHURCH_FRUIT_BLOCK = ModBlocks.BLOCKS.register("church_fruit",
            () -> new ChurchFruitBlock(BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_RED).strength(0.2F).sound(SoundType.WOOD)
                    .randomTicks().noCollission().noOcclusion().pushReaction(PushReaction.DESTROY)));
    public static final DeferredItem<ChurchFruitItem> CHURCH_FRUIT = ModItems.ITEMS.register("church_fruit",
            () -> new ChurchFruitItem(new Item.Properties().food(new FoodProperties.Builder().nutrition(3).saturationModifier(0.3F).build())));
    public static final DeferredItem<DevilMeatItem> DEVIL_MEAT = ModItems.ITEMS.register("devil_meat",
            () -> new DevilMeatItem(new Item.Properties().rarity(Rarity.UNCOMMON)
                    .food(new FoodProperties.Builder().nutrition(6).saturationModifier(0.6F).alwaysEdible().build())));
    public static final DeferredItem<DevilCertificateItem> CERTIFICATE = ModItems.ITEMS.register("devil_certificate",
            () -> new DevilCertificateItem(new Item.Properties().stacksTo(1).rarity(Rarity.RARE).fireResistant()));

    public static final DeferredHolder<EntityType<?>, EntityType<GiantBatEntity>> GIANT_BAT = ModEntities.ENTITIES.register("giant_bat",
            () -> EntityType.Builder.of(GiantBatEntity::new, MobCategory.CREATURE).sized(1.2F, GiantBatEntity.TALL).eyeHeight(1.25F)
                    .clientTrackingRange(10).updateInterval(2).build("dorohedoro:giant_bat"));
    public static final DeferredItem<DeferredSpawnEggItem> GIANT_BAT_SPAWN_EGG = ModItems.ITEMS.register("giant_bat_spawn_egg",
            () -> new DeferredSpawnEggItem(GIANT_BAT, 0x2B211D, 0x8C2A22, new Item.Properties()));

    private static DeferredItem<TrainingArmorItem> piece(String id, ArmorItem.Type type) {
        return ModItems.ITEMS.register(id, () -> new TrainingArmorItem(SUIT_MATERIAL, type, new Item.Properties().durability(type.getDurability(37))));
    }

    /** Called before the shared registers are attached to the bus, so the entries above are in them. */
    public static void register(IEventBus modBus) {
        MATERIALS.register(modBus);
        ATTACHMENTS.register(modBus);
        modBus.addListener((EntityAttributeCreationEvent e) -> e.put(GIANT_BAT.get(), GiantBatEntity.attributes().build()));
        DevilNetwork.register(modBus);
        DevilExam.register();
        DevilForm.register();
    }

    /** True if every piece of the training suit is on. */
    static boolean fullSuit(LivingEntity wearer) {
        for (DeferredItem<TrainingArmorItem> piece : SUIT) {
            if (!wearer.getItemBySlot(piece.get().getEquipmentSlot()).is(piece.get())) return false;
        }
        return true;
    }

    static int suitPieces(LivingEntity wearer) {
        int n = 0;
        for (ItemStack worn : wearer.getArmorSlots()) if (worn.getItem() instanceof TrainingArmorItem) n++;
        return n;
    }
}
