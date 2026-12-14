package com.canoestudio.retrofuturecore.structure;

import java.util.HashSet;
import java.util.Set;

public final class TemplateProcessors {

    private TemplateProcessors() {
    }

    public static TemplateProcessor ignore(String... modernNames) {
        Set<String> names = new HashSet<String>();
        for (String name : modernNames) {
            names.add(ModernPalette.full(name));
        }
        return (world, pos, block, random) -> names.contains(block.name()) ? null : block;
    }

    public static TemplateProcessor replace(String modernName, float chance, String replacement) {
        String name = ModernPalette.full(modernName);
        return (world, pos, block, random) -> block.name().equals(name) && random.nextFloat() < chance
                ? block.replacedBy(replacement) : block;
    }

    public static TemplateProcessor replaceAny(float chance, String replacement, String... modernNames) {
        Set<String> names = new HashSet<String>();
        for (String name : modernNames) {
            names.add(ModernPalette.full(name));
        }
        return (world, pos, block, random) -> names.contains(block.name()) && random.nextFloat() < chance
                ? block.replacedBy(replacement) : block;
    }
}
