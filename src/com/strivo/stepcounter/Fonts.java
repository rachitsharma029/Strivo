package com.strivo.stepcounter;

import android.content.Context;
import android.graphics.Typeface;

public class Fonts {
    public static final String STYLE_IOS_BOLD = "ios_bold";
    public static final String STYLE_GOOGLE_SANS = "google_sans";
    public static final String STYLE_POPPINS = "poppins";
    public static final String STYLE_CONDENSED = "condensed";
    public static final String STYLE_BEBAS = "bebas";
    public static final String STYLE_MONO = "mono";
    public static final String STYLE_SERIF = "serif";
    public static final String STYLE_RAJDHANI = "rajdhani";
    public static final String STYLE_CHAKRA = "chakra";
    public static final String STYLE_RUSSO = "russo";
    public static final String STYLE_RIGHTEOUS = "righteous";
    public static final String STYLE_UBUNTU = "ubuntu";
    public static final String STYLE_KANIT = "kanit";
    public static final String STYLE_TITILLIUM = "titillium";
    public static final String STYLE_FIRA = "fira";
    public static final String STYLE_PROMPT = "prompt";
    public static final String STYLE_BAI = "bai_jamjuree";
    public static final String STYLE_AUDIOWIDE = "audiowide";

    public static final String[] ALL_STYLES = new String[]{
            STYLE_IOS_BOLD,
            STYLE_GOOGLE_SANS,
            STYLE_POPPINS,
            STYLE_KANIT,
            STYLE_FIRA,
            STYLE_PROMPT,
            STYLE_TITILLIUM,
            STYLE_BAI,
            STYLE_RAJDHANI,
            STYLE_CHAKRA,
            STYLE_AUDIOWIDE,
            STYLE_RUSSO,
            STYLE_RIGHTEOUS,
            STYLE_UBUNTU,
            STYLE_CONDENSED,
            STYLE_BEBAS,
            STYLE_MONO,
            STYLE_SERIF
    };

    public static final String[] STYLE_NAMES = new String[]{
            "iOS Bold",
            "Google Sans",
            "Poppins",
            "Kanit",
            "Fira Sans",
            "Prompt",
            "Titillium Web",
            "Bai Jamjuree",
            "Rajdhani",
            "Chakra Petch",
            "Audiowide",
            "Russo One",
            "Righteous",
            "Ubuntu",
            "Barlow Condensed",
            "Bebas Neue",
            "IBM Plex Mono",
            "IBM Plex Serif"
    };

    public static final String[] STYLE_SUBS = new String[]{
            "Inter · Authentic bold iOS-style hierarchy",
            "Google Sans · Clean airy minimalism",
            "Poppins · Geometric rounded sans",
            "Kanit · Bold sporty geometric sans",
            "Fira Sans · Crisp legible humanist sans",
            "Prompt · Wide modern geometric sans",
            "Titillium Web · Sleek high-tech sans",
            "Bai Jamjuree · Modern squared neo-grotesk",
            "Rajdhani · Squared athletic display",
            "Chakra Petch · Futuristic tech sports",
            "Audiowide · Wide futuristic techno display",
            "Russo One · Heavy bold action numerals",
            "Righteous · Sleek rounded retro display",
            "Ubuntu · Smooth friendly modern sans",
            "Barlow Condensed · Tall fitness display",
            "Bebas Neue · Ultra-bold poster numerals",
            "IBM Plex Mono · Digital retro monospace",
            "IBM Plex Serif · Classic editorial serif"
    };

    private static boolean initialized = false;
    private static String activeStyle = STYLE_IOS_BOLD;

    private static Typeface gsExtraLight, gsLight, gsRegular, gsMedium, gsBold;
    private static Typeface ioRegular, ioMedium, ioSemiBold, ioBold;
    private static Typeface popRegular, popMedium, popSemiBold, popBold;
    private static Typeface bcLight, bcRegular, bcMedium, bcSemiBold, bcBold;
    private static Typeface bebasRegular;
    private static Typeface monoRegular, monoMedium, monoBold;
    private static Typeface serifRegular, serifMedium, serifBold;
    private static Typeface rajRegular, rajMedium, rajSemiBold, rajBold;
    private static Typeface chRegular, chMedium, chSemiBold, chBold;
    private static Typeface russoRegular;
    private static Typeface rightRegular;
    private static Typeface ubRegular, ubMedium, ubBold;
    private static Typeface kanitRegular, kanitMedium, kanitSemiBold, kanitBold;
    private static Typeface titRegular, titSemiBold, titBold;
    private static Typeface firaRegular, firaMedium, firaSemiBold, firaBold;
    private static Typeface promptRegular, promptMedium, promptSemiBold, promptBold;
    private static Typeface baiRegular, baiMedium, baiSemiBold, baiBold;
    private static Typeface audioRegular;

    public static void init(Context ctx) {
        if (initialized) return;
        initialized = true;

        gsExtraLight = load(ctx, "fonts/GoogleSansFlex-ExtraLight.ttf", "sans-serif-thin", Typeface.NORMAL);
        gsLight = load(ctx, "fonts/GoogleSansFlex-Light.ttf", "sans-serif-light", Typeface.NORMAL);
        gsRegular = load(ctx, "fonts/GoogleSans-Regular.ttf", "sans-serif", Typeface.NORMAL);
        gsMedium = load(ctx, "fonts/GoogleSans-Medium.ttf", "sans-serif-medium", Typeface.NORMAL);
        gsBold = load(ctx, "fonts/GoogleSans-Bold.ttf", "sans-serif", Typeface.BOLD);

        ioRegular = load(ctx, "fonts/Inter-Regular.ttf", "sans-serif", Typeface.NORMAL);
        ioMedium = load(ctx, "fonts/Inter-Medium.ttf", "sans-serif-medium", Typeface.NORMAL);
        ioSemiBold = load(ctx, "fonts/Inter-SemiBold.ttf", "sans-serif-medium", Typeface.BOLD);
        ioBold = load(ctx, "fonts/Inter-Bold.ttf", "sans-serif", Typeface.BOLD);

        popRegular = load(ctx, "fonts/Poppins-Regular.ttf", "sans-serif", Typeface.NORMAL);
        popMedium = load(ctx, "fonts/Poppins-Medium.ttf", "sans-serif-medium", Typeface.NORMAL);
        popSemiBold = load(ctx, "fonts/Poppins-SemiBold.ttf", "sans-serif-medium", Typeface.BOLD);
        popBold = load(ctx, "fonts/Poppins-Bold.ttf", "sans-serif", Typeface.BOLD);

        bcLight = load(ctx, "fonts/BarlowCondensed-Light.ttf", "sans-serif-condensed-light", Typeface.NORMAL);
        bcRegular = load(ctx, "fonts/BarlowCondensed-Regular.ttf", "sans-serif-condensed", Typeface.NORMAL);
        bcMedium = load(ctx, "fonts/BarlowCondensed-Medium.ttf", "sans-serif-condensed", Typeface.NORMAL);
        bcSemiBold = load(ctx, "fonts/BarlowCondensed-SemiBold.ttf", "sans-serif-condensed", Typeface.BOLD);
        bcBold = load(ctx, "fonts/BarlowCondensed-Bold.ttf", "sans-serif-condensed", Typeface.BOLD);

        bebasRegular = load(ctx, "fonts/BebasNeue-Regular.ttf", "sans-serif-condensed", Typeface.BOLD);

        monoRegular = load(ctx, "fonts/IBMPlexMono-Regular.ttf", "monospace", Typeface.NORMAL);
        monoMedium = load(ctx, "fonts/IBMPlexMono-Medium.ttf", "monospace", Typeface.NORMAL);
        monoBold = load(ctx, "fonts/IBMPlexMono-Bold.ttf", "monospace", Typeface.BOLD);

        serifRegular = load(ctx, "fonts/IBMPlexSerif-Regular.ttf", "serif", Typeface.NORMAL);
        serifMedium = load(ctx, "fonts/IBMPlexSerif-Medium.ttf", "serif", Typeface.NORMAL);
        serifBold = load(ctx, "fonts/IBMPlexSerif-Bold.ttf", "serif", Typeface.BOLD);

        rajRegular = load(ctx, "fonts/Rajdhani-Regular.ttf", "sans-serif-condensed", Typeface.NORMAL);
        rajMedium = load(ctx, "fonts/Rajdhani-Medium.ttf", "sans-serif-condensed", Typeface.NORMAL);
        rajSemiBold = load(ctx, "fonts/Rajdhani-SemiBold.ttf", "sans-serif-condensed", Typeface.BOLD);
        rajBold = load(ctx, "fonts/Rajdhani-Bold.ttf", "sans-serif-condensed", Typeface.BOLD);

        chRegular = load(ctx, "fonts/ChakraPetch-Regular.ttf", "sans-serif", Typeface.NORMAL);
        chMedium = load(ctx, "fonts/ChakraPetch-Medium.ttf", "sans-serif", Typeface.NORMAL);
        chSemiBold = load(ctx, "fonts/ChakraPetch-SemiBold.ttf", "sans-serif", Typeface.BOLD);
        chBold = load(ctx, "fonts/ChakraPetch-Bold.ttf", "sans-serif", Typeface.BOLD);

        russoRegular = load(ctx, "fonts/RussoOne-Regular.ttf", "sans-serif", Typeface.BOLD);
        rightRegular = load(ctx, "fonts/Righteous-Regular.ttf", "sans-serif", Typeface.BOLD);

        ubRegular = load(ctx, "fonts/Ubuntu-Regular.ttf", "sans-serif", Typeface.NORMAL);
        ubMedium = load(ctx, "fonts/Ubuntu-Medium.ttf", "sans-serif-medium", Typeface.NORMAL);
        ubBold = load(ctx, "fonts/Ubuntu-Bold.ttf", "sans-serif", Typeface.BOLD);

        kanitRegular = load(ctx, "fonts/Kanit-Regular.ttf", "sans-serif", Typeface.NORMAL);
        kanitMedium = load(ctx, "fonts/Kanit-Medium.ttf", "sans-serif-medium", Typeface.NORMAL);
        kanitSemiBold = load(ctx, "fonts/Kanit-SemiBold.ttf", "sans-serif-medium", Typeface.BOLD);
        kanitBold = load(ctx, "fonts/Kanit-Bold.ttf", "sans-serif", Typeface.BOLD);

        titRegular = load(ctx, "fonts/TitilliumWeb-Regular.ttf", "sans-serif", Typeface.NORMAL);
        titSemiBold = load(ctx, "fonts/TitilliumWeb-SemiBold.ttf", "sans-serif-medium", Typeface.BOLD);
        titBold = load(ctx, "fonts/TitilliumWeb-Bold.ttf", "sans-serif", Typeface.BOLD);

        firaRegular = load(ctx, "fonts/FiraSans-Regular.ttf", "sans-serif", Typeface.NORMAL);
        firaMedium = load(ctx, "fonts/FiraSans-Medium.ttf", "sans-serif-medium", Typeface.NORMAL);
        firaSemiBold = load(ctx, "fonts/FiraSans-SemiBold.ttf", "sans-serif-medium", Typeface.BOLD);
        firaBold = load(ctx, "fonts/FiraSans-Bold.ttf", "sans-serif", Typeface.BOLD);

        promptRegular = load(ctx, "fonts/Prompt-Regular.ttf", "sans-serif", Typeface.NORMAL);
        promptMedium = load(ctx, "fonts/Prompt-Medium.ttf", "sans-serif-medium", Typeface.NORMAL);
        promptSemiBold = load(ctx, "fonts/Prompt-SemiBold.ttf", "sans-serif-medium", Typeface.BOLD);
        promptBold = load(ctx, "fonts/Prompt-Bold.ttf", "sans-serif", Typeface.BOLD);

        baiRegular = load(ctx, "fonts/BaiJamjuree-Regular.ttf", "sans-serif", Typeface.NORMAL);
        baiMedium = load(ctx, "fonts/BaiJamjuree-Medium.ttf", "sans-serif-medium", Typeface.NORMAL);
        baiSemiBold = load(ctx, "fonts/BaiJamjuree-SemiBold.ttf", "sans-serif-medium", Typeface.BOLD);
        baiBold = load(ctx, "fonts/BaiJamjuree-Bold.ttf", "sans-serif", Typeface.BOLD);

        audioRegular = load(ctx, "fonts/Audiowide-Regular.ttf", "sans-serif", Typeface.BOLD);
    }

    private static Typeface load(Context ctx, String asset, String fallbackFamily, int style) {
        try {
            return Typeface.createFromAsset(ctx.getAssets(), asset);
        } catch (Exception e) {
            return Typeface.create(fallbackFamily, style);
        }
    }

    public static String sanitizeStyle(String style) {
        if (style == null) return STYLE_IOS_BOLD;
        for (String s : ALL_STYLES) {
            if (s.equals(style)) return s;
        }
        return STYLE_IOS_BOLD;
    }

    public static void setStyle(String style) {
        activeStyle = sanitizeStyle(style);
    }

    public static String getStyle() {
        return activeStyle;
    }

    public static String getDisplayName(String style) {
        String s = sanitizeStyle(style);
        for (int i = 0; i < ALL_STYLES.length; i++) {
            if (ALL_STYLES[i].equals(s)) return STYLE_NAMES[i];
        }
        return STYLE_NAMES[0];
    }

    public static boolean isIosBold() {
        return STYLE_IOS_BOLD.equals(activeStyle);
    }

    public static boolean usesBoldWeight() {
        return STYLE_IOS_BOLD.equals(activeStyle)
                || STYLE_POPPINS.equals(activeStyle)
                || STYLE_CONDENSED.equals(activeStyle)
                || STYLE_BEBAS.equals(activeStyle)
                || STYLE_RAJDHANI.equals(activeStyle)
                || STYLE_CHAKRA.equals(activeStyle)
                || STYLE_RUSSO.equals(activeStyle)
                || STYLE_RIGHTEOUS.equals(activeStyle)
                || STYLE_UBUNTU.equals(activeStyle)
                || STYLE_KANIT.equals(activeStyle)
                || STYLE_TITILLIUM.equals(activeStyle)
                || STYLE_FIRA.equals(activeStyle)
                || STYLE_PROMPT.equals(activeStyle)
                || STYLE_BAI.equals(activeStyle)
                || STYLE_AUDIOWIDE.equals(activeStyle);
    }

    public static float heroSizeSp(int steps) {
        switch (activeStyle) {
            case STYLE_BEBAS:
                return steps >= 100000 ? 78f : steps >= 10000 ? 102f : 126f;
            case STYLE_CONDENSED:
                return steps >= 100000 ? 74f : steps >= 10000 ? 96f : 118f;
            case STYLE_RAJDHANI:
                return steps >= 100000 ? 66f : steps >= 10000 ? 86f : 108f;
            case STYLE_CHAKRA:
                return steps >= 100000 ? 52f : steps >= 10000 ? 66f : 88f;
            case STYLE_RUSSO:
                return steps >= 100000 ? 50f : steps >= 10000 ? 62f : 84f;
            case STYLE_RIGHTEOUS:
                return steps >= 100000 ? 52f : steps >= 10000 ? 66f : 88f;
            case STYLE_UBUNTU:
                return steps >= 100000 ? 56f : steps >= 10000 ? 72f : 94f;
            case STYLE_KANIT:
                return steps >= 100000 ? 52f : steps >= 10000 ? 66f : 88f;
            case STYLE_TITILLIUM:
                return steps >= 100000 ? 58f : steps >= 10000 ? 74f : 98f;
            case STYLE_FIRA:
                return steps >= 100000 ? 56f : steps >= 10000 ? 72f : 94f;
            case STYLE_PROMPT:
                return steps >= 100000 ? 50f : steps >= 10000 ? 64f : 84f;
            case STYLE_BAI:
                return steps >= 100000 ? 52f : steps >= 10000 ? 66f : 88f;
            case STYLE_AUDIOWIDE:
                return steps >= 100000 ? 44f : steps >= 10000 ? 54f : 72f;
            case STYLE_MONO:
                return steps >= 100000 ? 48f : steps >= 10000 ? 60f : 80f;
            case STYLE_SERIF:
                return steps >= 100000 ? 52f : steps >= 10000 ? 66f : 88f;
            case STYLE_POPPINS:
                return steps >= 100000 ? 54f : steps >= 10000 ? 68f : 90f;
            case STYLE_GOOGLE_SANS:
                return steps >= 100000 ? 64f : steps >= 10000 ? 80f : 104f;
            case STYLE_IOS_BOLD:
            default:
                return steps >= 100000 ? 58f : steps >= 10000 ? 74f : 98f;
        }
    }

    public static Typeface heroFor(String style) {
        String s = sanitizeStyle(style);
        switch (s) {
            case STYLE_GOOGLE_SANS: return gsLight != null ? gsLight : Typeface.DEFAULT;
            case STYLE_POPPINS: return popBold != null ? popBold : Typeface.DEFAULT_BOLD;
            case STYLE_CONDENSED: return bcBold != null ? bcBold : Typeface.DEFAULT_BOLD;
            case STYLE_BEBAS: return bebasRegular != null ? bebasRegular : Typeface.DEFAULT_BOLD;
            case STYLE_MONO: return monoBold != null ? monoBold : Typeface.MONOSPACE;
            case STYLE_SERIF: return serifBold != null ? serifBold : Typeface.SERIF;
            case STYLE_RAJDHANI: return rajBold != null ? rajBold : Typeface.DEFAULT_BOLD;
            case STYLE_CHAKRA: return chBold != null ? chBold : Typeface.DEFAULT_BOLD;
            case STYLE_RUSSO: return russoRegular != null ? russoRegular : Typeface.DEFAULT_BOLD;
            case STYLE_RIGHTEOUS: return rightRegular != null ? rightRegular : Typeface.DEFAULT_BOLD;
            case STYLE_UBUNTU: return ubBold != null ? ubBold : Typeface.DEFAULT_BOLD;
            case STYLE_KANIT: return kanitBold != null ? kanitBold : Typeface.DEFAULT_BOLD;
            case STYLE_TITILLIUM: return titBold != null ? titBold : Typeface.DEFAULT_BOLD;
            case STYLE_FIRA: return firaBold != null ? firaBold : Typeface.DEFAULT_BOLD;
            case STYLE_PROMPT: return promptBold != null ? promptBold : Typeface.DEFAULT_BOLD;
            case STYLE_BAI: return baiBold != null ? baiBold : Typeface.DEFAULT_BOLD;
            case STYLE_AUDIOWIDE: return audioRegular != null ? audioRegular : Typeface.DEFAULT_BOLD;
            case STYLE_IOS_BOLD:
            default: return ioBold != null ? ioBold : Typeface.DEFAULT_BOLD;
        }
    }

    public static Typeface regularFor(String style) {
        String s = sanitizeStyle(style);
        switch (s) {
            case STYLE_GOOGLE_SANS: return gsRegular != null ? gsRegular : Typeface.DEFAULT;
            case STYLE_POPPINS: return popRegular != null ? popRegular : Typeface.DEFAULT;
            case STYLE_CONDENSED: return bcRegular != null ? bcRegular : Typeface.DEFAULT;
            case STYLE_BEBAS: return bcMedium != null ? bcMedium : Typeface.DEFAULT;
            case STYLE_MONO: return monoRegular != null ? monoRegular : Typeface.MONOSPACE;
            case STYLE_SERIF: return serifRegular != null ? serifRegular : Typeface.SERIF;
            case STYLE_RAJDHANI: return rajMedium != null ? rajMedium : Typeface.DEFAULT;
            case STYLE_CHAKRA: return chRegular != null ? chRegular : Typeface.DEFAULT;
            case STYLE_RUSSO: return chMedium != null ? chMedium : Typeface.DEFAULT;
            case STYLE_RIGHTEOUS: return popMedium != null ? popMedium : Typeface.DEFAULT;
            case STYLE_UBUNTU: return ubRegular != null ? ubRegular : Typeface.DEFAULT;
            case STYLE_KANIT: return kanitRegular != null ? kanitRegular : Typeface.DEFAULT;
            case STYLE_TITILLIUM: return titRegular != null ? titRegular : Typeface.DEFAULT;
            case STYLE_FIRA: return firaRegular != null ? firaRegular : Typeface.DEFAULT;
            case STYLE_PROMPT: return promptRegular != null ? promptRegular : Typeface.DEFAULT;
            case STYLE_BAI: return baiRegular != null ? baiRegular : Typeface.DEFAULT;
            case STYLE_AUDIOWIDE: return baiRegular != null ? baiRegular : Typeface.DEFAULT;
            case STYLE_IOS_BOLD:
            default: return ioRegular != null ? ioRegular : Typeface.DEFAULT;
        }
    }

    public static Typeface hero() {
        return heroFor(activeStyle);
    }

    public static Typeface extraLight() {
        switch (activeStyle) {
            case STYLE_GOOGLE_SANS: return gsExtraLight != null ? gsExtraLight : light();
            case STYLE_POPPINS: return popRegular != null ? popRegular : Typeface.DEFAULT;
            case STYLE_CONDENSED: return bcLight != null ? bcLight : Typeface.DEFAULT;
            case STYLE_BEBAS: return bcRegular != null ? bcRegular : Typeface.DEFAULT;
            case STYLE_MONO: return monoRegular != null ? monoRegular : Typeface.MONOSPACE;
            case STYLE_SERIF: return serifRegular != null ? serifRegular : Typeface.SERIF;
            case STYLE_RAJDHANI: return rajRegular != null ? rajRegular : Typeface.DEFAULT;
            case STYLE_CHAKRA: return chRegular != null ? chRegular : Typeface.DEFAULT;
            case STYLE_RUSSO: return chRegular != null ? chRegular : Typeface.DEFAULT;
            case STYLE_RIGHTEOUS: return popRegular != null ? popRegular : Typeface.DEFAULT;
            case STYLE_UBUNTU: return ubRegular != null ? ubRegular : Typeface.DEFAULT;
            case STYLE_KANIT: return kanitRegular != null ? kanitRegular : Typeface.DEFAULT;
            case STYLE_TITILLIUM: return titRegular != null ? titRegular : Typeface.DEFAULT;
            case STYLE_FIRA: return firaRegular != null ? firaRegular : Typeface.DEFAULT;
            case STYLE_PROMPT: return promptRegular != null ? promptRegular : Typeface.DEFAULT;
            case STYLE_BAI: return baiRegular != null ? baiRegular : Typeface.DEFAULT;
            case STYLE_AUDIOWIDE: return baiRegular != null ? baiRegular : Typeface.DEFAULT;
            case STYLE_IOS_BOLD:
            default: return ioRegular != null ? ioRegular : Typeface.DEFAULT;
        }
    }

    public static Typeface thin() {
        return hero();
    }

    public static Typeface light() {
        switch (activeStyle) {
            case STYLE_GOOGLE_SANS: return gsLight != null ? gsLight : Typeface.DEFAULT;
            case STYLE_POPPINS: return popMedium != null ? popMedium : Typeface.DEFAULT;
            case STYLE_CONDENSED: return bcRegular != null ? bcRegular : Typeface.DEFAULT;
            case STYLE_BEBAS: return bcMedium != null ? bcMedium : Typeface.DEFAULT;
            case STYLE_MONO: return monoRegular != null ? monoRegular : Typeface.MONOSPACE;
            case STYLE_SERIF: return serifRegular != null ? serifRegular : Typeface.SERIF;
            case STYLE_RAJDHANI: return rajMedium != null ? rajMedium : Typeface.DEFAULT;
            case STYLE_CHAKRA: return chRegular != null ? chRegular : Typeface.DEFAULT;
            case STYLE_RUSSO: return chMedium != null ? chMedium : Typeface.DEFAULT;
            case STYLE_RIGHTEOUS: return popMedium != null ? popMedium : Typeface.DEFAULT;
            case STYLE_UBUNTU: return ubRegular != null ? ubRegular : Typeface.DEFAULT;
            case STYLE_KANIT: return kanitRegular != null ? kanitRegular : Typeface.DEFAULT;
            case STYLE_TITILLIUM: return titRegular != null ? titRegular : Typeface.DEFAULT;
            case STYLE_FIRA: return firaRegular != null ? firaRegular : Typeface.DEFAULT;
            case STYLE_PROMPT: return promptRegular != null ? promptRegular : Typeface.DEFAULT;
            case STYLE_BAI: return baiRegular != null ? baiRegular : Typeface.DEFAULT;
            case STYLE_AUDIOWIDE: return baiRegular != null ? baiRegular : Typeface.DEFAULT;
            case STYLE_IOS_BOLD:
            default: return ioMedium != null ? ioMedium : Typeface.DEFAULT;
        }
    }

    public static Typeface regular() {
        return regularFor(activeStyle);
    }

    public static Typeface medium() {
        switch (activeStyle) {
            case STYLE_GOOGLE_SANS: return gsMedium != null ? gsMedium : Typeface.DEFAULT;
            case STYLE_POPPINS: return popSemiBold != null ? popSemiBold : Typeface.DEFAULT_BOLD;
            case STYLE_CONDENSED: return bcSemiBold != null ? bcSemiBold : Typeface.DEFAULT_BOLD;
            case STYLE_BEBAS: return bcSemiBold != null ? bcSemiBold : Typeface.DEFAULT_BOLD;
            case STYLE_MONO: return monoMedium != null ? monoMedium : Typeface.MONOSPACE;
            case STYLE_SERIF: return serifMedium != null ? serifMedium : Typeface.SERIF;
            case STYLE_RAJDHANI: return rajSemiBold != null ? rajSemiBold : Typeface.DEFAULT_BOLD;
            case STYLE_CHAKRA: return chSemiBold != null ? chSemiBold : Typeface.DEFAULT_BOLD;
            case STYLE_RUSSO: return chSemiBold != null ? chSemiBold : Typeface.DEFAULT_BOLD;
            case STYLE_RIGHTEOUS: return popSemiBold != null ? popSemiBold : Typeface.DEFAULT_BOLD;
            case STYLE_UBUNTU: return ubMedium != null ? ubMedium : Typeface.DEFAULT;
            case STYLE_KANIT: return kanitMedium != null ? kanitMedium : Typeface.DEFAULT;
            case STYLE_TITILLIUM: return titSemiBold != null ? titSemiBold : Typeface.DEFAULT_BOLD;
            case STYLE_FIRA: return firaMedium != null ? firaMedium : Typeface.DEFAULT;
            case STYLE_PROMPT: return promptMedium != null ? promptMedium : Typeface.DEFAULT;
            case STYLE_BAI: return baiMedium != null ? baiMedium : Typeface.DEFAULT;
            case STYLE_AUDIOWIDE: return baiSemiBold != null ? baiSemiBold : Typeface.DEFAULT_BOLD;
            case STYLE_IOS_BOLD:
            default: return ioSemiBold != null ? ioSemiBold : Typeface.DEFAULT_BOLD;
        }
    }

    public static Typeface bold() {
        switch (activeStyle) {
            case STYLE_GOOGLE_SANS: return gsBold != null ? gsBold : Typeface.DEFAULT_BOLD;
            case STYLE_POPPINS: return popBold != null ? popBold : Typeface.DEFAULT_BOLD;
            case STYLE_CONDENSED: return bcBold != null ? bcBold : Typeface.DEFAULT_BOLD;
            case STYLE_BEBAS: return bebasRegular != null ? bebasRegular : Typeface.DEFAULT_BOLD;
            case STYLE_MONO: return monoBold != null ? monoBold : Typeface.MONOSPACE;
            case STYLE_SERIF: return serifBold != null ? serifBold : Typeface.SERIF;
            case STYLE_RAJDHANI: return rajBold != null ? rajBold : Typeface.DEFAULT_BOLD;
            case STYLE_CHAKRA: return chBold != null ? chBold : Typeface.DEFAULT_BOLD;
            case STYLE_RUSSO: return russoRegular != null ? russoRegular : Typeface.DEFAULT_BOLD;
            case STYLE_RIGHTEOUS: return rightRegular != null ? rightRegular : Typeface.DEFAULT_BOLD;
            case STYLE_UBUNTU: return ubBold != null ? ubBold : Typeface.DEFAULT_BOLD;
            case STYLE_KANIT: return kanitBold != null ? kanitBold : Typeface.DEFAULT_BOLD;
            case STYLE_TITILLIUM: return titBold != null ? titBold : Typeface.DEFAULT_BOLD;
            case STYLE_FIRA: return firaBold != null ? firaBold : Typeface.DEFAULT_BOLD;
            case STYLE_PROMPT: return promptBold != null ? promptBold : Typeface.DEFAULT_BOLD;
            case STYLE_BAI: return baiBold != null ? baiBold : Typeface.DEFAULT_BOLD;
            case STYLE_AUDIOWIDE: return audioRegular != null ? audioRegular : Typeface.DEFAULT_BOLD;
            case STYLE_IOS_BOLD:
            default: return ioBold != null ? ioBold : Typeface.DEFAULT_BOLD;
        }
    }
}
