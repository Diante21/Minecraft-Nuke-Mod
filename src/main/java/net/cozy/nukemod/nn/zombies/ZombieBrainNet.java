package net.cozy.nukemod.nn.zombies;

import com.google.gson.*;
import net.cozy.nukemod.NukeMod;
import net.minecraftforge.fml.loading.FMLPaths;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

public class ZombieBrainNet {

    // weights and bias of each layer
    private double[][] w0, w1, w2;
    private double[] b0, b1, b2;

    // Number of features the network expects, see SmartZombieEntity.getFeatures()
    public static final int INPUTS = 12;

    public enum Behavior { RETREAT, CHARGE, CIRCLE_STRAFE }

    // Weights shipped inside the mod jar
    private static final String BUNDLED_WEIGHTS = "/data/nukemod/brains/zombie_brain.json";

    private boolean loaded = false;

    public ZombieBrainNet() {
        // A zombie_brain.json in the config folder overrides the bundled weights,
        // so a newly trained network can be tried without rebuilding the mod.
        Path override = FMLPaths.CONFIGDIR.get().resolve("zombie_brain.json");
        if (Files.exists(override)) {
            loaded = load(override.toString(), () -> Files.newInputStream(override));
        }
        if (!loaded) {
            loaded = load("the mod jar", () -> ZombieBrainNet.class.getResourceAsStream(BUNDLED_WEIGHTS));
        }
        if (!loaded) {
            NukeMod.LOGGER.error("[ZombieBrain] No usable weights found, smart zombies will always charge");
        }
    }

    private interface StreamSource {
        InputStream open() throws IOException;
    }

    private boolean load(String name, StreamSource source) {
        try (Reader reader = new InputStreamReader(source.open(), StandardCharsets.UTF_8)) {
            JsonObject json = JsonParser.parseReader(reader).getAsJsonObject();

            w0 = parseMatrix(json, "net.0.weight");
            b0 = parseVector(json, "net.0.bias");
            w1 = parseMatrix(json, "net.2.weight");
            b1 = parseVector(json, "net.2.bias");
            w2 = parseMatrix(json, "net.4.weight");
            b2 = parseVector(json, "net.4.bias");
            checkShape();

            NukeMod.LOGGER.info("[ZombieBrain] Weights loaded successfully from {}", name);
            return true;
        } catch (Exception e) {
            NukeMod.LOGGER.error("[ZombieBrain] Could not load weights from {}", name, e);
            return false;
        }
    }

    // Forward pass through the network to decide behavior
    public Behavior predict(double[] features) {
        if (!loaded) return Behavior.CHARGE;

        double[] h0 = relu(linearLayer(features, w0, b0));
        double[] h1 = relu(linearLayer(h0, w1, b1));
        double[] out = linearLayer(h1, w2, b2);

        return Behavior.values()[argmax(out)];
    }

    // Weights from an older network (different number of inputs) must not be used
    private void checkShape() {
        checkLayer(w0, b0, INPUTS);
        checkLayer(w1, b1, w0.length);
        checkLayer(w2, b2, w1.length);
        if (w2.length != Behavior.values().length) {
            throw new IllegalArgumentException("expected " + Behavior.values().length + " outputs, got " + w2.length);
        }
    }

    private static void checkLayer(double[][] w, double[] b, int inputs) {
        if (w.length != b.length) throw new IllegalArgumentException("weight and bias sizes differ");
        for (double[] row : w) {
            if (row.length != inputs) {
                throw new IllegalArgumentException("expected " + inputs + " inputs, got " + row.length);
            }
        }
    }

    private double[] linearLayer(double[] x, double[][] w, double[] b) {
        double[] out = new double[w.length];
        for (int i = 0; i < w.length; i++) {
            out[i] = b[i];
            for (int j = 0; j < x.length; j++) {
                out[i] += w[i][j] * x[j];
            }
        }
        return out;
    }

    private double[] relu(double[] x) {
        double[] out = new double[x.length];
        for (int i = 0; i < x.length; i++) out[i] = Math.max(0, x[i]);
        return out;
    }

    private int argmax(double[] x) {
        int best = 0;
        for (int i = 1; i < x.length; i++) if (x[i] > x[best]) best = i;
        return best;
    }

    // --- JSON parsing helpers ---

    private double[][] parseMatrix(JsonObject json, String key) {
        JsonArray rows = json.getAsJsonArray(key);
        double[][] m = new double[rows.size()][];
        for (int i = 0; i < rows.size(); i++) {
            JsonArray row = rows.get(i).getAsJsonArray();
            m[i] = new double[row.size()];
            for (int j = 0; j < row.size(); j++) m[i][j] = row.get(j).getAsDouble();
        }
        return m;
    }

    private double[] parseVector(JsonObject json, String key) {
        JsonArray arr = json.getAsJsonArray(key);
        double[] v = new double[arr.size()];
        for (int i = 0; i < arr.size(); i++) v[i] = arr.get(i).getAsDouble();
        return v;
    }

}
