package com.dorohedoro.hole.client.ui;

import com.dorohedoro.hole.Dorohedoro;
import com.dorohedoro.hole.magic.SmokeSkill;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.resources.ResourceLocation;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;

/**
 * Original 24px nearest-neighbor technique PNGs. Purely client-side rendering.
 *
 * <p>A technique without its own icon yet (the canon families added on 2026-12-19, whose art waits for the owner)
 * borrows the icon of its kin family's technique in the same place, so the Ledger never draws a missing texture.
 */
public final class SmokeSkillIcon {
    private static final EnumMap<SmokeSkill, ResourceLocation> ICONS = new EnumMap<>(SmokeSkill.class);
    private SmokeSkillIcon() {}

    private static ResourceLocation own(SmokeSkill skill) {
        return ResourceLocation.fromNamespaceAndPath(Dorohedoro.MOD_ID, "textures/gui/techniques/" + skill.id() + ".png");
    }

    private static ResourceLocation resolve(SmokeSkill skill) {
        ResourceLocation path = own(skill);
        if (Minecraft.getInstance().getResourceManager().getResource(path).isPresent()) return path;
        List<SmokeSkill> family = new ArrayList<>(), kin = new ArrayList<>();
        for (SmokeSkill candidate : SmokeSkill.values()) {
            if (candidate.magic() == skill.magic()) family.add(candidate);
            if (candidate.magic() == skill.magic().kin()) kin.add(candidate);
        }
        if (kin.isEmpty()) return path;
        return own(kin.get(family.indexOf(skill) % kin.size()));
    }

    public static void draw(GuiGraphics graphics, SmokeSkill skill, int x, int y, int size) {
        if (skill == null) return;
        graphics.blit(ICONS.computeIfAbsent(skill, SmokeSkillIcon::resolve), x, y, size, size, 0f, 0f, 24, 24, 24, 24);
    }
}
