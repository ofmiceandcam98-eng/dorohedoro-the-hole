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
 * at the smithing table's recipe, each tier's numbers against vanilla's climb, the hatchets' chopping, and the frying
 * pan's frying by a fake player looking at a real campfire, furnace and stone. Set {@code DOROHEDORO_QA_ITEMS=false} to
 * skip.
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
            var holder = server.getRecipeManager().byKey(ResourceLocation.fromNamespaceAndPath(Dorohedoro.MOD_ID, id));
            if (holder.isEmpty()) {
                check.check("recipe_" + id, false, "no recipe " + id);
                continue;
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
            var made = server.getRecipeManager().getRecipeFor(RecipeType.CRAFTING, input, level)
                    .map(h -> h.value().assemble(input, level.registryAccess())).orElse(ItemStack.EMPTY);
            check.check("recipe_" + id, made.is(item), "a table laid out " + describe(grid) + " makes " + made);
        }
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
