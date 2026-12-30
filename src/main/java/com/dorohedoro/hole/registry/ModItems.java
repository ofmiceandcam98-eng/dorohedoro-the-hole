package com.dorohedoro.hole.registry;

import com.dorohedoro.hole.Dorohedoro;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.AxeItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.SwordItem;
import net.minecraft.world.item.Tiers;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.effect.MobEffectInstance;
import com.dorohedoro.hole.item.SewerEchoProbeItem;
import com.dorohedoro.hole.item.EmptySmokeFlaskItem;
import com.dorohedoro.hole.item.FilledSmokeFlaskItem;
import com.dorohedoro.hole.character.MagicType;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.DeferredSpawnEggItem;
import net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class ModItems {
    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(Dorohedoro.MOD_ID);
    private static final DeferredRegister<CreativeModeTab> TABS = DeferredRegister.create(Registries.CREATIVE_MODE_TAB, Dorohedoro.MOD_ID);

    /** Salvaged metal. Nine craft into an iron ingot, so scavenging alone can reach iron tools. */
    public static final DeferredItem<Item> SCRAP_METAL = ITEMS.registerSimpleItem("scrap_metal");
    /** Broken boards and crate slats picked out of the city's debris [AU]: the Hole's everyday wood, made into planks
     *  and sticks, or burnt. */
    public static final DeferredItem<Item> SCRAP_WOOD = ITEMS.registerSimpleItem("scrap_wood");
    /**
     * Gyoza, the Hole's food [CANON: Nikaido's Hungry Bug, and Caiman's favourite]. The chain [AU]: wheat and water make
     * wrappers, meat and a vegetable or mushroom make the filling, the two fold into raw gyoza, which fry in a furnace,
     * smoker or over a campfire. Small and quick to eat, they feed well.
     */
    public static final DeferredItem<Item> GYOZA_WRAPPER = ITEMS.registerSimpleItem("gyoza_wrapper");
    public static final DeferredItem<Item> GYOZA_FILLING = ITEMS.registerSimpleItem("gyoza_filling");
    public static final DeferredItem<Item> RAW_GYOZA = ITEMS.registerSimpleItem("raw_gyoza",
            new Item.Properties().food(new FoodProperties.Builder().nutrition(1).saturationModifier(0.1F)
                    .effect(() -> new MobEffectInstance(MobEffects.HUNGER, 300, 0), 0.4F).build()));
    public static final DeferredItem<Item> GYOZA = ITEMS.registerSimpleItem("gyoza",
            new Item.Properties().food(new FoodProperties.Builder().nutrition(4).saturationModifier(0.75F).fast().build()));
    /**
     * Mushroom stew special [AU, from the crafting seed: "mushrooms, bowl, spices; special food and minor buff"]: the
     * Hungry Bug's gyoza is the Hole's dish [CANON]; this is a stall's mushroom stew salted with the Hole's rock salt.
     * A stew as vanilla's are (the bowl comes back, it does not stack), two more hunger than mushroom stew and eight
     * seconds of Regeneration, as a suspicious stew of an oxeye daisy gives.
     */
    public static final DeferredItem<Item> MUSHROOM_STEW_SPECIAL = ITEMS.registerSimpleItem("mushroom_stew_special",
            new Item.Properties().stacksTo(1).food(new FoodProperties.Builder().nutrition(8).saturationModifier(0.6F)
                    .usingConvertsTo(net.minecraft.world.item.Items.BOWL)
                    .effect(() -> new MobEffectInstance(MobEffects.REGENERATION, 160, 0), 1.0F).build()));
    /**
     * Scavenged weapons and tools [AU, in the Hole's spirit: its people fight with whatever the junk heaps give them].
     * Damage counts the fist: a rusted pipe hits for 5 at 1.2 a second, the combat knife for 4 at 2.4, the pipe wrench
     * for 6 at 1.0, the industrial hatchet for 7 at 1.2 and chops like an iron axe. Swords take sword enchantments.
     */
    /** Stone's numbers, but mended with scrap metal rather than cobblestone. */
    public static final net.neoforged.neoforge.common.SimpleTier SCRAP_TIER = new net.neoforged.neoforge.common.SimpleTier(
            net.minecraft.tags.BlockTags.INCORRECT_FOR_STONE_TOOL, 131, 4.0F, 1.0F, 5,
            () -> net.minecraft.world.item.crafting.Ingredient.of(SCRAP_METAL.get()));
    public static final DeferredItem<SwordItem> RUSTED_PIPE = ITEMS.register("rusted_pipe",
            () -> new SwordItem(SCRAP_TIER, new Item.Properties().attributes(SwordItem.createAttributes(SCRAP_TIER, 3, -2.8F))));
    /** The knife, the wrench and the hatchet in vanilla's five tiers ({@link TieredItems}); the iron ones keep their
     *  first IDs, so older worlds keep them. Each tier hits one harder than the last, as vanilla's swords do. */
    public static final TieredItems.Family<SwordItem> COMBAT_KNIVES = TieredItems.register(ITEMS, "combat_knife", TieredItems.Grade.IRON,
            (tier, props) -> new SwordItem(tier, props.attributes(SwordItem.createAttributes(tier, 1, -1.6F))));
    /** The pipe wrench also turns machines to face another way ({@link com.dorohedoro.hole.item.PipeWrenchItem}). */
    public static final TieredItems.Family<com.dorohedoro.hole.item.PipeWrenchItem> PIPE_WRENCHES = TieredItems.register(ITEMS, "pipe_wrench", TieredItems.Grade.IRON,
            (tier, props) -> new com.dorohedoro.hole.item.PipeWrenchItem(tier, props.attributes(SwordItem.createAttributes(tier, 3, -3.0F))));
    public static final TieredItems.Family<AxeItem> INDUSTRIAL_HATCHETS = TieredItems.register(ITEMS, "industrial_hatchet", TieredItems.Grade.IRON,
            (tier, props) -> new AxeItem(tier, props.attributes(AxeItem.createAttributes(tier, 4.0F, -2.8F))));
    public static final DeferredItem<SwordItem> COMBAT_KNIFE = COMBAT_KNIVES.get(TieredItems.Grade.IRON);
    /** Twin knives, born in five tiers: two of a tier's combat knives and a strap of leather. With the off hand empty
     *  the second knife lands with the first ({@link com.dorohedoro.hole.item.TwinKnivesItem}). */
    public static final TieredItems.Family<com.dorohedoro.hole.item.TwinKnivesItem> TWIN_KNIVES = TieredItems.register(ITEMS,
            "twin_knives", TieredItems.Grade.IRON,
            (tier, props) -> new com.dorohedoro.hole.item.TwinKnivesItem(tier, props.attributes(SwordItem.createAttributes(tier, 1, -2.2F))));
    public static final DeferredItem<com.dorohedoro.hole.item.PipeWrenchItem> PIPE_WRENCH = PIPE_WRENCHES.get(TieredItems.Grade.IRON);
    public static final DeferredItem<AxeItem> INDUSTRIAL_HATCHET = INDUSTRIAL_HATCHETS.get(TieredItems.Grade.IRON);
    /** The frying pan in vanilla's five tiers: fries four of a food over heat in two seconds; the iron one (the bare
     *  ID) hits for 5 at 1.1 a second, one more or less a tier as vanilla's swords climb. */
    public static final TieredItems.Family<com.dorohedoro.hole.item.FryingPanItem> FRYING_PANS = TieredItems.register(ITEMS,
            "frying_pan", TieredItems.Grade.IRON,
            (tier, props) -> new com.dorohedoro.hole.item.FryingPanItem(tier, props.attributes(SwordItem.createAttributes(tier, 2, -2.9F))));
    public static final DeferredItem<com.dorohedoro.hole.item.FryingPanItem> FRYING_PAN = FRYING_PANS.get(TieredItems.Grade.IRON);
    public static final DeferredItem<Item> MEDICAL_BANDAGE = ITEMS.register("medical_bandage",
            () -> new com.dorohedoro.hole.item.MedicalBandageItem(new Item.Properties().stacksTo(16)));
    public static final DeferredItem<Item> RAW_SULFUR = ITEMS.registerSimpleItem("raw_sulfur");
    public static final DeferredItem<Item> ROCK_SALT = ITEMS.registerSimpleItem("rock_salt");
    public static final DeferredItem<Item> LIME_POWDER = ITEMS.registerSimpleItem("lime_powder");
    public static final DeferredItem<Item> REINFORCED_CHITIN = ITEMS.registerSimpleItem("reinforced_chitin");
    public static final DeferredItem<Item> ROACH_ANTENNA = ITEMS.registerSimpleItem("roach_antenna");
    public static final DeferredItem<Item> RAT_FUR = ITEMS.registerSimpleItem("rat_fur");
    public static final DeferredItem<Item> RAW_RAT_MEAT = ITEMS.registerSimpleItem("raw_rat_meat",
            new Item.Properties().food(new FoodProperties.Builder().nutrition(2).saturationModifier(0.15F).build()));
    public static final DeferredItem<Item> COOKED_RAT_MEAT = ITEMS.registerSimpleItem("cooked_rat_meat",
            new Item.Properties().food(new FoodProperties.Builder().nutrition(5).saturationModifier(0.55F).build()));
    public static final DeferredItem<Item> SALTED_RAT_RATION = ITEMS.registerSimpleItem("salted_rat_ration",
            new Item.Properties().food(new FoodProperties.Builder().nutrition(7).saturationModifier(0.7F).build()));
    public static final DeferredItem<Item> LEECH_MUCUS = ITEMS.registerSimpleItem("leech_mucus");
    public static final DeferredItem<Item> LEECH_SUCKER = ITEMS.registerSimpleItem("leech_sucker");
    public static final DeferredItem<Item> MEDICAL_SALVE = ITEMS.registerSimpleItem("medical_salve",
            new Item.Properties().food(new FoodProperties.Builder().nutrition(0).saturationModifier(0.0F)
                    .alwaysEdible().effect(() -> new MobEffectInstance(MobEffects.REGENERATION, 100, 0), 1.0F).build()));
    public static final DeferredItem<Item> LUMINOUS_SCALE = ITEMS.registerSimpleItem("luminous_scale");
    /** The Militia's spear, a head impaled on it [CANON: the Militia panel]: an iron sword's bite, slower; drawn back and
     *  let go, a longer stab ({@link com.dorohedoro.hole.item.MilitiaSpearItem}). */
    public static final TieredItems.Family<com.dorohedoro.hole.item.MilitiaSpearItem> MILITIA_SPEARS = TieredItems.register(ITEMS,
            "militia_spear", TieredItems.Grade.IRON, (tier, props) -> new com.dorohedoro.hole.item.MilitiaSpearItem(tier,
                    props.attributes(net.minecraft.world.item.SwordItem.createAttributes(tier, 4, -2.8F))));
    /** The iron spear, the militia's own: they carry it and sell it, and it is never crafted (the other tiers are). */
    public static final DeferredItem<com.dorohedoro.hole.item.MilitiaSpearItem> MILITIA_SPEAR = MILITIA_SPEARS.get(TieredItems.Grade.IRON);
    /** One of the old militia's eight records, its number in custom_data ({@link com.dorohedoro.hole.militia.MilitiaRecords}). */
    public static final DeferredItem<Item> MILITIA_RECORD = ITEMS.register("militia_record",
            () -> new com.dorohedoro.hole.item.MilitiaRecordItem(new Item.Properties().stacksTo(16)));
    public static final DeferredItem<Item> MOTH_SILK = ITEMS.registerSimpleItem("moth_silk");
    public static final DeferredItem<Item> GLOW_TONIC = ITEMS.registerSimpleItem("glow_tonic",
            new Item.Properties().food(new FoodProperties.Builder().nutrition(0).saturationModifier(0.0F)
                    .alwaysEdible().effect(() -> new MobEffectInstance(MobEffects.NIGHT_VISION, 1800, 0), 1.0F).build()));
    public static final DeferredItem<Item> RAW_ZINC = ITEMS.registerSimpleItem("raw_zinc");
    public static final DeferredItem<Item> ZINC_INGOT = ITEMS.registerSimpleItem("zinc_ingot");
    public static final DeferredItem<Item> BRASS_INGOT = ITEMS.registerSimpleItem("brass_ingot");
    public static final DeferredItem<Item> OIL_SHALE_CHUNK = ITEMS.registerSimpleItem("oil_shale_chunk");
    public static final DeferredItem<Item> BITUMEN = ITEMS.registerSimpleItem("bitumen");
    public static final DeferredItem<Item> SLUDGE_GLAND = ITEMS.registerSimpleItem("sludge_gland");
    public static final DeferredItem<Item> COAGULATED_TAR = ITEMS.registerSimpleItem("coagulated_tar");
    public static final DeferredItem<Item> CORROSIVE_GLAND = ITEMS.registerSimpleItem("corrosive_gland");
    public static final DeferredItem<Item> METALLIC_CARAPACE = ITEMS.registerSimpleItem("metallic_carapace");
    public static final DeferredItem<Item> BURROWER_CLAW = ITEMS.registerSimpleItem("burrower_claw");
    public static final DeferredItem<Item> DENSE_HIDE = ITEMS.registerSimpleItem("dense_hide");
    public static final DeferredItem<Item> SPORE_SAC = ITEMS.registerSimpleItem("spore_sac");
    public static final DeferredItem<Item> FUNGAL_MEMBRANE = ITEMS.registerSimpleItem("fungal_membrane");
    public static final DeferredItem<Item> ANTIDOTE_POULTICE = ITEMS.register("antidote_poultice",
            () -> new com.dorohedoro.hole.item.AntidotePoulticeItem(new Item.Properties().stacksTo(16)
                    .food(new FoodProperties.Builder().nutrition(0).saturationModifier(0.0F).alwaysEdible().build())));
    public static final DeferredItem<Item> SEWER_SEALANT = ITEMS.registerSimpleItem("sewer_sealant");
    /** Thrown like a snowball: slows what it hits and carries Hole Toxin. Four make an Ash-Snow block. */
    public static final DeferredItem<com.dorohedoro.hole.hazard.AshSnowball.ItemType> ASH_SNOWBALL = ITEMS.register("ash_snowball",
            () -> new com.dorohedoro.hole.hazard.AshSnowball.ItemType(new Item.Properties().stacksTo(16)));
    public static final DeferredItem<SewerEchoProbeItem> SEWER_ECHO_PROBE = ITEMS.register("sewer_echo_probe",
            () -> new SewerEchoProbeItem(new Item.Properties().stacksTo(1).durability(64)));
    /** Recovered from smoke-stained machinery and abandoned laboratories; furnace processing yields usable residue. */
    public static final DeferredItem<Item> SMOKE_SOAKED_FILTER = ITEMS.registerSimpleItem("smoke_soaked_filter");
    public static final DeferredItem<Item> SMOKE_RESIDUE = ITEMS.registerSimpleItem("smoke_residue");
    public static final DeferredItem<Item> SMOKE_CONDENSER = ITEMS.registerSimpleItem("smoke_condenser");
    public static final DeferredItem<Item> SMOKE_CONDUIT = ITEMS.registerSimpleItem("smoke_conduit");
    public static final DeferredItem<Item> PRESERVED_SMOKE_CONDUIT = ITEMS.registerSimpleItem("preserved_smoke_conduit");
    public static final DeferredItem<Item> DOOR_ACTIVATION_TOOL = ITEMS.registerSimpleItem("door_activation_tool", new Item.Properties().stacksTo(1));
    public static final DeferredItem<Item> DEVIL_SIGIL = ITEMS.registerSimpleItem("devil_sigil", new Item.Properties().stacksTo(1));
    public static final DeferredItem<Item> RITUAL_TOOL = ITEMS.registerSimpleItem("ritual_tool", new Item.Properties().stacksTo(1));


    /** Finite stored smoke; each colored label identifies the ORIGINAL producer's magic. One flask per type, in
     * {@link MagicType} order: the eight originals keep their named fields. */
    private static final java.util.EnumMap<MagicType, DeferredItem<FilledSmokeFlaskItem>> SMOKE_FLASKS = new java.util.EnumMap<>(MagicType.class);
    public static final DeferredItem<EmptySmokeFlaskItem> EMPTY_SMOKE_FLASK = ITEMS.register("empty_smoke_flask",
            () -> new EmptySmokeFlaskItem(new Item.Properties().stacksTo(16)));
    public static final DeferredItem<FilledSmokeFlaskItem> MUSHROOM_SMOKE_FLASK = registerSmokeFlask(MagicType.MUSHROOM);
    public static final DeferredItem<FilledSmokeFlaskItem> REPTILE_SMOKE_FLASK = registerSmokeFlask(MagicType.REPTILE);
    public static final DeferredItem<FilledSmokeFlaskItem> DISMEMBERMENT_SMOKE_FLASK = registerSmokeFlask(MagicType.DISMEMBERMENT);
    public static final DeferredItem<FilledSmokeFlaskItem> HEALING_SMOKE_FLASK = registerSmokeFlask(MagicType.HEALING);
    public static final DeferredItem<FilledSmokeFlaskItem> CURSE_SMOKE_FLASK = registerSmokeFlask(MagicType.CURSE);
    public static final DeferredItem<FilledSmokeFlaskItem> PROTECTION_SMOKE_FLASK = registerSmokeFlask(MagicType.PROTECTION);
    public static final DeferredItem<FilledSmokeFlaskItem> TIME_SMOKE_FLASK = registerSmokeFlask(MagicType.TIME);
    public static final DeferredItem<FilledSmokeFlaskItem> DESTRUCTION_SMOKE_FLASK = registerSmokeFlask(MagicType.DESTRUCTION);
    static {
        for (MagicType type : MagicType.values()) if (!SMOKE_FLASKS.containsKey(type)) registerSmokeFlask(type);
    }
    private static DeferredItem<FilledSmokeFlaskItem> registerSmokeFlask(MagicType type) {
        DeferredItem<FilledSmokeFlaskItem> flask = ITEMS.register(type.id() + "_smoke_flask",
                () -> new FilledSmokeFlaskItem(type, new Item.Properties().stacksTo(16)));
        SMOKE_FLASKS.put(type, flask);
        return flask;
    }
    public static Item smokeFlask(MagicType type) {
        return SMOKE_FLASKS.get(type).get();
    }

    /** A stoppered jar for refined smoke [AU, from the crafting seed: "glass bottle, clay, cork substitute"]. */
    public static final DeferredItem<Item> REAGENT_JAR = ITEMS.registerSimpleItem("reagent_jar", new Item.Properties().stacksTo(16));
    /** Smoke residue refined over heat in a Smoke Refinery. Its jar comes back when it goes into a recipe. */
    public static final DeferredItem<Item> REFINED_SMOKE = ITEMS.register("refined_smoke",
            () -> new Item(new Item.Properties().stacksTo(16).craftRemainder(REAGENT_JAR.get())));
    /** Four charges of one sorcerer's smoke ({@link com.dorohedoro.hole.item.SmokeCanisterItem}); this one is empty. */
    public static final DeferredItem<com.dorohedoro.hole.item.SmokeCanisterItem> SMOKE_CANISTER = ITEMS.register("smoke_canister",
            () -> new com.dorohedoro.hole.item.SmokeCanisterItem(null, new Item.Properties().stacksTo(1)));
    /**
     * One filled canister per kind of magic, {@code <kind>_smoke_canister}, registered over {@link MagicType#values()}
     * so a new kind gets its canister without a change here.
     */
    public static final java.util.Map<MagicType, DeferredItem<com.dorohedoro.hole.item.SmokeCanisterItem>> SMOKE_CANISTERS = registerSmokeCanisters();
    private static java.util.Map<MagicType, DeferredItem<com.dorohedoro.hole.item.SmokeCanisterItem>> registerSmokeCanisters() {
        var canisters = new java.util.EnumMap<MagicType, DeferredItem<com.dorohedoro.hole.item.SmokeCanisterItem>>(MagicType.class);
        for (MagicType type : MagicType.values())
            canisters.put(type, ITEMS.register(type.id() + "_smoke_canister",
                    () -> new com.dorohedoro.hole.item.SmokeCanisterItem(type, new Item.Properties().stacksTo(1))));
        return java.util.Collections.unmodifiableMap(canisters);
    }
    public static Item smokeCanister(MagicType type) {
        return SMOKE_CANISTERS.get(type).get();
    }

    // Canon smoke goods (docs/MAGIC_CANON_COVERAGE.md). Their textures are vanilla placeholders until the owner
    // approves art: see docs/evidence/magic/.
    /** What Meat pie magic makes of a creature [CANON: Fukuyama]. */
    public static final DeferredItem<Item> MEAT_PIE = ITEMS.registerSimpleItem("meat_pie",
            new Item.Properties().food(new FoodProperties.Builder().nutrition(8).saturationModifier(0.6f).build()));
    /** Black Powder [CANON]: never crafted; the Cross-Eyes sell it and carry it. */
    public static final DeferredItem<com.dorohedoro.hole.item.BlackPowderItem> BLACK_POWDER = ITEMS.register("black_powder_packet",
            () -> new com.dorohedoro.hole.item.BlackPowderItem(true, new Item.Properties().stacksTo(16).rarity(net.minecraft.world.item.Rarity.UNCOMMON)));
    /** Coal dust sold as Black Powder [CANON]: the same name and look; a Smoke Assay tells it apart. */
    public static final DeferredItem<com.dorohedoro.hole.item.BlackPowderItem> FAKE_BLACK_POWDER = ITEMS.register("coal_dust_packet",
            () -> new com.dorohedoro.hole.item.BlackPowderItem(false, new Item.Properties().stacksTo(16).rarity(net.minecraft.world.item.Rarity.UNCOMMON)));
    public static final DeferredItem<com.dorohedoro.hole.item.SmokeSuppressantItem> SMOKE_SUPPRESSANT = ITEMS.register("smoke_suppressant",
            () -> new com.dorohedoro.hole.item.SmokeSuppressantItem(new Item.Properties().stacksTo(16)));
    public static final DeferredItem<com.dorohedoro.hole.item.SmokeAssayItem> SMOKE_ASSAY = ITEMS.register("smoke_assay",
            () -> new com.dorohedoro.hole.item.SmokeAssayItem(new Item.Properties().stacksTo(1)));

    /** Original owner-bound limbs can be surgically reattached using their item provenance. */
    public static final DeferredItem<com.dorohedoro.hole.item.SeveredLimbItem> SEVERED_LEFT_ARM = ITEMS.register(
            "severed_left_arm", () -> new com.dorohedoro.hole.item.SeveredLimbItem(
                com.dorohedoro.hole.magic.OtherMagicMechanics.LEFT_ARM, new Item.Properties().stacksTo(1)));
    public static final DeferredItem<com.dorohedoro.hole.item.SeveredLimbItem> SEVERED_RIGHT_ARM = ITEMS.register(
            "severed_right_arm", () -> new com.dorohedoro.hole.item.SeveredLimbItem(
                com.dorohedoro.hole.magic.OtherMagicMechanics.RIGHT_ARM, new Item.Properties().stacksTo(1)));
    public static final DeferredItem<com.dorohedoro.hole.item.SeveredLimbItem> SEVERED_LEFT_LEG = ITEMS.register(
            "severed_left_leg", () -> new com.dorohedoro.hole.item.SeveredLimbItem(
                com.dorohedoro.hole.magic.OtherMagicMechanics.LEFT_LEG, new Item.Properties().stacksTo(1)));
    public static final DeferredItem<com.dorohedoro.hole.item.SeveredLimbItem> SEVERED_RIGHT_LEG = ITEMS.register(
            "severed_right_leg", () -> new com.dorohedoro.hole.item.SeveredLimbItem(
                com.dorohedoro.hole.magic.OtherMagicMechanics.RIGHT_LEG, new Item.Properties().stacksTo(1)));
    /** Consumable instruments for a Human or other non-Healing field surgeon. */
    public static final DeferredItem<com.dorohedoro.hole.item.SurgicalReattachmentKitItem> SURGICAL_REATTACHMENT_KIT = ITEMS.register(
            "surgical_reattachment_kit", () -> new com.dorohedoro.hole.item.SurgicalReattachmentKitItem(
                new Item.Properties().stacksTo(16)));

    /** Cooked limbs are food only. No owner token survives normal vanilla cooking,
     * so cooked parts can never be used for reattachment. */
    public static final DeferredItem<Item> COOKED_LEFT_ARM = cookedLimb("cooked_left_arm");
    public static final DeferredItem<Item> COOKED_RIGHT_ARM = cookedLimb("cooked_right_arm");
    public static final DeferredItem<Item> COOKED_LEFT_LEG = cookedLimb("cooked_left_leg");
    public static final DeferredItem<Item> COOKED_RIGHT_LEG = cookedLimb("cooked_right_leg");
    private static DeferredItem<Item> cookedLimb(String id) {
        return ITEMS.registerSimpleItem(id, new Item.Properties().stacksTo(16)
            .food(new FoodProperties.Builder().nutrition(6).saturationModifier(.65F).build()));
    }

    public static Item severedLimb(int limb) {
        return switch (limb) {
            case 1 -> SEVERED_LEFT_ARM.get();
            case 2 -> SEVERED_RIGHT_ARM.get();
            case 4 -> SEVERED_LEFT_LEG.get();
            case 8 -> SEVERED_RIGHT_LEG.get();
            default -> throw new IllegalArgumentException("Not a severable limb: " + limb);
        };
    }

    /** Testing utilities, Creative-only: real 1.21.1 NeoForge eggs linked to the corresponding mob types.
     * Use NeoForge's deferred egg rather than resolving entity types during static registration. */
    public static final DeferredItem<DeferredSpawnEggItem> SEWER_ROACH_SPAWN_EGG = ITEMS.register(
            "sewer_roach_spawn_egg", () -> new DeferredSpawnEggItem(
                    ModEntities.SEWER_ROACH, 0x453023, 0xBC8350, new Item.Properties()));
    public static final DeferredItem<DeferredSpawnEggItem> SCRAP_RAT_SPAWN_EGG = ITEMS.register(
            "scrap_rat_spawn_egg", () -> new DeferredSpawnEggItem(
                    ModEntities.SCRAP_RAT, 0x786B64, 0xD69AA5, new Item.Properties()));
    public static final DeferredItem<DeferredSpawnEggItem> SEWER_LEECH_SPAWN_EGG = ITEMS.register(
            "sewer_leech_spawn_egg", () -> new DeferredSpawnEggItem(
                    ModEntities.SEWER_LEECH, 0x54283B, 0xD58B9B, new Item.Properties()));
    public static final DeferredItem<DeferredSpawnEggItem> GLOW_MOTH_SPAWN_EGG = ITEMS.register(
            "glow_moth_spawn_egg", () -> new DeferredSpawnEggItem(
                    ModEntities.GLOW_MOTH, 0x829982, 0xEDF4C5, new Item.Properties()));
    public static final DeferredItem<DeferredSpawnEggItem> SLUDGE_CRAWLER_SPAWN_EGG = ITEMS.register(
            "sludge_crawler_spawn_egg", () -> new DeferredSpawnEggItem(
                    ModEntities.SLUDGE_CRAWLER, 0x435443, 0xB1B96F, new Item.Properties()));
    public static final DeferredItem<DeferredSpawnEggItem> RUST_EATER_BEETLE_SPAWN_EGG = ITEMS.register(
            "rust_eater_beetle_spawn_egg", () -> new DeferredSpawnEggItem(
                    ModEntities.RUST_EATER_BEETLE, 0x654B3B, 0xCB905A, new Item.Properties()));
    public static final DeferredItem<DeferredSpawnEggItem> CAVERN_BURROWER_SPAWN_EGG = ITEMS.register(
            "cavern_burrower_spawn_egg", () -> new DeferredSpawnEggItem(
                    ModEntities.CAVERN_BURROWER, 0x4D5353, 0xA98A66, new Item.Properties()));
    public static final DeferredItem<DeferredSpawnEggItem> CROSS_EYES_SPAWN_EGG = ITEMS.register(
            "cross_eyes_spawn_egg", () -> new DeferredSpawnEggItem(
                    ModEntities.CROSS_EYES, 0x2A2B30, 0xB3241F, new Item.Properties()));
    public static final DeferredItem<DeferredSpawnEggItem> MILITIA_SPAWN_EGG = ITEMS.register(
            "militia_member_spawn_egg", () -> new DeferredSpawnEggItem(
                    ModEntities.MILITIA, 0x7A6B55, 0xC9A43A, new Item.Properties()));
    public static final DeferredItem<DeferredSpawnEggItem> EN_GOON_SPAWN_EGG = ITEMS.register(
            "en_goon_spawn_egg", () -> new DeferredSpawnEggItem(
                    ModEntities.EN_GOON, 0x1F1D22, 0xE3DCCB, new Item.Properties()));
    /** Shin's claw hammer [CANON: his weapon of choice besides his magic]. */
    public static final TieredItems.Family<net.minecraft.world.item.SwordItem> CLAW_HAMMERS = TieredItems.register(ITEMS,
            "claw_hammer", TieredItems.Grade.IRON, (tier, props) -> new net.minecraft.world.item.SwordItem(tier,
                    props.attributes(net.minecraft.world.item.SwordItem.createAttributes(tier, 4, -2.9F))));
    public static final DeferredItem<net.minecraft.world.item.SwordItem> CLAW_HAMMER = CLAW_HAMMERS.get(TieredItems.Grade.IRON);
    /** A spawn egg for each of the cast, in their own colours. */
    public static final java.util.Map<com.dorohedoro.hole.entity.CastEntity.Who, DeferredItem<DeferredSpawnEggItem>> CAST_EGGS =
            new java.util.EnumMap<>(com.dorohedoro.hole.entity.CastEntity.Who.class);
    private static final int[][] CAST_EGG_COLOURS = {
            {0x3A3236, 0xB3261E}, {0x1D1D22, 0xE8D27A}, {0x653C98, 0x1E1C22}, {0x1F1F22, 0x7C4FA8}, {0x4F5B33, 0xB52A22},
            {0xE6E2DA, 0xB8722E}, {0xE7A3B5, 0xA82A2A}, {0x3D5FAE, 0xE8E2D0}, {0x5E5A42, 0xCBB994}, {0xE6DFCF, 0x8C1F1F},
            {0xA08A62, 0xA8282C}, {0x2E2622, 0xE6E4DE}, {0x3D5A80, 0xD9CFB8}, {0x3D3A3E, 0x1A1716}, {0x9D9FA6, 0xB3302A}};

    static {
        for (com.dorohedoro.hole.entity.CastEntity.Who who : com.dorohedoro.hole.entity.CastEntity.Who.values()) {
            int[] c = CAST_EGG_COLOURS[who.ordinal()];
            CAST_EGGS.put(who, ITEMS.register(who.id + "_spawn_egg", () -> new DeferredSpawnEggItem(ModEntities.CAST.get(who), c[0], c[1], new Item.Properties())));
        }
    }

    public static final DeferredItem<DeferredSpawnEggItem> SPORE_CRAWLER_SPAWN_EGG = ITEMS.register(
            "spore_crawler_spawn_egg", () -> new DeferredSpawnEggItem(
                    ModEntities.SPORE_CRAWLER, 0x534364, 0xADC681, new Item.Properties()));

    public static final DeferredHolder<CreativeModeTab, CreativeModeTab> TAB = TABS.register("hole", () -> CreativeModeTab.builder()
            .title(Component.translatable("itemGroup.dorohedoro.hole"))
            .icon(() -> new ItemStack(SCRAP_METAL.get()))
            .displayItems((parameters, output) -> ITEMS.getEntries().forEach(item -> {
                // The records, each one, in place of a blank record.
                if (item.get() == MILITIA_RECORD.get()) {
                    for (int n = 1; n <= com.dorohedoro.hole.militia.MilitiaRecords.COUNT; n++)
                        output.accept(com.dorohedoro.hole.militia.MilitiaRecords.stack(n));
                } else output.accept(item.get());
            }))
            .build());

    /** Dedicated, searchable testing tab. Eggs are also present under The Hole and vanilla Spawn Eggs. */
    public static final DeferredHolder<CreativeModeTab, CreativeModeTab> CREATURES_TAB = TABS.register("creatures", () -> CreativeModeTab.builder()
            .title(Component.translatable("itemGroup.dorohedoro.creatures"))
            .icon(() -> new ItemStack(SEWER_ROACH_SPAWN_EGG.get()))
            .displayItems((parameters, output) -> {
                output.accept(SEWER_ROACH_SPAWN_EGG.get());
                output.accept(SCRAP_RAT_SPAWN_EGG.get());
                output.accept(SEWER_LEECH_SPAWN_EGG.get());
                output.accept(GLOW_MOTH_SPAWN_EGG.get());
                output.accept(SLUDGE_CRAWLER_SPAWN_EGG.get());
                output.accept(RUST_EATER_BEETLE_SPAWN_EGG.get());
                output.accept(CAVERN_BURROWER_SPAWN_EGG.get());
                output.accept(SPORE_CRAWLER_SPAWN_EGG.get());
                output.accept(MILITIA_SPAWN_EGG.get());
            })
            .build());

    /** Also expose Dorohedoro creatures in the vanilla Spawn Eggs tab for easy testing. */
    private static void addToVanillaSpawnEggs(BuildCreativeModeTabContentsEvent event) {
        if (event.getTabKey() != CreativeModeTabs.SPAWN_EGGS) return;
        addEggIfMissing(event, SEWER_ROACH_SPAWN_EGG.get());
        addEggIfMissing(event, SCRAP_RAT_SPAWN_EGG.get());
        addEggIfMissing(event, SEWER_LEECH_SPAWN_EGG.get());
        addEggIfMissing(event, GLOW_MOTH_SPAWN_EGG.get());
        addEggIfMissing(event, SLUDGE_CRAWLER_SPAWN_EGG.get());
        addEggIfMissing(event, RUST_EATER_BEETLE_SPAWN_EGG.get());
        addEggIfMissing(event, CAVERN_BURROWER_SPAWN_EGG.get());
        addEggIfMissing(event, SPORE_CRAWLER_SPAWN_EGG.get());
        addEggIfMissing(event, MILITIA_SPAWN_EGG.get());
    }

    /** Avoid duplicate items if another tab-population hook has already added the egg. */
    private static void addEggIfMissing(BuildCreativeModeTabContentsEvent event, Item egg) {
        if (event.getParentEntries().stream().noneMatch(stack -> stack.is(egg))) {
            event.accept(egg);
        }
    }

    private ModItems() {}

    public static void register(IEventBus modBus) {
        ITEMS.register(modBus);
        TABS.register(modBus);
        modBus.addListener(ModItems::addToVanillaSpawnEggs);
    }
}
