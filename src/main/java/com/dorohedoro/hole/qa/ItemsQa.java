package com.dorohedoro.hole.qa;

import com.dorohedoro.hole.Dorohedoro;
import com.dorohedoro.hole.item.FryingPanItem;
import com.dorohedoro.hole.machine.SmokeDetectorBlock;
import com.dorohedoro.hole.registry.ModItems;
import com.dorohedoro.hole.registry.TieredItems;
import com.google.gson.JsonObject;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.ItemAttributeModifiers;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.ShapedRecipe;
import net.minecraft.world.item.crafting.SmithingRecipeInput;
import net.minecraft.world.level.block.AbstractFurnaceBlock;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Headless checks for the crafting seed's items, on the dedicated server (no window): every five-tier family's recipes
 * through the real recipe manager (laid out as a player would, so a clashing recipe would show), the netherite upgrade
 * at the smithing table's recipe, each tier's numbers against vanilla's climb, the hatchets' chopping, the frying
 * pan's frying by a fake player looking at a real campfire, furnace and stone, the pipe wrench on machines, the twin
 * knives, the smoke detector, the smoke still (its recipes, the refinery by hand over heat and cold, and the smoke
 * canister filled and released), the mushroom stew special eaten, and the home-made masks and their bench. Set {@code DOROHEDORO_QA_ITEMS=false} to skip.
 */
final class ItemsQa {
    private ItemsQa() {}

    /** A family, its iron-tier hit and speed (the hit climbs one a tier from wood's), and whether its iron is crafted. */
    private record Family(TieredItems.Family<?> items, float woodenHit, double speed, boolean ironCrafted) {}

    static JsonObject run(MinecraftServer server, SorcererTownQa.Check check) {
        JsonObject report = new JsonObject();
        if ("false".equalsIgnoreCase(System.getenv("DOROHEDORO_QA_ITEMS"))) {
            report.addProperty("skipped", "DOROHEDORO_QA_ITEMS=false");
            return report;
        }
        try {
            List<Family> families = List.of(
                    new Family(ModItems.FRYING_PANS, 3F, 1.1, true),
                    new Family(ModItems.COMBAT_KNIVES, 2F, 2.4, true),
                    new Family(ModItems.PIPE_WRENCHES, 4F, 1.0, true),
                    new Family(ModItems.INDUSTRIAL_HATCHETS, 5F, 1.2, true),
                    new Family(ModItems.CLAW_HAMMERS, 5F, 1.1, true),
                    new Family(ModItems.MILITIA_SPEARS, 5F, 1.2, false),
                    new Family(ModItems.TWIN_KNIVES, 2F, 1.8, true));
            for (Family family : families) {
                recipes(server, family, check);
                smithing(server, family.items(), check);
                numbers(family, check);
            }
            chopping(check);
            spears(check);
            frying(server, check);
            wrenching(server, check);
            twinKnives(server, check);
            detector(server, check);
            still(server, check);
            refinery(server, check);
            canister(server, check);
            stew(server, check);
            masks(server, check);
        } catch (Exception e) {
            Dorohedoro.LOGGER.error("Items QA failed", e);
            check.check("items_qa_ran", false, e.toString());
        }
        return report;
    }

    /** Each crafted tier, laid out in a 3x3 grid from its own recipe and matched again by the manager. */
    private static void recipes(MinecraftServer server, Family family, SorcererTownQa.Check check) {
        ServerLevel level = server.overworld();
        for (TieredItems.Grade grade : TieredItems.Grade.values()) {
            if (grade == TieredItems.Grade.NETHERITE) continue;
            Item item = family.items().get(grade).get();
            String id = family.items().id(grade);
            if (grade == TieredItems.Grade.IRON && !family.ironCrafted()) {
                List<String> makers = new ArrayList<>();
                for (var holder : server.getRecipeManager().getAllRecipesFor(RecipeType.CRAFTING))
                    if (holder.value().getResultItem(level.registryAccess()).is(item)) makers.add(holder.id().toString());
                check.check("recipe_none_for_" + id, makers.isEmpty(), makers.isEmpty() ? "not craftable, as meant" : "made by " + makers);
                continue;
            }
            craft(server, id, item, check);
        }
    }

    /**
     * The named recipe laid out in a 3x3 grid as a player would and matched again by the manager, checked to make the
     * item. Returns what the grid keeps once it is taken (a bucket's bucket, a jar's jar), empty if it failed.
     */
    private static List<ItemStack> craft(MinecraftServer server, String id, Item item, SorcererTownQa.Check check) {
        ServerLevel level = server.overworld();
        var holder = server.getRecipeManager().byKey(ResourceLocation.fromNamespaceAndPath(Dorohedoro.MOD_ID, id));
        if (holder.isEmpty()) {
            check.check("recipe_" + id, false, "no recipe " + id);
            return List.of();
        }
        var recipe = holder.get().value();
        List<ItemStack> grid = new ArrayList<>();
        for (int n = 0; n < 9; n++) grid.add(ItemStack.EMPTY);
        int width = recipe instanceof ShapedRecipe shaped ? shaped.getWidth() : 3;
        var ingredients = recipe.getIngredients();
        for (int n = 0; n < ingredients.size(); n++) {
            Ingredient ingredient = ingredients.get(n);
            ItemStack[] options = ingredient.getItems();
            if (options.length == 0) continue;
            grid.set((n / width) * 3 + n % width, options[0].copyWithCount(1));
        }
        CraftingInput input = CraftingInput.of(3, 3, grid);
        var match = server.getRecipeManager().getRecipeFor(RecipeType.CRAFTING, input, level);
        var made = match.map(h -> h.value().assemble(input, level.registryAccess())).orElse(ItemStack.EMPTY);
        check.check("recipe_" + id, made.is(item), "a table laid out " + describe(grid) + " makes " + made);
        if (match.isEmpty()) return List.of();
        return match.get().value().getRemainingItems(input).stream().filter(stack -> !stack.isEmpty()).toList();
    }

    private static void smithing(MinecraftServer server, TieredItems.Family<?> family, SorcererTownQa.Check check) {
        ServerLevel level = server.overworld();
        var input = new SmithingRecipeInput(new ItemStack(Items.NETHERITE_UPGRADE_SMITHING_TEMPLATE),
                new ItemStack(family.get(TieredItems.Grade.DIAMOND).get()), new ItemStack(Items.NETHERITE_INGOT));
        var made = server.getRecipeManager().getRecipeFor(RecipeType.SMITHING, input, level)
                .map(h -> h.value().assemble(input, level.registryAccess())).orElse(ItemStack.EMPTY);
        String id = family.id(TieredItems.Grade.NETHERITE);
        check.check("smithing_" + id, made.is(family.get(TieredItems.Grade.NETHERITE).get()),
                "template, " + family.id(TieredItems.Grade.DIAMOND) + " and a netherite ingot make " + made);
    }

    /** Hit (with the fist), speed, uses and fire resistance of every tier. */
    private static void numbers(Family family, SorcererTownQa.Check check) {
        TieredItems.Grade[] grades = TieredItems.Grade.values();
        for (int n = 0; n < grades.length; n++) {
            TieredItems.Grade grade = grades[n];
            ItemStack stack = new ItemStack(family.items().get(grade).get());
            var modifiers = stack.getOrDefault(DataComponents.ATTRIBUTE_MODIFIERS, ItemAttributeModifiers.EMPTY);
            double hit = 1, speed = 4;
            for (var entry : modifiers.modifiers()) {
                if (entry.attribute().is(Attributes.ATTACK_DAMAGE)) hit += entry.modifier().amount();
                if (entry.attribute().is(Attributes.ATTACK_SPEED)) speed += entry.modifier().amount();
            }
            float expected = family.woodenHit() + n;
            boolean fire = stack.has(DataComponents.FIRE_RESISTANT);
            boolean ok = Math.abs(hit - expected) < 0.01 && Math.abs(speed - family.speed()) < 0.01
                    && stack.getMaxDamage() == grade.tier.getUses() && fire == (grade == TieredItems.Grade.NETHERITE);
            check.check("tier_" + family.items().id(grade), ok, String.format(Locale.ROOT,
                    "hit %.1f at %.1f, %d uses, fire-resistant %s (expected %.1f at %.1f, %d uses); named %s",
                    hit, speed, stack.getMaxDamage(), fire, expected, family.speed(), grade.tier.getUses(), stack.getHoverName().getString()));
        }
    }

    private static void chopping(SorcererTownQa.Check check) {
        for (TieredItems.Grade grade : TieredItems.Grade.values()) {
            ItemStack hatchet = new ItemStack(ModItems.INDUSTRIAL_HATCHETS.get(grade).get());
            float chop = hatchet.getDestroySpeed(Blocks.OAK_LOG.defaultBlockState());
            boolean strips = hatchet.canPerformAction(net.neoforged.neoforge.common.ItemAbilities.AXE_STRIP);
            check.check("chops_" + ModItems.INDUSTRIAL_HATCHETS.id(grade), Math.abs(chop - grade.tier.getSpeed()) < 0.01 && strips,
                    "oak log at " + chop + " (the tier's " + grade.tier.getSpeed() + "), strips logs " + strips);
        }
    }

    /** Every spear tier counts as arms for the militia's orders, as the iron one always has. */
    private static void spears(SorcererTownQa.Check check) {
        List<String> wrong = new ArrayList<>();
        for (var spear : ModItems.MILITIA_SPEARS.all())
            if (com.dorohedoro.hole.militia.MilitiaOrders.wants(new ItemStack(spear.get())) != com.dorohedoro.hole.militia.MilitiaOrders.Kind.ARMS)
                wrong.add(BuiltInRegistries.ITEM.getKey(spear.get()).getPath());
        check.check("spears_are_arms", wrong.isEmpty(), wrong.isEmpty() ? "all five tiers" : "not arms: " + wrong);
    }

    /**
     * A fake player (a real server player) stands high over spawn looking down at a lit campfire with six raw gyoza:
     * the pan's use starts on the campfire, and two seconds' use fries four and wears the pan one point. Then a lit
     * furnace in the same spot: the use starts there too (so it is not opened) and fries the last two. Then stone:
     * nothing starts, nothing fries.
     */
    private static void frying(MinecraftServer server, SorcererTownQa.Check check) {
        ServerLevel level = server.overworld();
        BlockPos spawn = level.getSharedSpawnPos();
        BlockPos heat = new BlockPos(spawn.getX(), 300, spawn.getZ());
        BlockPos floor = heat.below();
        var player = net.neoforged.neoforge.common.util.FakePlayerFactory.getMinecraft(level);
        BlockState[] before = {level.getBlockState(floor), level.getBlockState(heat)};
        try {
            level.setBlock(floor, Blocks.STONE.defaultBlockState(), 3);
            player.setGameMode(net.minecraft.world.level.GameType.SURVIVAL);
            player.getInventory().clearContent();
            // Standing on the floor's level, half a block north of the heat, looking south and down at it.
            player.moveTo(heat.getX() + 0.5, heat.getY(), heat.getZ() - 0.5, 0F, 60F);
            ItemStack pan = new ItemStack(ModItems.FRYING_PAN.get());
            player.setItemInHand(InteractionHand.MAIN_HAND, pan);
            player.getInventory().add(new ItemStack(ModItems.RAW_GYOZA.get(), 6));

            level.setBlock(heat, Blocks.CAMPFIRE.defaultBlockState(), 3);
            boolean started = use(player, pan, heat);
            pan.getItem().finishUsingItem(pan, level, player);
            player.stopUsingItem();
            int gyoza = player.getInventory().countItem(ModItems.GYOZA.get()), raw = player.getInventory().countItem(ModItems.RAW_GYOZA.get());
            check.check("pan_fries_at_campfire", started && gyoza == 4 && raw == 2 && pan.getDamageValue() == 1,
                    "use started " + started + "; " + gyoza + " gyoza, " + raw + " raw, wear " + pan.getDamageValue() + " (expected 4, 2, 1)");

            level.setBlock(heat, Blocks.FURNACE.defaultBlockState().setValue(AbstractFurnaceBlock.LIT, true), 3);
            started = use(player, pan, heat);
            pan.getItem().finishUsingItem(pan, level, player);
            player.stopUsingItem();
            gyoza = player.getInventory().countItem(ModItems.GYOZA.get());
            raw = player.getInventory().countItem(ModItems.RAW_GYOZA.get());
            check.check("pan_fries_at_furnace", started && gyoza == 6 && raw == 0 && pan.getDamageValue() == 2,
                    "use started " + started + " (so the furnace is not opened); " + gyoza + " gyoza, " + raw + " raw, wear "
                            + pan.getDamageValue() + " (expected 6, 0, 2)");

            player.getInventory().add(new ItemStack(Items.BEEF, 2));
            level.setBlock(heat, Blocks.STONE.defaultBlockState(), 3);
            started = use(player, pan, heat);
            pan.getItem().finishUsingItem(pan, level, player);
            player.stopUsingItem();
            int steak = player.getInventory().countItem(Items.COOKED_BEEF);
            check.check("pan_needs_heat", !started && steak == 0 && pan.getDamageValue() == 2,
                    "over stone: use started " + started + ", " + steak + " cooked beef, wear " + pan.getDamageValue());

            level.setBlock(heat, Blocks.MAGMA_BLOCK.defaultBlockState(), 3);
            started = use(player, pan, heat);
            pan.getItem().finishUsingItem(pan, level, player);
            player.stopUsingItem();
            steak = player.getInventory().countItem(Items.COOKED_BEEF);
            check.check("pan_fries_any_campfire_food", started && steak == 2,
                    "over magma, with no gyoza left, two raw beef: use started " + started + ", " + steak + " cooked beef");
        } finally {
            player.getInventory().clearContent();
            level.setBlock(heat, before[1], 3);
            level.setBlock(floor, before[0], 3);
        }
    }

    /**
     * The pipe wrench's machinery use, by a fake player in survival: a piston turns from north to the next facing and,
     * sneaking, back again; a hopper is turned all the way round and never faces up; a repeater and a chain turn; an
     * extended piston and plain stone refuse; each turn wears the wrench one point, a refusal none.
     */
    private static void wrenching(MinecraftServer server, SorcererTownQa.Check check) {
        ServerLevel level = server.overworld();
        BlockPos spawn = level.getSharedSpawnPos();
        BlockPos at = new BlockPos(spawn.getX() + 3, 300, spawn.getZ());
        BlockState before = level.getBlockState(at), beforeFloor = level.getBlockState(at.below());
        var player = net.neoforged.neoforge.common.util.FakePlayerFactory.getMinecraft(level);
        try {
            // A floor, so a repeater has something to stand on.
            level.setBlock(at.below(), Blocks.STONE.defaultBlockState(), 3);
            player.setGameMode(net.minecraft.world.level.GameType.SURVIVAL);
            player.getInventory().clearContent();
            player.setShiftKeyDown(false);
            ItemStack wrench = new ItemStack(ModItems.PIPE_WRENCH.get());
            player.setItemInHand(InteractionHand.MAIN_HAND, wrench);
            var facing = net.minecraft.world.level.block.state.properties.BlockStateProperties.FACING;

            level.setBlock(at, Blocks.PISTON.defaultBlockState().setValue(facing, Direction.NORTH), 3);
            var forward = wrench(player, wrench, at);
            Direction once = level.getBlockState(at).getValue(facing);
            player.setShiftKeyDown(true);
            var backward = wrench(player, wrench, at);
            player.setShiftKeyDown(false);
            Direction twice = level.getBlockState(at).getValue(facing);
            check.check("wrench_turns_piston", forward.consumesAction() && once == Direction.EAST && backward.consumesAction()
                            && twice == Direction.NORTH && wrench.getDamageValue() == 2,
                    "north, turned to " + once + " (expected east, clockwise), turned back sneaking to " + twice + "; wear " + wrench.getDamageValue() + " (expected 2)");

            level.setBlock(at, Blocks.PISTON.defaultBlockState().setValue(facing, Direction.NORTH)
                    .setValue(net.minecraft.world.level.block.state.properties.BlockStateProperties.EXTENDED, true), 3);
            var refused = wrench(player, wrench, at);
            boolean still = level.getBlockState(at).getValue(facing) == Direction.NORTH;
            check.check("wrench_leaves_extended_piston", !refused.consumesAction() && still && wrench.getDamageValue() == 2,
                    "result " + refused + ", still north " + still + ", wear " + wrench.getDamageValue());

            var hopperFacing = net.minecraft.world.level.block.state.properties.BlockStateProperties.FACING_HOPPER;
            level.setBlock(at, Blocks.HOPPER.defaultBlockState(), 3);
            List<Direction> seen = new ArrayList<>();
            for (int n = 0; n < 5; n++) {
                wrench(player, wrench, at);
                seen.add(level.getBlockState(at).getValue(hopperFacing));
            }
            check.check("wrench_turns_hopper_never_up", !seen.contains(Direction.UP) && new java.util.HashSet<>(seen).size() == 5,
                    "facings in turn: " + seen);

            var horizontal = net.minecraft.world.level.block.state.properties.BlockStateProperties.HORIZONTAL_FACING;
            level.setBlock(at, Blocks.REPEATER.defaultBlockState().setValue(horizontal, Direction.NORTH), 3);
            wrench(player, wrench, at);
            BlockState repeater = level.getBlockState(at);
            check.check("wrench_turns_repeater", repeater.is(Blocks.REPEATER) && repeater.getValue(horizontal) == Direction.EAST,
                    "north, turned to " + repeater.getValue(horizontal) + " (expected east) (" + repeater.getBlock() + ")");

            var axis = net.minecraft.world.level.block.state.properties.BlockStateProperties.AXIS;
            level.setBlock(at, Blocks.CHAIN.defaultBlockState().setValue(axis, Direction.Axis.Y), 3);
            wrench(player, wrench, at);
            check.check("wrench_turns_chain", level.getBlockState(at).getValue(axis) != Direction.Axis.Y,
                    "upright, turned to " + level.getBlockState(at).getValue(axis));

            // In adventure mode the player may not build, so the wrench leaves the machine be.
            player.setGameMode(net.minecraft.world.level.GameType.ADVENTURE);
            level.setBlock(at, Blocks.PISTON.defaultBlockState().setValue(facing, Direction.NORTH), 3);
            int worn = wrench.getDamageValue();
            var adventure = wrench(player, wrench, at);
            player.setGameMode(net.minecraft.world.level.GameType.SURVIVAL);
            check.check("wrench_respects_adventure", adventure == net.minecraft.world.InteractionResult.PASS
                            && level.getBlockState(at).getValue(facing) == Direction.NORTH && wrench.getDamageValue() == worn,
                    "result " + adventure + ", facing " + level.getBlockState(at).getValue(facing) + ", wear unchanged " + (wrench.getDamageValue() == worn));

            level.setBlock(at, Blocks.STONE.defaultBlockState(), 3);
            int wear = wrench.getDamageValue();
            var stone = wrench(player, wrench, at);
            check.check("wrench_ignores_stone", stone == net.minecraft.world.InteractionResult.PASS && wrench.getDamageValue() == wear,
                    "result " + stone + " (the block's own use goes ahead), wear unchanged " + (wrench.getDamageValue() == wear));
        } finally {
            player.setShiftKeyDown(false);
            player.getInventory().clearContent();
            level.setBlock(at, before, 3);
            level.setBlock(at.below(), beforeFloor, 3);
        }
    }

    /**
     * The second knife: with the off hand empty the pair's hit gains {@link com.dorohedoro.hole.item.TwinKnivesItem#SECOND}
     * of itself; with a shield in the off hand it gains nothing; a lone combat knife never does.
     */
    private static void twinKnives(MinecraftServer server, SorcererTownQa.Check check) {
        ServerLevel level = server.overworld();
        var player = net.neoforged.neoforge.common.util.FakePlayerFactory.getMinecraft(level);
        try {
            player.getInventory().clearContent();
            ItemStack twins = new ItemStack(ModItems.TWIN_KNIVES.get(TieredItems.Grade.IRON).get());
            player.setItemInHand(InteractionHand.MAIN_HAND, twins);
            var source = level.damageSources().playerAttack(player);
            float bare = twins.getItem().getAttackDamageBonus(player, 4F, source);
            player.setItemInHand(InteractionHand.OFF_HAND, new ItemStack(Items.SHIELD));
            float shielded = twins.getItem().getAttackDamageBonus(player, 4F, source);
            player.setItemInHand(InteractionHand.OFF_HAND, ItemStack.EMPTY);
            ItemStack knife = new ItemStack(ModItems.COMBAT_KNIFE.get());
            player.setItemInHand(InteractionHand.MAIN_HAND, knife);
            float lone = knife.getItem().getAttackDamageBonus(player, 4F, source);
            check.check("twin_knives_second_knife", Math.abs(bare - 4F * com.dorohedoro.hole.item.TwinKnivesItem.SECOND) < 0.01
                            && shielded == 0F && lone == 0F,
                    "a hit of 4 gains " + bare + " with the off hand empty, " + shielded + " with a shield, a lone knife " + lone);
        } finally {
            player.getInventory().clearContent();
        }
    }

    /**
     * The smoke detector: a human carries no smoke, a sorcerer with smoke does and a spent one does not; with nobody
     * near it gives 0, an En goon five blocks off gives 10 and lights a lamp beside it, one sixteen blocks off gives 0.
     */
    private static void detector(MinecraftServer server, SorcererTownQa.Check check) {
        ServerLevel level = server.overworld();
        BlockPos spawn = level.getSharedSpawnPos();
        BlockPos at = new BlockPos(spawn.getX() - 6, 300, spawn.getZ() - 8), lamp = at.west();
        BlockState beforeAt = level.getBlockState(at), beforeLamp = level.getBlockState(lamp);
        var player = net.neoforged.neoforge.common.util.FakePlayerFactory.getMinecraft(level);
        var profile = player.getData(com.dorohedoro.hole.character.CharacterAttachments.PROFILE);
        var smoke = player.getData(com.dorohedoro.hole.magic.SmokeAttachments.STATE);
        com.dorohedoro.hole.entity.EnGoonEntity goon = null;
        try {
            player.setData(com.dorohedoro.hole.character.CharacterAttachments.PROFILE, com.dorohedoro.hole.character.CharacterProfile.UNSELECTED);
            boolean human = !SmokeDetectorBlock.carriesSmoke(player);
            player.setData(com.dorohedoro.hole.character.CharacterAttachments.PROFILE,
                    new com.dorohedoro.hole.character.CharacterProfile("sorcerer", "mushroom", "", "quiz", true, 1));
            player.setData(com.dorohedoro.hole.magic.SmokeAttachments.STATE, com.dorohedoro.hole.magic.SmokeState.EMPTY.withSmoke(50));
            boolean sorcerer = SmokeDetectorBlock.carriesSmoke(player);
            player.setData(com.dorohedoro.hole.magic.SmokeAttachments.STATE, com.dorohedoro.hole.magic.SmokeState.EMPTY.withSmoke(0));
            boolean spent = !SmokeDetectorBlock.carriesSmoke(player);
            check.check("detector_knows_who_carries_smoke", human && sorcerer && spent,
                    "a human " + !human + ", a sorcerer with 50 smoke " + sorcerer + ", a spent sorcerer " + !spent + " (expected false, true, false)");

            level.setBlock(at, com.dorohedoro.hole.registry.ModBlocks.SMOKE_DETECTOR.get().defaultBlockState(), 3);
            level.setBlock(lamp, Blocks.REDSTONE_LAMP.defaultBlockState(), 3);
            int none = SmokeDetectorBlock.update(level, at, level.getBlockState(at));
            goon = com.dorohedoro.hole.registry.ModEntities.EN_GOON.get().create(level);
            goon.setNoAi(true);
            goon.moveTo(at.getX() + 0.5, at.getY() + 0.5, at.getZ() + 5.5, 0F, 0F);
            level.addFreshEntity(goon);
            int near = SmokeDetectorBlock.update(level, at, level.getBlockState(at));
            boolean lit = level.getBlockState(lamp).getValue(net.minecraft.world.level.block.RedstoneLampBlock.LIT);
            int signal = level.getSignal(lamp.east(), Direction.WEST);
            goon.moveTo(at.getX() + 0.5, at.getY() + 0.5, at.getZ() + 16.5, 0F, 0F);
            int far = SmokeDetectorBlock.update(level, at, level.getBlockState(at));
            check.check("detector_signal_by_distance", none == 0 && near == 10 && signal == 10 && lit && far == 0,
                    "nobody " + none + ", an En goon 5 blocks off " + near + " (signal " + signal + ", lamp lit " + lit + "), 16 off " + far
                            + " (expected 0, 10, 0)");
            boolean curve = SmokeDetectorBlock.power(0) == 15 && SmokeDetectorBlock.power(14.9) == 1 && SmokeDetectorBlock.power(15) == 0;
            check.check("detector_range", curve, "15 beside it, 1 at 14.9 blocks, 0 at 15");
        } finally {
            if (goon != null) goon.discard();
            player.setData(com.dorohedoro.hole.character.CharacterAttachments.PROFILE, profile);
            player.setData(com.dorohedoro.hole.magic.SmokeAttachments.STATE, smoke);
            level.setBlock(lamp, beforeLamp, 3);
            level.setBlock(at, beforeAt, 3);
        }
    }

    /** The smoke still's three recipes; refined smoke gives its jar back when it seals a canister. */
    private static void still(MinecraftServer server, SorcererTownQa.Check check) {
        craft(server, "reagent_jar", ModItems.REAGENT_JAR.get(), check);
        craft(server, "smoke_refinery", com.dorohedoro.hole.registry.ModBlocks.SMOKE_REFINERY.get().asItem(), check);
        List<ItemStack> kept = craft(server, "smoke_canister", ModItems.SMOKE_CANISTER.get(), check);
        boolean jar = kept.size() == 1 && kept.get(0).is(ModItems.REAGENT_JAR.get());
        check.check("canister_recipe_gives_the_jar_back", jar, "the grid keeps " + kept + " (expected one reagent jar)");
    }

    /**
     * The smoke refinery by a fake player's hand: four residue over a lit campfire light it and start the batch (its
     * thirty seconds are forced here, not waited), a jar draws off the refined smoke; over stone it stays cold until a
     * campfire is lit beneath it; broken full, it gives the residue back.
     */
    private static void refinery(MinecraftServer server, SorcererTownQa.Check check) {
        ServerLevel level = server.overworld();
        BlockPos spawn = level.getSharedSpawnPos();
        BlockPos at = new BlockPos(spawn.getX() - 6, 300, spawn.getZ() - 12), below = at.below();
        BlockState beforeAt = level.getBlockState(at), beforeBelow = level.getBlockState(below);
        var player = net.neoforged.neoforge.common.util.FakePlayerFactory.getMinecraft(level);
        ItemStack beforeHand = player.getMainHandItem().copy();
        var block = com.dorohedoro.hole.registry.ModBlocks.SMOKE_REFINERY.get();
        var levelProp = com.dorohedoro.hole.machine.SmokeRefineryBlock.LEVEL;
        var lit = com.dorohedoro.hole.machine.SmokeRefineryBlock.LIT;
        try {
            level.setBlock(below, Blocks.CAMPFIRE.defaultBlockState(), 3);
            level.setBlock(at, block.defaultBlockState(), 3);
            player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ModItems.SMOKE_RESIDUE.get(), 5));
            for (int n = 0; n < 5; n++) useOn(player, at);
            BlockState full = level.getBlockState(at);
            boolean scheduled = level.getBlockTicks().hasScheduledTick(at, block);
            int kept = player.getMainHandItem().getCount();
            check.check("refinery_takes_four_residue", full.getValue(levelProp) == 4 && kept == 1 && full.getValue(lit) && scheduled,
                    "level " + full.getValue(levelProp) + ", residue left in hand " + kept + ", lit " + full.getValue(lit)
                            + ", batch started " + scheduled + " (expected 4, 1, true, true)");

            player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ModItems.REAGENT_JAR.get()));
            useOn(player, at);
            boolean early = player.getMainHandItem().is(ModItems.REAGENT_JAR.get());
            level.getBlockState(at).tick(level, at, level.random);
            BlockState ready = level.getBlockState(at);
            int comparator = ready.getAnalogOutputSignal(level, at);
            useOn(player, at);
            boolean drawn = player.getMainHandItem().is(ModItems.REFINED_SMOKE.get());
            int after = level.getBlockState(at).getValue(levelProp);
            check.check("refinery_refines_over_heat", early && ready.getValue(levelProp) == 5 && comparator == 5 && drawn && after == 0,
                    "a jar too soon kept " + early + "; after its time level " + ready.getValue(levelProp) + " (comparator " + comparator
                            + "); the jar drawn off " + player.getMainHandItem() + ", level " + after + " (expected true, 5, 5, refined_smoke, 0)");

            level.setBlock(below, Blocks.STONE.defaultBlockState(), 3);
            player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ModItems.SMOKE_RESIDUE.get(), 4));
            for (int n = 0; n < 4; n++) useOn(player, at);
            level.getBlockState(at).tick(level, at, level.random);
            BlockState cold = level.getBlockState(at);
            level.setBlock(below, Blocks.CAMPFIRE.defaultBlockState(), 3);
            boolean relit = level.getBlockState(at).getValue(lit);
            check.check("refinery_needs_heat", cold.getValue(levelProp) == 4 && !cold.getValue(lit) && relit,
                    "over stone: level " + cold.getValue(levelProp) + ", lit " + cold.getValue(lit) + "; a campfire lit beneath: lit "
                            + relit + " (expected 4, false, true)");

            level.destroyBlock(at, false);
            var drops = level.getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class, new net.minecraft.world.phys.AABB(at).inflate(1.5));
            int back = drops.stream().filter(e -> e.getItem().is(ModItems.SMOKE_RESIDUE.get())).mapToInt(e -> e.getItem().getCount()).sum();
            drops.forEach(net.minecraft.world.entity.Entity::discard);
            check.check("refinery_gives_back_residue", back == 4, "broken full, it dropped " + back + " smoke residue (expected 4)");
        } finally {
            player.setItemInHand(InteractionHand.MAIN_HAND, beforeHand);
            level.setBlock(at, beforeAt, 3);
            level.setBlock(below, beforeBelow, 3);
        }
    }

    /**
     * The smoke canister in a fake player's hand: a human cannot fill it; a healing sorcerer fills it four times at 25
     * smoke a charge and a fifth finds it full; another kind's canister refuses them; released, a charge heals, the next
     * waits for Mend Flesh's cooldown, and the last leaves an empty canister.
     */
    private static void canister(MinecraftServer server, SorcererTownQa.Check check) {
        ServerLevel level = server.overworld();
        var player = net.neoforged.neoforge.common.util.FakePlayerFactory.getMinecraft(level);
        var profileKey = com.dorohedoro.hole.character.CharacterAttachments.PROFILE;
        var smokeKey = com.dorohedoro.hole.magic.SmokeAttachments.STATE;
        var profile = player.getData(profileKey);
        var smoke = player.getData(smokeKey);
        ItemStack beforeHand = player.getMainHandItem().copy();
        float health = player.getHealth();
        Item healing = ModItems.smokeCanister(com.dorohedoro.hole.character.MagicType.HEALING);
        try {
            player.setData(profileKey, com.dorohedoro.hole.character.CharacterProfile.UNSELECTED);
            player.setShiftKeyDown(true);
            player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ModItems.SMOKE_CANISTER.get()));
            useItem(player);
            boolean human = player.getMainHandItem().is(ModItems.SMOKE_CANISTER.get());
            player.setData(profileKey, new com.dorohedoro.hole.character.CharacterProfile("sorcerer", "healing", "", "quiz", true, 1));
            player.setData(smokeKey, com.dorohedoro.hole.magic.SmokeState.EMPTY.withSmoke(100));
            for (int n = 0; n < 4; n++) useItem(player);
            ItemStack filled = player.getMainHandItem().copy();
            int left = com.dorohedoro.hole.magic.SmokeEngine.state(player).smoke();
            player.setData(smokeKey, com.dorohedoro.hole.magic.SmokeState.EMPTY.withSmoke(100));
            useItem(player);
            int fifth = com.dorohedoro.hole.item.SmokeCanisterItem.charges(player.getMainHandItem());
            int unspent = com.dorohedoro.hole.magic.SmokeEngine.state(player).smoke();
            check.check("canister_filled_by_its_sorcerer", human && filled.is(healing)
                            && com.dorohedoro.hole.item.SmokeCanisterItem.charges(filled) == 4 && left == 0 && fifth == 4 && unspent == 100,
                    "a human kept it empty " + human + "; four fills by a healing sorcerer make " + filled + " with "
                            + com.dorohedoro.hole.item.SmokeCanisterItem.charges(filled) + " charges, smoke 100 to " + left
                            + "; a fifth: " + fifth + " charges, smoke " + unspent + " (expected true, healing_smoke_canister, 4, 0, 4, 100)");

            player.setItemInHand(InteractionHand.MAIN_HAND, com.dorohedoro.hole.item.SmokeCanisterItem.filled(com.dorohedoro.hole.character.MagicType.MUSHROOM, 1));
            useItem(player);
            int other = com.dorohedoro.hole.item.SmokeCanisterItem.charges(player.getMainHandItem());
            int otherSmoke = com.dorohedoro.hole.magic.SmokeEngine.state(player).smoke();
            check.check("canister_keeps_its_kind", other == 1 && otherSmoke == 100,
                    "a healing sorcerer at a mushroom canister: " + other + " charge, smoke " + otherSmoke + " (expected 1, 100)");

            player.setShiftKeyDown(false);
            player.setItemInHand(InteractionHand.MAIN_HAND, com.dorohedoro.hole.item.SmokeCanisterItem.filled(com.dorohedoro.hole.character.MagicType.HEALING, 2));
            player.setHealth(6F);
            useItem(player);
            float healed = player.getHealth();
            int one = com.dorohedoro.hole.item.SmokeCanisterItem.charges(player.getMainHandItem());
            boolean waits = player.getCooldowns().isOnCooldown(healing);
            useItem(player);
            int stillOne = com.dorohedoro.hole.item.SmokeCanisterItem.charges(player.getMainHandItem());
            player.getCooldowns().removeCooldown(healing);
            useItem(player);
            boolean empty = player.getMainHandItem().is(ModItems.SMOKE_CANISTER.get());
            check.check("canister_releases_its_charges", healed > 6F && one == 1 && waits && stillOne == 1 && empty,
                    "health 6 to " + healed + ", charges 2 to " + one + ", cooling down " + waits + ", a second at once leaves " + stillOne
                            + ", the last leaves " + player.getMainHandItem() + " (expected more than 6, 1, true, 1, smoke_canister)");
            var bar = (com.dorohedoro.hole.item.SmokeCanisterItem) healing;
            int fullBar = bar.getBarWidth(com.dorohedoro.hole.item.SmokeCanisterItem.filled(com.dorohedoro.hole.character.MagicType.HEALING, 4));
            int oneBar = bar.getBarWidth(com.dorohedoro.hole.item.SmokeCanisterItem.filled(com.dorohedoro.hole.character.MagicType.HEALING, 1));
            check.check("canister_bar", fullBar == 13 && oneBar == 3, "four charges " + fullBar + " wide, one " + oneBar + " (expected 13, 3)");
        } finally {
            player.setShiftKeyDown(false);
            player.getCooldowns().removeCooldown(healing);
            player.setHealth(health);
            player.setItemInHand(InteractionHand.MAIN_HAND, beforeHand);
            player.setData(profileKey, profile);
            player.setData(smokeKey, smoke);
        }
    }

    /**
     * The mushroom stew special: crafted from vanilla's stew and rock salt, and eaten by a hungry fake player, which
     * fills two more hunger than mushroom stew, gives eight seconds of Regeneration and hands the bowl back.
     */
    private static void stew(MinecraftServer server, SorcererTownQa.Check check) {
        craft(server, "mushroom_stew_special", ModItems.MUSHROOM_STEW_SPECIAL.get(), check);
        ServerLevel level = server.overworld();
        var player = net.neoforged.neoforge.common.util.FakePlayerFactory.getMinecraft(level);
        var food = player.getFoodData();
        int foodBefore = food.getFoodLevel();
        float saturationBefore = food.getSaturationLevel();
        try {
            food.setFoodLevel(4);
            food.setSaturation(0F);
            player.removeEffect(net.minecraft.world.effect.MobEffects.REGENERATION);
            ItemStack stew = new ItemStack(ModItems.MUSHROOM_STEW_SPECIAL.get());
            ItemStack left = stew.finishUsingItem(level, player);
            var regen = player.getEffect(net.minecraft.world.effect.MobEffects.REGENERATION);
            int ticks = regen == null ? 0 : regen.getDuration();
            int amp = regen == null ? -1 : regen.getAmplifier();
            boolean ok = food.getFoodLevel() == 12 && Math.abs(food.getSaturationLevel() - 9.6F) < 0.01F
                    && ticks == 160 && amp == 0 && left.is(net.minecraft.world.item.Items.BOWL)
                    && ModItems.MUSHROOM_STEW_SPECIAL.get().getDefaultMaxStackSize() == 1;
            check.check("stew_special_eaten", ok, "hunger 4 to " + food.getFoodLevel() + ", saturation 0 to " + food.getSaturationLevel()
                    + ", Regeneration " + (amp + 1) + " for " + ticks + " ticks, left " + left + ", stacks to "
                    + ModItems.MUSHROOM_STEW_SPECIAL.get().getDefaultMaxStackSize() + " (expected 12, 9.6, 1, 160, a bowl, 1)");
        } finally {
            player.removeEffect(net.minecraft.world.effect.MobEffects.REGENERATION);
            food.setFoodLevel(foodBefore);
            food.setSaturation(saturationBefore);
        }
    }

    /**
     * The home-made masks: the blank and the bench crafted at a table, the blank dyed there as leather is; at a real
     * bench, through its own menu, the dyed blank made into a heart mask and a mushroom mask that keep its dye and use
     * up what went in; a crafting table makes neither, and the bench makes nothing else, not even what the recipe book
     * lays out in it; worn as a helmet with a leather cap's protection, outside the magic system's mask tags.
     */
    private static void masks(MinecraftServer server, SorcererTownQa.Check check) {
        Item blankItem = com.dorohedoro.hole.mask.HomeMadeMasks.MASK_BLANK.get();
        Item heartItem = com.dorohedoro.hole.mask.HomeMadeMasks.HEART_MASK.get();
        Item mushroomItem = com.dorohedoro.hole.mask.HomeMadeMasks.MUSHROOM_MASK.get();
        craft(server, "mask_blank", blankItem, check);
        craft(server, "mask_bench", com.dorohedoro.hole.registry.ModBlocks.MASK_BENCH.get().asItem(), check);

        ServerLevel level = server.overworld();
        List<ItemStack> dyeGrid = new ArrayList<>();
        for (int n = 0; n < 9; n++) dyeGrid.add(ItemStack.EMPTY);
        dyeGrid.set(0, new ItemStack(blankItem));
        dyeGrid.set(1, new ItemStack(Items.BLUE_DYE));
        CraftingInput dyeing = CraftingInput.of(3, 3, dyeGrid);
        ItemStack dyed = server.getRecipeManager().getRecipeFor(RecipeType.CRAFTING, dyeing, level)
                .map(h -> h.value().assemble(dyeing, level.registryAccess())).orElse(ItemStack.EMPTY);
        var color = dyed.get(DataComponents.DYED_COLOR);
        check.check("mask_blank_dyed_like_leather", dyed.is(blankItem) && color != null,
                "a blank and blue dye in a crafting table make " + dyed + " colored " + (color == null ? "none" : Integer.toHexString(color.rgb()))
                        + " (expected a mask blank with a dye color)");

        BlockPos spawn = level.getSharedSpawnPos();
        BlockPos at = new BlockPos(spawn.getX() - 9, 300, spawn.getZ() - 12);
        BlockState before = level.getBlockState(at);
        var player = net.neoforged.neoforge.common.util.FakePlayerFactory.getMinecraft(level);
        try {
            level.setBlock(at, com.dorohedoro.hole.registry.ModBlocks.MASK_BENCH.get().defaultBlockState(), 3);
            var menu = new com.dorohedoro.hole.mask.MaskBenchMenu(0, player.getInventory(),
                    net.minecraft.world.inventory.ContainerLevelAccess.create(level, at));
            String[] results = new String[2];
            boolean[] ok = new boolean[2];
            Item[][] inputs = {{Items.RED_DYE, Items.IRON_INGOT}, {Items.RED_MUSHROOM, Items.BROWN_MUSHROOM, Items.WHITE_DYE}};
            Item[] made = {heartItem, mushroomItem};
            for (int r = 0; r < 2; r++) {
                menu.getSlot(1).set(dyed.copy());
                for (int n = 0; n < inputs[r].length; n++) menu.getSlot(2 + n).set(new ItemStack(inputs[r][n]));
                ItemStack shown = menu.getSlot(0).getItem().copy();
                menu.clicked(0, 0, net.minecraft.world.inventory.ClickType.PICKUP, player);
                ItemStack taken = menu.getCarried().copy();
                menu.setCarried(ItemStack.EMPTY);
                boolean emptied = true;
                for (int n = 1; n <= 9; n++) emptied &= menu.getSlot(n).getItem().isEmpty();
                var keptColor = taken.get(DataComponents.DYED_COLOR);
                ok[r] = shown.is(made[r]) && taken.is(made[r]) && keptColor != null && keptColor.rgb() == color.rgb() && emptied;
                results[r] = "shows " + shown + ", takes " + taken + " colored " + (keptColor == null ? "none" : Integer.toHexString(keptColor.rgb()))
                        + ", grid emptied " + emptied;
            }
            check.check("mask_bench_makes_a_heart_mask", ok[0], results[0] + " (expected a heart mask keeping the blank's dye, the grid used up)");
            check.check("mask_bench_makes_a_mushroom_mask", ok[1], results[1] + " (expected a mushroom mask keeping the blank's dye, the grid used up)");

            // Only at the bench, and only masks there.
            List<ItemStack> heartGrid = new ArrayList<>();
            for (int n = 0; n < 9; n++) heartGrid.add(ItemStack.EMPTY);
            heartGrid.set(0, new ItemStack(blankItem));
            heartGrid.set(1, new ItemStack(Items.RED_DYE));
            heartGrid.set(2, new ItemStack(Items.IRON_INGOT));
            boolean tableMakesIt = server.getRecipeManager().getRecipeFor(RecipeType.CRAFTING, CraftingInput.of(3, 3, heartGrid), level).isPresent();
            for (int n : new int[]{1, 2, 4, 5}) menu.getSlot(n).set(new ItemStack(Items.OAK_PLANKS));
            ItemStack planks = menu.getSlot(0).getItem().copy();
            for (int n = 1; n <= 9; n++) menu.getSlot(n).set(ItemStack.EMPTY);
            var tableRecipe = server.getRecipeManager().byKey(ResourceLocation.withDefaultNamespace("crafting_table"));
            ItemStack placed = ItemStack.EMPTY;
            if (tableRecipe.isPresent()) {
                menu.beginPlacingRecipe();
                for (int n : new int[]{1, 2, 4, 5}) menu.getSlot(n).set(new ItemStack(Items.OAK_PLANKS));
                @SuppressWarnings("unchecked")
                var holder = (net.minecraft.world.item.crafting.RecipeHolder<net.minecraft.world.item.crafting.CraftingRecipe>) (Object) tableRecipe.get();
                menu.finishPlacingRecipe(holder);
                placed = menu.getSlot(0).getItem().copy();
                for (int n = 1; n <= 9; n++) menu.getSlot(n).set(ItemStack.EMPTY);
            }
            check.check("mask_bench_makes_only_masks", !tableMakesIt && planks.isEmpty() && placed.isEmpty() && tableRecipe.isPresent(),
                    "a crafting table makes a heart mask " + tableMakesIt + "; four planks at the bench make " + planks
                            + "; laid out by the recipe book, " + placed + " (expected false, nothing, nothing)");
        } finally {
            level.setBlock(at, before, 3);
        }

        ItemStack worn = new ItemStack(heartItem);
        var tagStore = net.minecraft.tags.TagKey.create(net.minecraft.core.registries.Registries.ITEM, ResourceLocation.fromNamespaceAndPath(Dorohedoro.MOD_ID, "magic_masks/store"));
        var tagDevil = net.minecraft.tags.TagKey.create(net.minecraft.core.registries.Registries.ITEM, ResourceLocation.fromNamespaceAndPath(Dorohedoro.MOD_ID, "magic_masks/devil"));
        boolean helmet = true, outsideTags = true, dyeable = true;
        StringBuilder worn2 = new StringBuilder();
        for (var mask : com.dorohedoro.hole.mask.HomeMadeMasks.MASKS) {
            ItemStack stack = new ItemStack(mask.get());
            var armor = (net.minecraft.world.item.ArmorItem) mask.get();
            helmet &= armor.getEquipmentSlot() == net.minecraft.world.entity.EquipmentSlot.HEAD && armor.getDefense() == 1
                    && stack.getMaxDamage() == new ItemStack(Items.LEATHER_HELMET).getMaxDamage();
            outsideTags &= !stack.is(tagStore) && !stack.is(tagDevil);
            dyeable &= stack.is(net.minecraft.tags.ItemTags.DYEABLE);
            worn2.append(mask.getId().getPath()).append(' ').append(armor.getEquipmentSlot()).append(' ').append(armor.getDefense())
                    .append('/').append(stack.getMaxDamage()).append("; ");
        }
        check.check("masks_worn_as_leather_caps", helmet && outsideTags && dyeable && worn.is(heartItem),
                worn2 + "outside the magic mask tags " + outsideTags + ", dyeable " + dyeable
                        + " (expected each a helmet of 1 armor and a leather cap's durability, outside both tags, dyeable)");
    }

    /** A fake player's hand used on the top of a block, as the server takes a click. */
    private static void useOn(net.minecraft.server.level.ServerPlayer player, BlockPos at) {
        var hit = new BlockHitResult(Vec3.atCenterOf(at).add(0, 0.4, 0), Direction.UP, at, false);
        player.gameMode.useItemOn(player, player.level(), player.getMainHandItem(), InteractionHand.MAIN_HAND, hit);
    }

    /** A fake player's held item used in the air. */
    private static void useItem(net.minecraft.server.level.ServerPlayer player) {
        player.getMainHandItem().getItem().use(player.level(), player, InteractionHand.MAIN_HAND);
    }

    private static net.minecraft.world.InteractionResult wrench(net.minecraft.server.level.ServerPlayer player, ItemStack wrench, BlockPos at) {
        var hit = new BlockHitResult(Vec3.atCenterOf(at), Direction.UP, at, false);
        return wrench.getItem().onItemUseFirst(wrench, new UseOnContext(player, InteractionHand.MAIN_HAND, hit));
    }

    private static boolean use(net.minecraft.server.level.ServerPlayer player, ItemStack pan, BlockPos heat) {
        var hit = new BlockHitResult(Vec3.atCenterOf(heat), Direction.UP, heat, false);
        var result = pan.getItem().onItemUseFirst(pan, new UseOnContext(player, InteractionHand.MAIN_HAND, hit));
        return result == net.minecraft.world.InteractionResult.CONSUME && player.isUsingItem();
    }

    private static String describe(List<ItemStack> grid) {
        StringBuilder out = new StringBuilder("[");
        for (int n = 0; n < 9; n++) {
            if (n > 0) out.append(n % 3 == 0 ? " / " : ", ");
            out.append(grid.get(n).isEmpty() ? "-" : BuiltInRegistries.ITEM.getKey(grid.get(n).getItem()).getPath());
        }
        return out.append(']').toString();
    }
}
