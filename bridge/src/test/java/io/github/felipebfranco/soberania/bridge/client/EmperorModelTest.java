package io.github.felipebfranco.soberania.bridge.client;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.serialization.JsonOps;
import io.github.felipebfranco.soberania.bridge.npc.NpcDefinition;
import net.minecraft.SharedConstants;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.server.Bootstrap;
import net.neoforged.fml.loading.LoadingModList;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;

/** The emperor's file is one the game can build, wears a skin of either width, and his NPC asks for it. No game running. */
public final class EmperorModelTest {
    private static int checks;

    /** @param args the emperor's NPC file */
    public static void main(String[] args) throws Exception {
        LoadingModList.of(List.of(), List.of(), List.of(), List.of(), Map.of());
        SharedConstants.tryDetectVersion();
        Bootstrap.bootStrap();

        ModelPart armour = EmperorModel.armour().bakeRoot();
        check(armour.hasChild("corpo") && armour.getChild("cabeca").hasChild("diadema"), "the diadem follows the head");
        check(armour.getChild("pulso").hasChild("nucleo_da_arma"), "the core of the weapon beats on its own");
        check(width(EmperorModel.person(false).bakeRoot().getChild("antebraco_d")) == 4, "wide arm");
        check(width(EmperorModel.person(true).bakeRoot().getChild("antebraco_d")) == 3, "slim arm");
        check(width(EmperorModel.person(true).bakeRoot().getChild("coxa_d")) == 4, "legs are the same on both");

        JsonObject file = JsonParser.parseString(new String(EmperorModel.class.getResourceAsStream("/assets/soberania_bridge/models/entity/imperador.json").readAllBytes(), "UTF-8")).getAsJsonObject();
        JsonArray size = file.getAsJsonArray("texture");
        for (JsonElement part : file.getAsJsonArray("parts")) {
            for (String list : List.of("boxes", "skin")) {
                boolean skin = list.equals("skin");
                for (JsonElement element : part.getAsJsonObject().getAsJsonArray(list)) {
                    JsonObject box = element.getAsJsonObject();
                    JsonArray uv = box.getAsJsonArray("uv"), sides = box.getAsJsonArray("size");
                    float w = sides.get(0).getAsFloat(), h = sides.get(1).getAsFloat(), d = sides.get(2).getAsFloat();
                    check(uv.get(0).getAsInt() + 2 * (w + d) <= (skin ? 64 : size.get(0).getAsInt()), "wider than the texture: " + box);
                    check(uv.get(1).getAsInt() + h + d <= (skin ? 64 : size.get(1).getAsInt()), "taller than the texture: " + box);
                }
            }
        }

        wheelNeverStopsNorJumps();
        NpcDefinition emperor = NpcDefinition.CODEC.parse(JsonOps.INSTANCE, JsonParser.parseString(Files.readString(Path.of(args[0])))).getOrThrow();
        check(emperor.pose() == NpcDefinition.Posture.ENTHRONED, "he sits");
        check(emperor.hand().isEmpty(), "empty hands");
        check(emperor.player().isPresent(), "he wears a player's skin");
        System.out.println("Imperador: " + checks + " verificações, todas certas.");
    }

    /** Frame by frame, over the end of a round and with a clock that has been running for weeks. */
    private static void wheelNeverStopsNorJumps() {
        boolean forward = true, smooth = true;
        float most = 0;
        for (int start : new int[]{0, WheelIdle.ROUND * 50_000}) {
            float before = WheelIdle.angle(start, 0), glowBefore = WheelIdle.glow(start, 0);
            for (int frame = 1; frame <= WheelIdle.ROUND * 8 + 80; frame++) {
                int tick = start + frame / 8;
                float angle = WheelIdle.angle(tick, frame % 8 / 8F), glow = WheelIdle.glow(tick, frame % 8 / 8F);
                float moved = net.minecraft.util.Mth.wrapDegrees(angle - before);
                forward &= moved > 0;
                smooth &= moved < 0.4F && Math.abs(glow - glowBefore) < 0.02F;
                most = Math.max(most, glow);
                before = angle;
                glowBefore = glow;
            }
        }
        check(forward, "the wheel never stops nor turns back");
        check(smooth, "the wheel never jumps");
        check(most > 0.2F && most < 0.5F, "a faint glow, not " + most);
    }

    private static float width(ModelPart part) {
        ModelPart.Cube cube = part.getRandomCube(net.minecraft.util.RandomSource.create());
        return cube.maxX - cube.minX;
    }

    private static void check(boolean ok, String what) {
        checks++;
        if (!ok) throw new AssertionError(what);
    }
}
