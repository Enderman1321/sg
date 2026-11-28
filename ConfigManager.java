package pl.visualsy.plus.core;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import net.fabricmc.loader.api.FabricLoader;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Base64;
import java.util.Collections;
import java.util.List;
import java.util.stream.Stream;
import java.util.zip.GZIPInputStream;
import java.util.zip.GZIPOutputStream;

public final class ConfigManager {
    private ConfigManager() {}

    private static final Gson PRETTY = new GsonBuilder().setPrettyPrinting().create();
    private static final Gson COMPACT = new Gson();
    private static final String PREFIX = "VP1.";

    public static Path dir() {
        return FabricLoader.getInstance().getConfigDir().resolve("visualsy_plus");
    }

    private static Path named(String n) {
        return dir().resolve("configs").resolve(clean(n) + ".json");
    }

    public static String clean(String n) {
        String s = n == null ? "" : n.replaceAll("[^A-Za-z0-9_-]", "");
        return s.length() > 32 ? s.substring(0, 32) : s;
    }

    public static JsonObject snapshot(boolean diffOnly) {
        JsonObject root = new JsonObject();
        for (Module m : Modules.ALL) {
            JsonObject o = m.save(diffOnly);
            if (!diffOnly || o.size() > 0) root.add(m.id, o);
        }
        return root;
    }

    public static void apply(JsonObject root) {
        for (Module m : Modules.ALL) {
            if (root.has(m.id) && root.get(m.id).isJsonObject()) m.load(root.getAsJsonObject(m.id));
        }
    }

    public static void resetAll() {
        for (Module m : Modules.ALL) m.resetAll();
    }

    private static void write(Path p, JsonObject o) {
        try {
            Files.createDirectories(p.getParent());
            Files.writeString(p, PRETTY.toJson(o), StandardCharsets.UTF_8);
        } catch (IOException e) {
            System.err.println("[Visualsy+] could not write " + p + ": " + e);
        }
    }

    private static JsonObject read(Path p) {
        try {
            return JsonParser.parseString(Files.readString(p, StandardCharsets.UTF_8)).getAsJsonObject();
        } catch (Exception e) {
            return new JsonObject();
        }
    }

    public static void saveCurrent() { write(dir().resolve("current.json"), snapshot(false)); }

    public static void loadCurrent() {
        Path p = dir().resolve("current.json");
        if (Files.exists(p)) apply(read(p));
    }

    public static boolean saveNamed(String n) {
        if (clean(n).isEmpty()) return false;
        write(named(n), snapshot(false));
        return true;
    }

    public static boolean loadNamed(String n) {
        Path p = named(n);
        if (clean(n).isEmpty() || !Files.exists(p)) return false;
        resetAll();
        apply(read(p));
        saveCurrent();
        return true;
    }

    public static boolean deleteNamed(String n) {
        try {
            return !clean(n).isEmpty() && Files.deleteIfExists(named(n));
        } catch (IOException e) {
            return false;
        }
    }

    public static List<String> list() {
        List<String> out = new ArrayList<>();
        Path d = dir().resolve("configs");
        if (Files.isDirectory(d)) {
            try (Stream<Path> s = Files.list(d)) {
                s.map(p -> p.getFileName().toString())
                        .filter(f -> f.endsWith(".json"))
                        .forEach(f -> out.add(f.substring(0, f.length() - 5)));
            } catch (IOException ignored) {
            }
        }
        Collections.sort(out);
        return out;
    }

    /** Share code: only values that differ from defaults, gzip + base64url. */
    public static String export() {
        try {
            byte[] raw = COMPACT.toJson(snapshot(true)).getBytes(StandardCharsets.UTF_8);
            ByteArrayOutputStream bo = new ByteArrayOutputStream();
            try (GZIPOutputStream g = new GZIPOutputStream(bo)) {
                g.write(raw);
            }
            return PREFIX + Base64.getUrlEncoder().withoutPadding().encodeToString(bo.toByteArray());
        } catch (IOException e) {
            return "";
        }
    }

    public static boolean importCode(String code) {
        try {
            String c = code == null ? "" : code.trim();
            if (c.startsWith(PREFIX)) c = c.substring(PREFIX.length());
            byte[] z = Base64.getUrlDecoder().decode(c);
            String json = new String(new GZIPInputStream(new ByteArrayInputStream(z)).readAllBytes(), StandardCharsets.UTF_8);
            JsonObject o = JsonParser.parseString(json).getAsJsonObject();
            resetAll();
            apply(o);
            saveCurrent();
            return true;
        } catch (Exception e) {
            return false;
        }
    }
}
