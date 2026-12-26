package dev.minesla.rpg.decor;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.Reader;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * Uma peça de decoração, lida de {@code data/minesla/decor.json}, que {@code tools/decoracao.py} escreve junto com os modelos. As medidas
 * são em pixels, com a frente virada para o norte, e uma peça grande é dividida em células: largura primeiro, depois fundo, depois altura.
 */
public record DecorSpec(String id, String kind, int width, int height, int depth, JsonObject data) {
    public static List<DecorSpec> read() {
        try (Reader reader = new InputStreamReader(
                Objects.requireNonNull(DecorSpec.class.getResourceAsStream("/data/minesla/decor.json")), StandardCharsets.UTF_8)) {
            List<DecorSpec> all = new ArrayList<>();
            for (JsonElement element : JsonParser.parseReader(reader).getAsJsonArray()) {
                JsonObject data = element.getAsJsonObject();
                JsonArray size = data.getAsJsonArray("size");
                all.add(new DecorSpec(data.get("id").getAsString(), data.get("kind").getAsString(), size.get(0).getAsInt(), size.get(1).getAsInt(),
                        size.get(2).getAsInt(), data));
            }
            return all;
        } catch (IOException exception) {
            throw new UncheckedIOException(exception);
        }
    }

    public int cells() {
        return width * height * depth;
    }

    /** Onde fica uma célula em relação à célula 0, com a peça virada para {@code facing}. */
    public BlockPos offset(int cell, Direction facing) {
        BlockPos local = new BlockPos(cell % width, cell / (width * depth), cell / width % depth);
        return local.rotate(turn(facing));
    }

    static Rotation turn(Direction facing) {
        return switch (facing) {
            case EAST -> Rotation.CLOCKWISE_90;
            case SOUTH -> Rotation.CLOCKWISE_180;
            case WEST -> Rotation.COUNTERCLOCKWISE_90;
            default -> Rotation.NONE;
        };
    }

    /** Um ponto da célula, em pixels, já girado, contado a partir do canto do bloco. */
    static Vec3 spin(double x, double y, double z, Direction facing) {
        double a = x / 16 - 0.5;
        double b = z / 16 - 0.5;
        return switch (facing) {
            case EAST -> new Vec3(0.5 - b, y / 16, 0.5 + a);
            case SOUTH -> new Vec3(0.5 - a, y / 16, 0.5 - b);
            case WEST -> new Vec3(0.5 + b, y / 16, 0.5 - a);
            default -> new Vec3(0.5 + a, y / 16, 0.5 + b);
        };
    }

    static VoxelShape shape(JsonArray boxes, Direction facing) {
        VoxelShape shape = Shapes.empty();
        for (JsonElement element : boxes) {
            JsonArray box = element.getAsJsonArray();
            Vec3 from = spin(box.get(0).getAsDouble(), box.get(1).getAsDouble(), box.get(2).getAsDouble(), facing);
            Vec3 to = spin(box.get(3).getAsDouble(), box.get(4).getAsDouble(), box.get(5).getAsDouble(), facing);
            shape = Shapes.or(shape, Shapes.create(new AABB(from, to)));
        }
        return shape;
    }

    VoxelShape shape(int cell, Direction facing) {
        return shape(data.getAsJsonArray("shapes").get(cell).getAsJsonArray(), facing);
    }

    int light(int cell) {
        return data.getAsJsonArray("light").get(cell).getAsInt();
    }

    List<Vec3> flames(int cell, Direction facing) {
        if (!data.has("flames")) {
            return List.of();
        }
        List<Vec3> flames = new ArrayList<>();
        for (JsonElement element : data.getAsJsonArray("flames").get(cell).getAsJsonArray()) {
            JsonArray at = element.getAsJsonArray();
            flames.add(spin(at.get(0).getAsDouble(), at.get(1).getAsDouble(), at.get(2).getAsDouble(), facing));
        }
        return flames;
    }

    /** Altura do assento em blocos, ou 0 para o que não é assento. */
    double seat() {
        return data.has("seat") ? data.get("seat").getAsDouble() / 16 : 0;
    }

    boolean is(String flag) {
        return data.has(flag) && data.get(flag).getAsBoolean();
    }

    String text(String key) {
        return data.has(key) ? data.get(key).getAsString() : "";
    }

    public String tab() {
        return text("tab");
    }

    public float strength() {
        return data.get("strength").getAsFloat();
    }

    SoundType sound() {
        return switch (text("sound")) {
            case "stone" -> SoundType.STONE;
            case "metal" -> SoundType.LANTERN;
            case "wool" -> SoundType.WOOL;
            case "glass" -> SoundType.GLASS;
            default -> SoundType.WOOD;
        };
    }

    MapColor color() {
        return switch (text("sound")) {
            case "stone" -> MapColor.STONE;
            case "metal" -> MapColor.METAL;
            case "wool" -> MapColor.WOOL;
            case "glass" -> MapColor.NONE;
            default -> MapColor.WOOD;
        };
    }
}
