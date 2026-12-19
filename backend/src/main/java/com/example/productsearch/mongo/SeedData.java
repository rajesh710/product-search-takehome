package com.example.productsearch.mongo;

import com.example.productsearch.search.Category;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Random;

/**
 * Deterministic seed: 7 explicit fixtures + 50,000 generated rows = 50,007 products.
 *
 * <p>Generated names are built from word lists that never start with "alpha" or "a+b", so
 * the fixtures stay the only matches for those prefixes and results are the same on every run.
 */
public final class SeedData {

    public static final int GENERATED_COUNT = 50_000;
    public static final int FIXTURE_COUNT = 7;
    public static final int TOTAL = GENERATED_COUNT + FIXTURE_COUNT;

    private static final long RANDOM_SEED = 20_260_101L;

    private static final List<String> ADJECTIVES = List.of(
            "Basic", "Compact", "Deluxe", "Eco", "Flex", "Giga", "Heavy", "Instant", "Jumbo",
            "Kinetic", "Lite", "Mega", "Nano", "Omni", "Prime", "Quick", "Rapid", "Smart",
            "Turbo", "Ultra", "Adaptive", "Advanced", "Ace", "Bold", "Core");

    private static final List<String> TOOLS = List.of(
            "Hammer", "Wrench", "Saw", "Chisel", "Pliers", "Level", "Clamp", "Ratchet",
            "Screwdriver", "Mallet", "Sander", "Router");
    private static final List<String> OFFICE = List.of(
            "Stapler", "Binder", "Marker", "Folder", "Planner", "Lamp", "Organizer", "Tray",
            "Whiteboard", "Shredder", "Label Maker", "Desk Pad");
    private static final List<String> ELECTRONICS = List.of(
            "Charger", "Cable", "Speaker", "Router", "Headset", "Monitor", "Keyboard", "Webcam",
            "Hub", "Power Bank", "Sensor", "Dock");

    private SeedData() {
    }

    public static List<ProductDocument> fixtures() {
        return List.of(
                product("FIX-001", "Alpha Drill", Category.TOOLS, 10_000, true),
                product("FIX-002", "Alpha Drill", Category.TOOLS, 12_000, true),
                product("FIX-003", "Alpha Driver", Category.TOOLS, 8_500, true),
                product("FIX-004", "Alpha Hidden", Category.TOOLS, 5_000, false),
                product("FIX-005", "A+B Adapter", Category.ELECTRONICS, 1_500, true),
                product("FIX-006", "AB Adapter", Category.ELECTRONICS, 1_200, true),
                product("FIX-007", "Alpha Notebook", Category.OFFICE, 450, true));
    }

    public static List<ProductDocument> generated() {
        Random random = new Random(RANDOM_SEED);
        Category[] categories = Category.values();
        List<ProductDocument> products = new ArrayList<>(GENERATED_COUNT);
        for (int i = 1; i <= GENERATED_COUNT; i++) {
            Category category = categories[random.nextInt(categories.length)];
            List<String> nouns = switch (category) {
                case TOOLS -> TOOLS;
                case OFFICE -> OFFICE;
                case ELECTRONICS -> ELECTRONICS;
            };
            String name = "%s %s %d".formatted(
                    ADJECTIVES.get(random.nextInt(ADJECTIVES.size())),
                    nouns.get(random.nextInt(nouns.size())),
                    100 + random.nextInt(900));
            int priceCents = 199 + random.nextInt(49_801);
            boolean active = random.nextInt(100) >= 5; // roughly 5% hidden
            products.add(product("GEN-%05d".formatted(i), name, category, priceCents, active));
        }
        return products;
    }

    public static List<ProductDocument> all() {
        List<ProductDocument> all = new ArrayList<>(TOTAL);
        all.addAll(fixtures());
        all.addAll(generated());
        return all;
    }

    private static ProductDocument product(
            String id, String name, Category category, int priceCents, boolean active) {
        return new ProductDocument(id, name, name.toLowerCase(Locale.ROOT), category, priceCents, active);
    }
}
