package com.android.egg.landroid;

import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Port of AOSP Namer.kt, with Android 17 tables and the 15/16 fallback tables. */
public final class Namer {
    private static final float SUFFIX_PROB = 0.75f;
    private static final float LETTER_PROB = 0.30f;
    private static final float NUMBER_PROB = 0.30f;
    private static final float RARE_PROB = 0.05f;

    private static final Pattern TEMPLATE_REGEX = Pattern.compile("\\{(flora|fauna|planet|atmo)\\}");

    private final Bag<String> planetDescriptors;
    private final Bag<String> lifeDescriptors;
    private final Bag<String> anyDescriptors;
    private final Bag<String> atmoDescriptors;
    private final Bag<String> planetTypes;
    private final Bag<String> constellations;
    private final Bag<String> constellationsRare;
    private final Bag<String> suffixes;
    private final Bag<String> suffixesRare;
    private final Bag<String> activities;
    private final Bag<String> floraGenericPlurals;
    private final Bag<String> faunaGenericPlurals;
    private final Bag<String> atmoGenericPlurals;

    private final RandomTable<Bag<String>> planetTable;
    private final RandomTable<Bag<String>> lifeTable;
    private final RandomTable<Bag<String>> constellationsTable;
    private final RandomTable<Bag<String>> suffixesTable;
    private final RandomTable<Bag<String>> atmoTable;
    private final RandomTable<String> delimiterTable;

    public Namer(boolean android17) {
        if (android17) {
            planetDescriptors = new Bag<String>(NamerData.PLANET_DESCRIPTORS);
            lifeDescriptors = new Bag<String>(NamerData.LIFE_DESCRIPTORS);
            anyDescriptors = new Bag<String>(NamerData.ANY_DESCRIPTORS);
            atmoDescriptors = new Bag<String>(NamerData.ATMO_DESCRIPTORS);
            planetTypes = new Bag<String>(NamerData.PLANET_TYPES);
            constellations = new Bag<String>(NamerData.CONSTELLATIONS);
            constellationsRare = new Bag<String>(NamerData.CONSTELLATIONS_RARE);
            suffixes = new Bag<String>(NamerData.SUFFIXES);
            suffixesRare = new Bag<String>(NamerData.SUFFIXES_RARE);
            activities = new Bag<String>(NamerData.ACTIVITIES);
            floraGenericPlurals = new Bag<String>(NamerData.FLORA_GENERIC_PLURALS);
            faunaGenericPlurals = new Bag<String>(NamerData.FAUNA_GENERIC_PLURALS);
            atmoGenericPlurals = new Bag<String>(NamerData.ATMO_GENERIC_PLURALS);
        } else {
            planetDescriptors = new Bag<String>(Namer15Data.PLANET_DESCRIPTORS);
            lifeDescriptors = new Bag<String>(Namer15Data.LIFE_DESCRIPTORS);
            anyDescriptors = new Bag<String>(Namer15Data.ANY_DESCRIPTORS);
            atmoDescriptors = new Bag<String>(Namer15Data.ATMO_DESCRIPTORS);
            planetTypes = new Bag<String>(Namer15Data.PLANET_TYPES);
            constellations = new Bag<String>(Namer15Data.CONSTELLATIONS);
            constellationsRare = new Bag<String>(Namer15Data.CONSTELLATIONS_RARE);
            suffixes = new Bag<String>(Namer15Data.SUFFIXES);
            suffixesRare = new Bag<String>(Namer15Data.SUFFIXES_RARE);
            activities = new Bag<String>(Namer15Data.ACTIVITIES);
            floraGenericPlurals = new Bag<String>(Namer15Data.FLORA_GENERIC_PLURALS);
            faunaGenericPlurals = new Bag<String>(Namer15Data.FAUNA_GENERIC_PLURALS);
            atmoGenericPlurals = new Bag<String>(Namer15Data.ATMO_GENERIC_PLURALS);
        }

        planetTable = new RandomTable<Bag<String>>(
                RandomTable.pair(0.75f, planetDescriptors),
                RandomTable.pair(0.25f, anyDescriptors));
        lifeTable = new RandomTable<Bag<String>>(
                RandomTable.pair(0.75f, lifeDescriptors),
                RandomTable.pair(0.25f, anyDescriptors));
        constellationsTable = new RandomTable<Bag<String>>(
                RandomTable.pair(RARE_PROB, constellationsRare),
                RandomTable.pair(1f - RARE_PROB, constellations));
        suffixesTable = new RandomTable<Bag<String>>(
                RandomTable.pair(RARE_PROB, suffixesRare),
                RandomTable.pair(1f - RARE_PROB, suffixes));
        atmoTable = new RandomTable<Bag<String>>(
                RandomTable.pair(0.75f, atmoDescriptors),
                RandomTable.pair(0.25f, anyDescriptors));
        delimiterTable = new RandomTable<String>(
                RandomTable.pair(15f, " "),
                RandomTable.pair(3f, "-"),
                RandomTable.pair(1f, "_"),
                RandomTable.pair(1f, "/"),
                RandomTable.pair(1f, "."),
                RandomTable.pair(1f, "*"),
                RandomTable.pair(1f, "^"),
                RandomTable.pair(1f, "#"),
                RandomTable.pair(0.1f, "(^*!%@##!!"));
    }

    public String describePlanet(KotlinRandom rng) {
        return planetTable.roll(rng).pull(rng) + " " + planetTypes.pull(rng);
    }

    public String describeLife(KotlinRandom rng) {
        return lifeTable.roll(rng).pull(rng);
    }

    public String nameSystem(KotlinRandom rng) {
        StringBuilder parts = new StringBuilder();
        parts.append(constellationsTable.roll(rng).pull(rng));
        if (rng.nextFloat() <= SUFFIX_PROB) {
            parts.append(delimiterTable.roll(rng));
            parts.append(suffixesTable.roll(rng).pull(rng));
            if (rng.nextFloat() <= RARE_PROB) parts.append(' ').append(suffixesRare.pull(rng));
        }
        if (rng.nextFloat() <= LETTER_PROB) {
            parts.append(delimiterTable.roll(rng));
            parts.append((char) ('A' + rng.nextInt(0, 26)));
            if (rng.nextFloat() <= RARE_PROB) parts.append(delimiterTable.roll(rng));
        }
        if (rng.nextFloat() <= NUMBER_PROB) {
            parts.append(delimiterTable.roll(rng));
            parts.append(rng.nextInt(2, 5039));
        }
        return parts.toString();
    }

    public String describeAtmo(KotlinRandom rng) {
        return atmoTable.roll(rng).pull(rng);
    }

    public String floraPlural(KotlinRandom rng) { return floraGenericPlurals.pull(rng); }
    public String faunaPlural(KotlinRandom rng) { return faunaGenericPlurals.pull(rng); }
    public String atmoPlural(KotlinRandom rng) { return atmoGenericPlurals.pull(rng); }

    public String describeActivity(KotlinRandom rng, Planet target) {
        String activity = activities.pull(rng);
        Matcher m = TEMPLATE_REGEX.matcher(activity);
        StringBuffer sb = new StringBuffer();
        while (m.find()) {
            String tag = m.group(1);
            String replacement;
            if ("flora".equals(tag)) {
                replacement = (target != null ? target.flora : "SOME") + " " + floraPlural(rng);
            } else if ("fauna".equals(tag)) {
                replacement = (target != null ? target.fauna : "SOME") + " " + faunaPlural(rng);
            } else if ("atmo".equals(tag)) {
                replacement = (target != null ? target.atmosphere : "SOME") + " " + atmoPlural(rng);
            } else if ("planet".equals(tag)) {
                replacement = target != null ? target.description : "SOME BODY";
            } else {
                replacement = "unknown template tag: " + m.group(0);
            }
            m.appendReplacement(sb, Matcher.quoteReplacement(replacement));
        }
        m.appendTail(sb);
        return sb.toString().toUpperCase(Locale.US);
    }

    /** Kotlin String.capitalize(): first character title-cased, remainder unchanged. */
    public static String capitalize(String s) {
        if (s == null || s.isEmpty()) return s;
        return Character.toUpperCase(s.charAt(0)) + s.substring(1);
    }
}
