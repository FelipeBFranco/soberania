package io.github.felipebfranco.soberania.bridge.shadow;

import io.github.manasmods.manascore.skill.api.ManasSkillInstance;
import io.github.manasmods.tensura.ability.skill.Skill;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;

/** The unique skill Shadow Tamer. Crouching opens the legion, as Gluttony opens its stomach; standing, the key does what the mode says. */
public final class ShadowTamerSkill extends Skill {
    static final int SUMMON_ALL = 0, SUMMON_CHOSEN = 1, RECALL = 2;
    private static final int MODES = 3;
    private static final ResourceLocation ICON = ResourceLocation.fromNamespaceAndPath("soberania", "textures/skill/unique/domador_das_sombras.png");

    public ShadowTamerSkill() {
        super(SkillType.UNIQUE);
    }

    @Override
    public ResourceLocation getSkillIcon() {
        return ICON;
    }

    @Override
    public int getModes(ManasSkillInstance instance) {
        return MODES;
    }

    @Override
    public int nextMode(LivingEntity entity, ManasSkillInstance instance, int mode, boolean reverse) {
        return Math.floorMod(mode + (reverse ? -1 : 1), MODES);
    }

    @Override
    public String getModeId(ManasSkillInstance instance, int mode) {
        return switch (mode) {
            case SUMMON_ALL -> "domador_das_sombras.invocar_todas";
            case SUMMON_CHOSEN -> "domador_das_sombras.invocar_escolhida";
            case RECALL -> "domador_das_sombras.recolher";
            default -> super.getModeId(instance, mode);
        };
    }

    @Override
    public void onPressed(ManasSkillInstance instance, LivingEntity entity, int keyNumber, int mode) {
        if (!(entity instanceof ServerPlayer player)) return;
        if (player.isShiftKeyDown()) {
            Legions.open(player);
            return;
        }
        switch (mode) {
            case SUMMON_ALL -> Legions.summonAll(player);
            case SUMMON_CHOSEN -> Legions.summonChosen(player);
            case RECALL -> Legions.recallAll(player);
            default -> { }
        }
    }

    @Override
    public void onForgetSkill(ManasSkillInstance instance, LivingEntity entity) {
        super.onForgetSkill(instance, entity);
        if (entity instanceof ServerPlayer player) Legions.dismiss(player);
    }
}
