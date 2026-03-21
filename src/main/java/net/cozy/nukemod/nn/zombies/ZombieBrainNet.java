package net.cozy.nukemod.nn.zombies;

import com.google.gson.*;
import net.cozy.nukemod.NukeMod;
import net.minecraftforge.fml.loading.FMLPaths;
import java.io.*;

public class ZombieBrainNet {

    // weights and bias of each layer
    private double[][] w0, w1, w2;
    private double[] b0, b1, b2;

    public enum Behavior { RETREAT, CHARGE, CIRCLE_STRAFE }

    public ZombieBrainNet() {
        // Load the weights and biases from the JSON file
        try {
            File file = FMLPaths.CONFIGDIR.get().resolve("zombie_brain.json").toFile();
            JsonObject json = JsonParser.parseReader(new FileReader(file)).getAsJsonObject();

            w0 = parseMatrix(json, "net.0.weight");
            b0 = parseVector(json, "net.0.bias");
            w1 = parseMatrix(json, "net.2.weight");
            b1 = parseVector(json, "net.2.bias");
            w2 = parseMatrix(json, "net.4.weight");
            b2 = parseVector(json, "net.4.bias");


            System.out.println("[ZombieBrain] Weights loaded successfully!");
            NukeMod.LOGGER.info("[ZombieBrain] Weights loaded successfully from {}", file.getAbsolutePath());


        } catch (Exception e) {
            e.printStackTrace();
            // Fallback: zero weights matching network shape (5 -> 16 -> 16 -> 3)
            NukeMod.LOGGER.atDebug().log();
            System.out.println("[ZombieBrain] ERROR loading weights: " + e.getMessage());
        }
    }

    // Forward pass through the network to decide behavior
    public Behavior predict (double weapon, double distance, double zombieHealth, double playerHealth, double playerSprinting){

        double[] x = {weapon, distance, zombieHealth, playerHealth, playerSprinting};
        double[] h0 = relu(linearLayer(x, w0, b0));
        double[] h1 = relu(linearLayer(h0, w1, b1));
        double[] out = linearLayer(h1, w2, b2);

        System.out.println("NN output: " + out[0] + ", " + out[1] + ", " + out[2]);

        return Behavior.values()[argmax(out)];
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
