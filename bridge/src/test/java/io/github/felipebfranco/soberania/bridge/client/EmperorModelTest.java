package io.github.felipebfranco.soberania.bridge.client;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.serialization.JsonOps;
import io.github.felipebfranco.soberania.bridge.npc.NpcDefinition;
import io.github.felipebfranco.soberania.bridge.npc.SoberaniaNpc;
import net.minecraft.SharedConstants;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtAccounter;
import net.minecraft.nbt.NbtIo;
import net.minecraft.nbt.Tag;
import net.minecraft.server.Bootstrap;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.AABB;
import net.neoforged.fml.loading.LoadingModList;
import org.joml.Vector3f;

import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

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
        check(armour.getChild(EmperorModel.CORE).hasChild("nucleo"), "the core of the weapon beats on its own");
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
        Scepter scepter = Scepter.of(file.getAsJsonObject("scepter"));
        scepterNeverJumps(scepter);
        scepterTouchesNothing(scepter, armour);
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
                float moved = Mth.wrapDegrees(angle - before);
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

    /** Every corner of the weapon, frame by frame, across the end of each period and with a clock that has been running for weeks. */
    private static void scepterNeverJumps(Scepter scepter) {
        ModelPart root = EmperorModel.armour().bakeRoot();
        float most = 0, flash = 0;
        int[] periods = {scepter.bob().period(), scepter.tilt().period(), scepter.spin(), scepter.shards(), scepter.shardBob().period(), scepter.halo(), scepter.beat()};
        for (int period : periods) {
            for (int start : new int[]{0, period, period * (20_000_000 / period)}) {
                List<Vector3f> before = null;
                float glowBefore = scepter.glow(start - 4, 0);
                for (int frame = 0; frame <= 8 * 8; frame++) {
                    int tick = start - 4 + frame / 8;
                    List<Vector3f> now = weapon(scepter, root, tick, frame % 8 / 8F);
                    for (int i = 0; before != null && i < now.size(); i++) most = Math.max(most, now.get(i).distance(before.get(i)));
                    flash = Math.max(flash, Math.abs(scepter.glow(tick, frame % 8 / 8F) - glowBefore));
                    glowBefore = scepter.glow(tick, frame % 8 / 8F);
                    before = now;
                }
            }
        }
        check(most > 0.005F && most < 0.08F, "the weapon moves slowly and never jumps: " + most + " pixels in a frame");
        check(flash < 0.01F, "its light never flashes: " + flash);
    }

    /**
     * Against the blocks of the real throne room, each taken as a full cube, and the emperor himself with his seat and wheel. The periods only
     * meet again after days, so instead of following the clock this tries every combination of sway, turn and orbit, with the bob and
     * the shards at both ends.
     */
    private static void scepterTouchesNothing(Scepter still, ModelPart armour) throws Exception {
        float swayRadius = still.tilt().reach() * Mth.DEG_TO_RAD;
        ModelPart weapon = armour.getChild(EmperorModel.WEAPON), core = armour.getChild(EmperorModel.CORE);
        ModelPart shards = weapon.getChild(EmperorModel.SHARDS), halo = weapon.getChild(EmperorModel.HALO);

        AABB emperor = null;
        ModelPart head = armour.getChild("cabeca");
        for (ModelPart part : List.of(armour.getChild("corpo"), head, EmperorModel.person(false).bakeRoot())) emperor = around(emperor, corners(part, new PoseStack()));
        PoseStack above = new PoseStack();
        // As far as the head follows someone, both ways, and the wheel at any height of its own bob.
        for (int age = 0; age < 400; age += 5) {
            above.pushPose();
            DharmaWheelLayer.hover(above, head, age);
            emperor = around(emperor, corners(DharmaWheelModel.createLayer().bakeRoot(), above));
            above.popPose();
        }

        Room room = Room.read();
        AABB seen = SoberaniaNpc.seen(new AABB(-0.95, 0, -0.95, 0.95, 3.8, 0.95));
        AABB whole = null;
        double gap = Double.MAX_VALUE;
        for (int sway = 0; sway < 24; sway++) {
            for (int spin = 0; spin < 72; spin++) {
                for (int orbit = 0; orbit < 18; orbit++) {
                    for (int end = -1; end <= 1; end += 2) {
                        float angle = Mth.TWO_PI * sway / 24;
                        weapon.setPos(still.x(), still.y() + end * still.bob().reach(), still.z());
                        weapon.setRotation(swayRadius * Mth.sin(angle), Mth.TWO_PI * spin / 72, swayRadius * Mth.cos(angle));
                        // Four shards and eight ring pieces: a quarter turn repeats.
                        shards.setPos(0, end * still.shardBob().reach(), 0);
                        shards.setRotation(0, Mth.HALF_PI * orbit / 18, 0);
                        halo.setRotation(0, -Mth.HALF_PI * orbit / 18, 0);
                        core.copyFrom(weapon);
                        for (ModelPart part : List.of(weapon, core)) {
                            for (List<Vector3f> cube : cubes(part, new PoseStack())) {
                                AABB box = around(null, cube);
                                whole = whole == null ? box : whole.minmax(box);
                                gap = Math.min(gap, room.gap(world(box)));
                            }
                        }
                    }
                }
            }
        }
        AABB weaponBox = world(whole), body = world(emperor);
        System.out.printf(Locale.ROOT, "Cetro: x %.2f a %.2f, y %.2f a %.2f, z %.2f a %.2f; folga de %.2f até o bloco mais perto e de %.2f até o imperador%n",
            weaponBox.minX, weaponBox.maxX, weaponBox.minY, weaponBox.maxY, weaponBox.minZ, weaponBox.maxZ, gap, weaponBox.minX - body.maxX);
        check(gap > 0.15, "the weapon keeps clear of floor, throne, lantern and pillars: " + gap);
        check(weaponBox.minX - body.maxX > 0.5, "and of the emperor, his seat and his wheel: " + body);
        check(weaponBox.maxY > body.maxY + 1, "it stands taller than him and his wheel");
        // The city may be turned: whichever way he faces, the farthest corner has to be inside.
        double far = Math.hypot(Math.max(-weaponBox.minX, weaponBox.maxX), Math.max(-weaponBox.minZ, weaponBox.maxZ));
        check(far < seen.maxX && weaponBox.maxY < seen.maxY && weaponBox.minY > seen.minY, "it is drawn while any of it is on the screen: " + far + " in " + seen);
        AABB heart = world(around(null, corners(EmperorModel.armour().bakeRoot().getChild(EmperorModel.CORE), new PoseStack()))).move(still.x() / 10, -still.y() / 10, -still.z() / 10);
        check(heart.contains(SoberaniaNpc.WEAPON_HEAD), "motes come off the core of the weapon");
    }

    /** From the model's pixels to blocks around his feet, facing south: ten pixels are a block at his size. */
    private static AABB world(AABB box) {
        return new AABB(box.minX / 10, (24.016 - box.maxY) / 10, -box.maxZ / 10, box.maxX / 10, (24.016 - box.minY) / 10, -box.minZ / 10);
    }

    private static List<Vector3f> weapon(Scepter scepter, ModelPart root, int tick, float partialTick) {
        ModelPart weapon = root.getChild(EmperorModel.WEAPON);
        scepter.pose(weapon, weapon.getChild(EmperorModel.SHARDS), weapon.getChild(EmperorModel.HALO), tick, partialTick);
        return corners(weapon, new PoseStack());
    }

    private static List<Vector3f> corners(ModelPart part, PoseStack pose) {
        return cubes(part, pose).stream().flatMap(List::stream).toList();
    }

    /** The eight corners of each cube, in pixels. */
    private static List<List<Vector3f>> cubes(ModelPart part, PoseStack pose) {
        List<List<Vector3f>> cubes = new ArrayList<>();
        part.visit(pose, (at, path, index, cube) -> {
            List<Vector3f> corners = new ArrayList<>();
            for (int i = 0; i < 8; i++) {
                corners.add(at.pose().transformPosition(new Vector3f((i & 1) == 0 ? cube.minX : cube.maxX, (i & 2) == 0 ? cube.minY : cube.maxY, (i & 4) == 0 ? cube.minZ : cube.maxZ).div(16)).mul(16));
            }
            cubes.add(corners);
        });
        return cubes;
    }

    private static AABB around(AABB box, List<Vector3f> corners) {
        for (Vector3f corner : corners) {
            AABB point = new AABB(corner.x, corner.y, corner.z, corner.x, corner.y, corner.z);
            box = box == null ? point : box.minmax(point);
        }
        return box;
    }

    /** The blocks around the emperor's place in the shipped plan. */
    private record Room(List<AABB> blocks) {
        private static final int REACH = 8;

        static Room read() throws Exception {
            CompoundTag plan;
            try (InputStream in = EmperorModelTest.class.getResourceAsStream("/capital/capital.schem")) {
                plan = NbtIo.readCompressed(in, NbtAccounter.unlimitedHeap());
            }
            int[] seat = null;
            for (Tag tag : plan.getList("BlockEntities", Tag.TAG_COMPOUND)) {
                CompoundTag entity = (CompoundTag) tag;
                if (entity.toString().contains("\"rei\"")) seat = entity.getIntArray("Pos");
            }
            check(seat != null, "the plan says where he sits");
            CompoundTag palette = plan.getCompound("Palette");
            Set<Integer> empty = new HashSet<>();
            for (String name : palette.getAllKeys()) {
                if (name.startsWith("minecraft:air") || name.startsWith("soberania:marcador")) empty.add(palette.getInt(name));
            }
            int width = plan.getShort("Width"), length = plan.getShort("Length");
            List<AABB> blocks = new ArrayList<>();
            byte[] data = plan.getByteArray("BlockData");
            for (int at = 0, i = 0; at < data.length; i++) {
                int id = 0, shift = 0;
                do id |= (data[at] & 127) << shift; while ((shift += 7) > 0 && data[at++] < 0);
                int x = i % width - seat[0], z = i / width % length - seat[2], y = i / width / length - seat[1];
                if (Math.abs(x) <= REACH && Math.abs(y) <= REACH && Math.abs(z) <= REACH && !empty.contains(id)) blocks.add(new AABB(x - 0.5, y, z - 0.5, x + 0.5, y + 1, z + 0.5));
            }
            check(blocks.size() > 100, "there is a room around him");
            return new Room(blocks);
        }

        /** How far the nearest block is, or 0 if any is touched. */
        double gap(AABB box) {
            double nearest = Double.MAX_VALUE;
            for (AABB block : blocks) {
                double x = Math.max(0, Math.max(block.minX - box.maxX, box.minX - block.maxX)), y = Math.max(0, Math.max(block.minY - box.maxY, box.minY - block.maxY)), z = Math.max(0, Math.max(block.minZ - box.maxZ, box.minZ - block.maxZ));
                nearest = Math.min(nearest, x * x + y * y + z * z);
            }
            return Math.sqrt(nearest);
        }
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
