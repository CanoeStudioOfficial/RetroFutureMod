package com.canoestudio.retrofuturecore.supply;

import com.canoestudio.retrofuturecore.RetroFutureCore;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

public final class SuppliedTable {

    public static final class Row {
        public final String name;
        public final String shape;
        public final String material;
        public final float hardness;
        public final float resistance;
        public final String sound;
        public final String modernSound;
        public final int light;
        public final int mapColor;
        public final String tool;
        public final int level;
        public final boolean needsTool;
        public final String drop;
        public final String owner;
        public final String ownerName;
        public final String layer;
        public final String layout;
        public final String tint;
        public final float[] box;

        Row(String[] f) {
            this.name = f[0];
            this.shape = f[1];
            this.material = f[2];
            this.hardness = Float.parseFloat(f[3]);
            this.resistance = Float.parseFloat(f[4]);
            this.sound = f[5];
            this.modernSound = f[6];
            this.light = Integer.parseInt(f[7]);
            this.mapColor = Integer.parseInt(f[8]);
            this.tool = "-".equals(f[9]) ? null : f[9];
            this.level = Integer.parseInt(f[10]);
            this.needsTool = "yes".equals(f[11]);
            this.drop = f[12];
            this.owner = "-".equals(f[13]) ? null : f[13];
            this.ownerName = f[14];
            this.layer = f[15];
            this.layout = f.length > 16 ? f[16] : "vanilla";
            this.tint = f.length > 17 && !"-".equals(f[17]) ? f[17] : null;
            float[] b = null;
            if (f.length > 18 && !"-".equals(f[18])) {
                String[] n = f[18].split(",");
                b = new float[6];
                for (int i = 0; i < 6; i++) {
                    b[i] = Float.parseFloat(n[i]);
                }
            }
            this.box = b;
        }

        public String doubleSlab() {
            return this.name.substring(0, this.name.length() - "_slab".length()) + "_double_slab";
        }

        public String ownerDoubleSlab() {
            return this.ownerName.substring(0, this.ownerName.length() - "_slab".length()) + "_double_slab";
        }
    }

    private static Map<String, Row> rows;

    private SuppliedTable() {
    }

    public static synchronized Map<String, Row> rows() {
        if (rows == null) {
            Map<String, Row> out = new LinkedHashMap<String, Row>();
            try (InputStream in = SuppliedTable.class.getResourceAsStream("/assets/retrofuturecore/supplied/blocks.txt")) {
                if (in != null) {
                    BufferedReader r = new BufferedReader(new InputStreamReader(in, StandardCharsets.UTF_8));
                    String line;
                    while ((line = r.readLine()) != null) {
                        if (line.isEmpty() || line.startsWith("#")) {
                            continue;
                        }
                        String[] f = line.split("\t");
                        if (f.length >= 16) {
                            Row row = new Row(f);
                            out.put(row.name, row);
                        }
                    }
                }
            } catch (IOException | RuntimeException e) {
                RetroFutureCore.LOGGER.error("Could not read the supplied-block table.", e);
            }
            rows = Collections.unmodifiableMap(out);
        }
        return rows;
    }
}
