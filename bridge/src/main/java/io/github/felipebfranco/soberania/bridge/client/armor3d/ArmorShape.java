package io.github.felipebfranco.soberania.bridge.client.armor3d;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.util.Mth;

import java.io.IOException;
import java.io.InputStreamReader;
import java.io.Reader;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * The shape of one piece of armor, as {@code tools/metais3d} writes it: boxes tied to the game's own limbs, some of them with a movement.
 *
 * @param root   the limbs, by the game's own names, with the parts inside
 * @param pieces the parts, in the order they were written: whoever holds another comes first
 */
record ArmorShape(ModelPart root, List<Piece> pieces) {
    static final List<String> LIMBS = List.of("head", "body", "right_arm", "left_arm", "right_leg", "left_leg");
    private static final Map<String, JsonObject> FILES = new HashMap<>();

    enum Move { NONE, COSTAS, OMBRO, SAIA, BRILHO, ORBITA, FRENTE, CAUDA, HALO, MANTO, ASA }

    /**
     * One part.
     *
     * @param inside the one that holds it, or null
     * @param light  only the boxes that shine, over their own place in the lower half of the texture, or null
     * @param side   1 on the left of the body, -1 on the right, 0 in the middle
     */
    record Piece(String limb, ModelPart part, PartPose rest, Piece inside, ModelPart light, Move move, int index, float phase, int side) {}

    static ArmorShape of(String metal, String slot) {
        JsonObject file = FILES.computeIfAbsent(metal, ArmorShape::read);
        MeshDefinition mesh = new MeshDefinition(), lights = new MeshDefinition();
        for (String limb : LIMBS) mesh.getRoot().addOrReplaceChild(limb, CubeListBuilder.create(), PartPose.ZERO);
        mesh.getRoot().addOrReplaceChild("hat", CubeListBuilder.create(), PartPose.ZERO);
        JsonArray size = file.getAsJsonArray("texture");
        int width = size.get(0).getAsInt(), height = size.get(1).getAsInt();
        List<JsonObject> written = new ArrayList<>();
        Map<String, PartDefinition> holders = new HashMap<>();
        for (JsonElement element : file.getAsJsonArray("parts")) {
            JsonObject part = element.getAsJsonObject();
            if (!part.get("slot").getAsString().equals(slot)) continue;
            written.add(part);
            String limb = part.get("limb").getAsString(), key = key(part);
            PartDefinition holder = part.has("parent") ? holders.get(limb + "/" + part.get("parent").getAsString()) : mesh.getRoot().getChild(limb);
            holders.put(key, holder.addOrReplaceChild(part.get("name").getAsString(), cubes(part, 0, false), pose(part)));
            lights.getRoot().addOrReplaceChild(key, cubes(part, height / 2, true), PartPose.ZERO);
        }
        ModelPart root = LayerDefinition.create(mesh, width, height).bakeRoot(), glow = LayerDefinition.create(lights, width, height).bakeRoot();
        Map<String, Piece> pieces = new HashMap<>();
        List<Piece> all = new ArrayList<>();
        for (JsonObject part : written) {
            String limb = part.get("limb").getAsString(), name = part.get("name").getAsString();
            Piece inside = part.has("parent") ? pieces.get(limb + "/" + part.get("parent").getAsString()) : null;
            ModelPart own = (inside == null ? root.getChild(limb) : inside.part).getChild(name), light = glow.getChild(key(part));
            Move move = part.has("move") ? Move.valueOf(part.get("move").getAsString().toUpperCase(java.util.Locale.ROOT)) : Move.NONE;
            Piece piece = new Piece(limb, own, own.storePose(), inside, light.isEmpty() ? null : light, move,
                part.has("index") ? part.get("index").getAsInt() : 0, part.has("phase") ? part.get("phase").getAsFloat() : 0, limb.startsWith("left") ? 1 : limb.startsWith("right") ? -1 : 0);
            pieces.put(key(part), piece);
            all.add(piece);
        }
        return new ArmorShape(root, List.copyOf(all));
    }

    private static String key(JsonObject part) {
        return part.get("limb").getAsString() + "/" + part.get("name").getAsString();
    }

    private static CubeListBuilder cubes(JsonObject part, int down, boolean onlyLit) {
        CubeListBuilder cubes = CubeListBuilder.create();
        for (JsonElement element : part.getAsJsonArray("boxes")) {
            JsonObject box = element.getAsJsonObject();
            if (onlyLit && !box.has("glow")) continue;
            JsonArray corner = box.getAsJsonArray("uv");
            float[] from = floats(box, "from"), size = floats(box, "size");
            cubes.texOffs(corner.get(0).getAsInt(), corner.get(1).getAsInt() + down).mirror(box.has("mirror"))
                .addBox(from[0], from[1], from[2], size[0], size[1], size[2], new CubeDeformation(box.get("grow").getAsFloat()));
        }
        return cubes;
    }

    private static PartPose pose(JsonObject part) {
        float[] pivot = floats(part, "pivot"), turn = floats(part, "rotation");
        return PartPose.offsetAndRotation(pivot[0], pivot[1], pivot[2], turn[0] * Mth.DEG_TO_RAD, turn[1] * Mth.DEG_TO_RAD, turn[2] * Mth.DEG_TO_RAD);
    }

    private static float[] floats(JsonObject object, String key) {
        JsonArray array = object.getAsJsonArray(key);
        return new float[]{array.get(0).getAsFloat(), array.get(1).getAsFloat(), array.get(2).getAsFloat()};
    }

    private static JsonObject read(String metal) {
        String file = "/assets/soberania_bridge/models/armor/" + metal + ".json";
        try (Reader reader = new InputStreamReader(Objects.requireNonNull(ArmorShape.class.getResourceAsStream(file), file), StandardCharsets.UTF_8)) {
            return JsonParser.parseReader(reader).getAsJsonObject();
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }
}
