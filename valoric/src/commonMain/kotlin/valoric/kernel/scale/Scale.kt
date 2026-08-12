package valoric.kernel.scale

import valoric.kernel.ir.Ir

/**
 * Valoric design-token scale — the portable style algebra. Faithful translation
 * of the reference kernel/scale/Scale.hx.
 *
 * A [Style] is a value: every write returns a new record, never a mutated one.
 * The style vocabulary lives in [Scale.props] — one row per algebra property,
 * carrying its closed member list and its reader/writer over [Style]. Emission,
 * the inspector, and the edit path are three renderings of that one table.
 *
 * The numeric token tables ([SPACE_PX], [RADIUS_PX], [MOTION_MS], [STEP_SIZE],
 * [STEP_LINE]) are reachable only through the refusal renderers — no public
 * declaration exposes a number.
 */

// Semantic color roles ONLY — ramps and hex are unrepresentable.
enum class ColorRole {
    CrSurfaceDesk, CrTextPrimary, CrGrammar, CrGrammarSoft,
    CrGolem, CrGolemSoft, CrAlive, CrAliveSoft, CrRefusal, CrRefusalSoft
}

// Tone ladders. Members are exactly the keys their ramp defines in
// ds/tokens.json, so a tone the design system lacks does not compile and needs
// no gate, refusal path, or runtime check. `rank` is the position within the
// ramp (ascending), `level` is the ramp key (the digits of the constructor).
enum class InkTone(val rank: Int, val level: Int) {
    Ik30(0, 30), Ik50(1, 50), Ik70(2, 70), Ik100(3, 100)
}

enum class PaperTone(val rank: Int, val level: Int) {
    Pa0(0, 0), Pa10(1, 10), Pa20(2, 20), Pa30(3, 30), Pa40(4, 40), Pa50(5, 50)
}

enum class BlueTone(val rank: Int, val level: Int) {
    Bl10(0, 10), Bl20(1, 20), Bl40(2, 40), Bl60(3, 60), Bl70(4, 70), Bl80(5, 80)
}

enum class AmberTone(val rank: Int, val level: Int) {
    Am10(0, 10), Am20(1, 20), Am40(2, 40), Am60(3, 60), Am70(4, 70)
}

enum class GreenTone(val rank: Int, val level: Int) {
    Gr10(0, 10), Gr20(1, 20), Gr60(2, 60), Gr70(3, 70)
}

enum class RedTone(val rank: Int, val level: Int) {
    Rd10(0, 10), Rd40(1, 40), Rd60(2, 60), Rd70(3, 70)
}

// Chrome marks state with a role; a creation wears a tone. Two vocabularies
// over one token file, kept apart by the type rather than by prose.
sealed class Paint {
    data class PRole(val r: ColorRole) : Paint()
    data class PInk(val t: InkTone) : Paint()
    data class PPaper(val t: PaperTone) : Paint()
    data class PBlue(val t: BlueTone) : Paint()
    data class PAmber(val t: AmberTone) : Paint()
    data class PGreen(val t: GreenTone) : Paint()
    data class PRed(val t: RedTone) : Paint()
}

// Ladder order ascending, per family. Names map to ds/tokens.json type keys.
// Ts0..Ts4 is the chrome register; Ts5..Ts7 is the display register a
// document sets a hero line in. The chrome-neutrality gate refuses the display
// steps in ui/, so the editorial/chrome split is a compile error rather than a
// convention.
enum class TypeStep {
    TsM2, TsM1, Ts0, Ts1, Ts2, Ts3, Ts4, Ts5, Ts6, Ts7,
    TsMonoM2, TsMonoM1, TsMono0
}

enum class Radius { RaS, RaM, RaL, RaFull }
enum class Motion { MoFast, MoBase, MoSlow }

// A rule and a brutalist frame are one property at two ranks.
enum class Stroke { SkHair, SkThin, SkThick }

// Three blurred elevations plus one hard offset; a blurred shadow cannot
// express an offset frame, and an offset cannot express depth.
enum class Elev { ElSoft, ElMid, ElDeep, ElHard }

enum class Measure { MeNarrow, MeText, MeWide, MeFull }

// One property for both axes: a centred block whose text stays left-aligned
// is a defect nobody intends.
enum class Align { AlStart, AlCenter, AlEnd }

enum class Family { FaSans, FaSerif, FaMono }
enum class Weight { WtLight, WtBook, WtMed, WtBold, WtBlack }
enum class Track { TkTight, TkFlat, TkWide }

data class Border(val w: Stroke, val p: Paint)

// Uniform property algebra (canon 4); every field optional via null, never via
// a sentinel member. All-null is the default so a bare node literal carries no
// style and serializes without one.
data class Style(
    val align: Align? = null,
    val bg: Paint? = null,
    val border: Border? = null,
    val family: Family? = null,
    val fg: Paint? = null,
    val measure: Measure? = null,
    val motion: Motion? = null,
    val pad: Ir.SpaceRank? = null,
    val radius: Radius? = null,
    val shadow: Elev? = null,
    val step: TypeStep? = null,
    val track: Track? = null,
    val weight: Weight? = null
)

// One property of the style algebra, as data: its name, its closed member list,
// and the pair of maps between Style and a member name. `set` answers null on a
// word the scale does not carry — the refusal is the reader's.
data class Prop(
    val name: String,
    val opts: List<String>,
    val get: (Style) -> String,
    val set: (Style, String) -> Style?
)

object Scale {
    val roles: List<ColorRole> = listOf(
        ColorRole.CrSurfaceDesk, ColorRole.CrTextPrimary, ColorRole.CrGrammar, ColorRole.CrGrammarSoft,
        ColorRole.CrGolem, ColorRole.CrGolemSoft, ColorRole.CrAlive, ColorRole.CrAliveSoft,
        ColorRole.CrRefusal, ColorRole.CrRefusalSoft
    )
    val steps: List<TypeStep> = listOf(
        TypeStep.TsM2, TypeStep.TsM1, TypeStep.Ts0, TypeStep.Ts1, TypeStep.Ts2, TypeStep.Ts3,
        TypeStep.Ts4, TypeStep.Ts5, TypeStep.Ts6, TypeStep.Ts7,
        TypeStep.TsMonoM2, TypeStep.TsMonoM1, TypeStep.TsMono0
    )
    val radii: List<Radius> = listOf(Radius.RaS, Radius.RaM, Radius.RaL, Radius.RaFull)
    val motions: List<Motion> = listOf(Motion.MoFast, Motion.MoBase, Motion.MoSlow)
    // The chrome register: what ui/ may set. Ts5..Ts7 are editorial.
    val chromeSteps: List<TypeStep> = listOf(
        TypeStep.TsM2, TypeStep.TsM1, TypeStep.Ts0, TypeStep.Ts1, TypeStep.Ts2,
        TypeStep.TsMonoM2, TypeStep.TsMonoM1, TypeStep.TsMono0
    )
    val strokes: List<Stroke> = listOf(Stroke.SkHair, Stroke.SkThin, Stroke.SkThick)
    val elevs: List<Elev> = listOf(Elev.ElSoft, Elev.ElMid, Elev.ElDeep, Elev.ElHard)
    val measures: List<Measure> = listOf(Measure.MeNarrow, Measure.MeText, Measure.MeWide, Measure.MeFull)
    val aligns: List<Align> = listOf(Align.AlStart, Align.AlCenter, Align.AlEnd)
    val families: List<Family> = listOf(Family.FaSans, Family.FaSerif, Family.FaMono)
    val weights: List<Weight> = listOf(Weight.WtLight, Weight.WtBook, Weight.WtMed, Weight.WtBold, Weight.WtBlack)
    val tracks: List<Track> = listOf(Track.TkTight, Track.TkFlat, Track.TkWide)

    // Space-rank vocabulary + names live in Ir.kt (SpaceRank enum); the kernel
    // exposes rankName/readRank/ranks there, so Scale references them locally.
    private val ranks: List<Ir.SpaceRank> = listOf(
        Ir.SpaceRank.Micro, Ir.SpaceRank.Inline, Ir.SpaceRank.Within, Ir.SpaceRank.GroupPad,
        Ir.SpaceRank.Between, Ir.SpaceRank.Sections, Ir.SpaceRank.Page
    )

    private fun rankName(r: Ir.SpaceRank): String = when (r) {
        Ir.SpaceRank.Micro -> "micro"
        Ir.SpaceRank.Inline -> "inline"
        Ir.SpaceRank.Within -> "within-group"
        Ir.SpaceRank.GroupPad -> "group-pad"
        Ir.SpaceRank.Between -> "between-groups"
        Ir.SpaceRank.Sections -> "between-sections"
        Ir.SpaceRank.Page -> "page"
    }

    private fun readRank(s: String): Ir.SpaceRank? = when (s) {
        "micro" -> Ir.SpaceRank.Micro
        "inline" -> Ir.SpaceRank.Inline
        "within-group" -> Ir.SpaceRank.Within
        "group-pad" -> Ir.SpaceRank.GroupPad
        "between-groups" -> Ir.SpaceRank.Between
        "between-sections" -> Ir.SpaceRank.Sections
        "page" -> Ir.SpaceRank.Page
        else -> null
    }

    // The private numeric token tables — normative ds/tokens.json values at
    // 2026-07-27, cross-checked by the gate. Reachable only through refusal
    // rendering; no public declaration exposes a number.
    private val SPACE_PX = listOf(2, 4, 8, 12, 16, 32, 64) // ranks order
    private val RADIUS_PX = listOf(2, 4, 6, 999)           // radii order
    private val MOTION_MS = listOf(80, 150, 240)           // motions order
    private val STEP_SIZE = listOf(9, 11, 13, 12, 14, 18, 24, 32, 48, 72, 9, 10, 12) // steps order
    private val STEP_LINE = listOf(12, 16, 20, 16, 20, 24, 32, 40, 56, 76, 12, 16, 20)

    // Composition closure — the ONLY style derivations in the kernel. Each is
    // pure and total, enum -> same enum, saturating at ladder ends.

    fun tighter(r: Ir.SpaceRank): Ir.SpaceRank = when (r) {
        Ir.SpaceRank.Micro -> Ir.SpaceRank.Micro
        Ir.SpaceRank.Inline -> Ir.SpaceRank.Micro
        Ir.SpaceRank.Within -> Ir.SpaceRank.Inline
        Ir.SpaceRank.GroupPad -> Ir.SpaceRank.Within
        Ir.SpaceRank.Between -> Ir.SpaceRank.GroupPad
        Ir.SpaceRank.Sections -> Ir.SpaceRank.Between
        Ir.SpaceRank.Page -> Ir.SpaceRank.Sections
    }

    fun looser(r: Ir.SpaceRank): Ir.SpaceRank = when (r) {
        Ir.SpaceRank.Micro -> Ir.SpaceRank.Inline
        Ir.SpaceRank.Inline -> Ir.SpaceRank.Within
        Ir.SpaceRank.Within -> Ir.SpaceRank.GroupPad
        Ir.SpaceRank.GroupPad -> Ir.SpaceRank.Between
        Ir.SpaceRank.Between -> Ir.SpaceRank.Sections
        Ir.SpaceRank.Sections -> Ir.SpaceRank.Page
        Ir.SpaceRank.Page -> Ir.SpaceRank.Page
    }

    // Ladder position within the step's family, never the pixel value: the
    // type ladder is a role ladder (spec header, NOTES N2).
    fun smaller(s: TypeStep): TypeStep = when (s) {
        TypeStep.TsM2 -> TypeStep.TsM2
        TypeStep.TsM1 -> TypeStep.TsM2
        TypeStep.Ts0 -> TypeStep.TsM1
        TypeStep.Ts1 -> TypeStep.Ts0
        TypeStep.Ts2 -> TypeStep.Ts1
        TypeStep.Ts3 -> TypeStep.Ts2
        TypeStep.Ts4 -> TypeStep.Ts3
        TypeStep.Ts5 -> TypeStep.Ts4
        TypeStep.Ts6 -> TypeStep.Ts5
        TypeStep.Ts7 -> TypeStep.Ts6
        TypeStep.TsMonoM2 -> TypeStep.TsMonoM2
        TypeStep.TsMonoM1 -> TypeStep.TsMonoM2
        TypeStep.TsMono0 -> TypeStep.TsMonoM1
    }

    fun larger(s: TypeStep): TypeStep = when (s) {
        TypeStep.TsM2 -> TypeStep.TsM1
        TypeStep.TsM1 -> TypeStep.Ts0
        TypeStep.Ts0 -> TypeStep.Ts1
        TypeStep.Ts1 -> TypeStep.Ts2
        TypeStep.Ts2 -> TypeStep.Ts3
        TypeStep.Ts3 -> TypeStep.Ts4
        TypeStep.Ts4 -> TypeStep.Ts5
        TypeStep.Ts5 -> TypeStep.Ts6
        TypeStep.Ts6 -> TypeStep.Ts7
        TypeStep.Ts7 -> TypeStep.Ts7
        TypeStep.TsMonoM2 -> TypeStep.TsMonoM1
        TypeStep.TsMonoM1 -> TypeStep.TsMono0
        TypeStep.TsMono0 -> TypeStep.TsMono0
    }

    fun soften(c: ColorRole): ColorRole = when (c) {
        ColorRole.CrGrammar -> ColorRole.CrGrammarSoft
        ColorRole.CrGolem -> ColorRole.CrGolemSoft
        ColorRole.CrAlive -> ColorRole.CrAliveSoft
        ColorRole.CrRefusal -> ColorRole.CrRefusalSoft
        ColorRole.CrSurfaceDesk, ColorRole.CrTextPrimary,
        ColorRole.CrGrammarSoft, ColorRole.CrGolemSoft, ColorRole.CrAliveSoft, ColorRole.CrRefusalSoft -> c
    }

    // Every constructible paint, in wire order: roles first, then each ramp
    // ascending. One list feeds emission, reading, refusal text and the gates,
    // so a tone cannot exist in the type and be missing from the vocabulary.
    val paints: List<Paint> =
        roles.map { Paint.PRole(it) } +
        listOf(InkTone.Ik30, InkTone.Ik50, InkTone.Ik70, InkTone.Ik100).map { Paint.PInk(it) } +
        listOf(PaperTone.Pa0, PaperTone.Pa10, PaperTone.Pa20, PaperTone.Pa30, PaperTone.Pa40, PaperTone.Pa50).map { Paint.PPaper(it) } +
        listOf(BlueTone.Bl10, BlueTone.Bl20, BlueTone.Bl40, BlueTone.Bl60, BlueTone.Bl70, BlueTone.Bl80).map { Paint.PBlue(it) } +
        listOf(AmberTone.Am10, AmberTone.Am20, AmberTone.Am40, AmberTone.Am60, AmberTone.Am70).map { Paint.PAmber(it) } +
        listOf(GreenTone.Gr10, GreenTone.Gr20, GreenTone.Gr60, GreenTone.Gr70).map { Paint.PGreen(it) } +
        listOf(RedTone.Rd10, RedTone.Rd40, RedTone.Rd60, RedTone.Rd70).map { Paint.PRed(it) }

    // The custom property a paint references, without the leading dashes. A role
    // reads the semantic layer; a tone reads its ramp key directly.
    fun paintVar(p: Paint): String = when (p) {
        is Paint.PRole -> "semantic-${roleName(p.r)}"
        is Paint.PInk -> "ink-${p.t.level}"
        is Paint.PPaper -> "paper-${p.t.level}"
        is Paint.PBlue -> "blue-${p.t.level}"
        is Paint.PAmber -> "amber-${p.t.level}"
        is Paint.PGreen -> "green-${p.t.level}"
        is Paint.PRed -> "red-${p.t.level}"
    }

    // The wire word: a role keeps the spelling it has today, a tone is its ramp
    // key. The two sets do not collide, so one word names one paint.
    fun paintName(p: Paint): String = when (p) {
        is Paint.PRole -> roleName(p.r)
        else -> paintVar(p)
    }

    fun readPaint(s: String): Paint? = paints.firstOrNull { paintName(it) == s }

    fun badPaint(s: String): String {
        if (hexish(s)) return "\"$s\" is not a color; color is roles and ramp tones — hex is unrepresentable"
        return "\"$s\" is not a color; colors: ${paints.joinToString(", ") { paintName(it) }}"
    }

    fun roleName(c: ColorRole): String = when (c) {
        ColorRole.CrSurfaceDesk -> "surface-desk"
        ColorRole.CrTextPrimary -> "text-primary"
        ColorRole.CrGrammar -> "grammar"
        ColorRole.CrGrammarSoft -> "grammar-soft"
        ColorRole.CrGolem -> "golem"
        ColorRole.CrGolemSoft -> "golem-soft"
        ColorRole.CrAlive -> "alive"
        ColorRole.CrAliveSoft -> "alive-soft"
        ColorRole.CrRefusal -> "refusal"
        ColorRole.CrRefusalSoft -> "refusal-soft"
    }

    fun stepName(s: TypeStep): String = when (s) {
        TypeStep.TsM2 -> "_2"
        TypeStep.TsM1 -> "_1"
        TypeStep.Ts0 -> "0"
        TypeStep.Ts1 -> "1"
        TypeStep.Ts2 -> "2"
        TypeStep.Ts3 -> "3"
        TypeStep.Ts4 -> "4"
        TypeStep.Ts5 -> "5"
        TypeStep.Ts6 -> "6"
        TypeStep.Ts7 -> "7"
        TypeStep.TsMonoM2 -> "mono_2"
        TypeStep.TsMonoM1 -> "mono_1"
        TypeStep.TsMono0 -> "mono0"
    }

    fun radiusName(r: Radius): String = when (r) {
        Radius.RaS -> "s"
        Radius.RaM -> "m"
        Radius.RaL -> "l"
        Radius.RaFull -> "full"
    }

    fun motionName(m: Motion): String = when (m) {
        Motion.MoFast -> "fast"
        Motion.MoBase -> "base"
        Motion.MoSlow -> "slow"
    }

    fun strokeName(s: Stroke): String = when (s) {
        Stroke.SkHair -> "hair"
        Stroke.SkThin -> "thin"
        Stroke.SkThick -> "thick"
    }

    fun elevName(e: Elev): String = when (e) {
        Elev.ElSoft -> "1"
        Elev.ElMid -> "2"
        Elev.ElDeep -> "3"
        Elev.ElHard -> "hard"
    }

    fun measureName(m: Measure): String = when (m) {
        Measure.MeNarrow -> "narrow"
        Measure.MeText -> "text"
        Measure.MeWide -> "wide"
        Measure.MeFull -> "full"
    }

    fun alignName(a: Align): String = when (a) {
        Align.AlStart -> "start"
        Align.AlCenter -> "center"
        Align.AlEnd -> "end"
    }

    fun familyName(f: Family): String = when (f) {
        Family.FaSans -> "sans"
        Family.FaSerif -> "serif"
        Family.FaMono -> "mono"
    }

    fun weightName(w: Weight): String = when (w) {
        Weight.WtLight -> "light"
        Weight.WtBook -> "book"
        Weight.WtMed -> "med"
        Weight.WtBold -> "bold"
        Weight.WtBlack -> "black"
    }

    fun trackName(t: Track): String = when (t) {
        Track.TkTight -> "tight"
        Track.TkFlat -> "flat"
        Track.TkWide -> "wide"
    }

    fun readStroke(s: String): Stroke? = strokes.firstOrNull { strokeName(it) == s }
    fun readElev(s: String): Elev? = elevs.firstOrNull { elevName(it) == s }
    fun readMeasure(s: String): Measure? = measures.firstOrNull { measureName(it) == s }
    fun readAlign(s: String): Align? = aligns.firstOrNull { alignName(it) == s }
    fun readFamily(s: String): Family? = families.firstOrNull { familyName(it) == s }
    fun readWeight(s: String): Weight? = weights.firstOrNull { weightName(it) == s }
    fun readTrack(s: String): Track? = tracks.firstOrNull { trackName(it) == s }

    // Token-name readers in the kernel's Ir.readRank idiom: Null on unknown,
    // never a default.
    fun readRole(s: String): ColorRole? = roles.firstOrNull { roleName(it) == s }
    fun readStep(s: String): TypeStep? = steps.firstOrNull { stepName(it) == s }
    fun readRadius(s: String): Radius? = radii.firstOrNull { radiusName(it) == s }
    fun readMotion(s: String): Motion? = motions.firstOrNull { motionName(it) == s }

    // The style vocabulary as data. Every property of the algebra appears here
    // once, carrying its closed member list and its reader/writer over Style.
    // Emission, the inspector, and the edit path are three renderings of this
    // one table, so an axis added to the algebra reaches the GUI, the wire and
    // the page together — a property listed twice is the drift this removes.
    // `NONE` leads every member list: an unset property is a value like any
    // other, so a row is always a closed choice.
    const val NONE = "—"

    private data class Token(val name: String, val v: Int, val line: Int? = null)

    private fun withNone(a: List<String>): List<String> = listOf(NONE) + a

    // The standing half of a border when only the other half is being set.
    private fun ruleInk(s: Style): Paint = s.border?.p ?: Paint.PInk(InkTone.Ik30)
    private fun ruleWidth(s: Style): Stroke = s.border?.w ?: Stroke.SkHair

    val props: List<Prop> = listOf(
        Prop(name = "Fill", opts = withNone(paints.map { paintName(it) }),
            get = { s -> s.bg?.let { paintName(it) } ?: NONE },
            set = { s, v ->
                if (v == NONE) s.copy(bg = null)
                else { val p = readPaint(v); if (p == null) null else s.copy(bg = p) }
            }),
        Prop(name = "Ink", opts = withNone(paints.map { paintName(it) }),
            get = { s -> s.fg?.let { paintName(it) } ?: NONE },
            set = { s, v ->
                if (v == NONE) s.copy(fg = null)
                else { val p = readPaint(v); if (p == null) null else s.copy(fg = p) }
            }),
        // A border is a pair, so it reads as two rows over one field: setting
        // either side keeps the other at its standing value.
        Prop(name = "Rule", opts = withNone(strokes.map { strokeName(it) }),
            get = { s -> s.border?.let { strokeName(it.w) } ?: NONE },
            set = { s, v ->
                if (v == NONE) s.copy(border = null)
                else {
                    val k = readStroke(v); if (k == null) null
                    else s.copy(border = Border(w = k, p = ruleInk(s)))
                }
            }),
        Prop(name = "Tint", opts = withNone(paints.map { paintName(it) }),
            get = { s -> s.border?.let { paintName(it.p) } ?: NONE },
            set = { s, v ->
                if (v == NONE) s.copy(border = null)
                else {
                    val p = readPaint(v); if (p == null) null
                    else s.copy(border = Border(w = ruleWidth(s), p = p))
                }
            }),
        Prop(name = "Shadow", opts = withNone(elevs.map { elevName(it) }),
            get = { s -> s.shadow?.let { elevName(it) } ?: NONE },
            set = { s, v ->
                if (v == NONE) s.copy(shadow = null)
                else { val e = readElev(v); if (e == null) null else s.copy(shadow = e) }
            }),
        Prop(name = "Measure", opts = withNone(measures.map { measureName(it) }),
            get = { s -> s.measure?.let { measureName(it) } ?: NONE },
            set = { s, v ->
                if (v == NONE) s.copy(measure = null)
                else { val m = readMeasure(v); if (m == null) null else s.copy(measure = m) }
            }),
        Prop(name = "Align", opts = withNone(aligns.map { alignName(it) }),
            get = { s -> s.align?.let { alignName(it) } ?: NONE },
            set = { s, v ->
                if (v == NONE) s.copy(align = null)
                else { val a = readAlign(v); if (a == null) null else s.copy(align = a) }
            }),
        Prop(name = "Size", opts = withNone(steps.map { stepName(it) }),
            get = { s -> s.step?.let { stepName(it) } ?: NONE },
            set = { s, v ->
                if (v == NONE) s.copy(step = null)
                else { val t = readStep(v); if (t == null) null else s.copy(step = t) }
            }),
        Prop(name = "Family", opts = withNone(families.map { familyName(it) }),
            get = { s -> s.family?.let { familyName(it) } ?: NONE },
            set = { s, v ->
                if (v == NONE) s.copy(family = null)
                else { val f = readFamily(v); if (f == null) null else s.copy(family = f) }
            }),
        Prop(name = "Weight", opts = withNone(weights.map { weightName(it) }),
            get = { s -> s.weight?.let { weightName(it) } ?: NONE },
            set = { s, v ->
                if (v == NONE) s.copy(weight = null)
                else { val w = readWeight(v); if (w == null) null else s.copy(weight = w) }
            }),
        Prop(name = "Track", opts = withNone(tracks.map { trackName(it) }),
            get = { s -> s.track?.let { trackName(it) } ?: NONE },
            set = { s, v ->
                if (v == NONE) s.copy(track = null)
                else { val t = readTrack(v); if (t == null) null else s.copy(track = t) }
            }),
        Prop(name = "Pad", opts = withNone(ranks.map { rankName(it) }),
            get = { s -> s.pad?.let { rankName(it) } ?: NONE },
            set = { s, v ->
                if (v == NONE) s.copy(pad = null)
                else { val r = readRank(v); if (r == null) null else s.copy(pad = r) }
            }),
        Prop(name = "Radius", opts = withNone(radii.map { radiusName(it) }),
            get = { s -> s.radius?.let { radiusName(it) } ?: NONE },
            set = { s, v ->
                if (v == NONE) s.copy(radius = null)
                else { val r = readRadius(v); if (r == null) null else s.copy(radius = r) }
            }),
        Prop(name = "Motion", opts = withNone(motions.map { motionName(it) }),
            get = { s -> s.motion?.let { motionName(it) } ?: NONE },
            set = { s, v ->
                if (v == NONE) s.copy(motion = null)
                else { val m = readMotion(v); if (m == null) null else s.copy(motion = m) }
            })
    )

    // Emission: var() refs only. The order is declared, not alphabetical —
    // `step` writes the `font` shorthand, which resets family and weight, so
    // its overrides must follow it. Fixed order keeps emission deterministic.
    // The var names are the ones ds/Emit.hx writes into ds/valoric.css.
    fun cssOf(s: Style): String {
        val out = mutableListOf<String>()
        s.bg?.let { out.add("background-color:var(--${paintVar(it)})") }
        s.fg?.let { out.add("color:var(--${paintVar(it)})") }
        s.border?.let { out.add("border:var(--stroke-${strokeName(it.w)}) solid var(--${paintVar(it.p)})") }
        s.shadow?.let { out.add("box-shadow:var(--elev-${elevName(it)})") }
        s.measure?.let { out.add("max-width:var(--measure-${measureName(it)})") }
        // Logical keywords on both axes, so an RTL document mirrors without a
        // second authoring pass.
        s.align?.let { a ->
            val f = when (a) {
                Align.AlStart -> "flex-start"
                Align.AlCenter -> "center"
                Align.AlEnd -> "flex-end"
            }
            out.add("align-items:$f;text-align:${alignName(a)}")
        }
        s.motion?.let { out.add("transition-duration:var(--motion-${motionName(it)});transition-timing-function:var(--motion-ease)") }
        s.pad?.let { out.add("padding:var(--space-${rankName(it)})") }
        s.radius?.let { out.add("border-radius:var(--radius-${radiusName(it)})") }
        s.step?.let { out.add("font:var(--type-${stepName(it)})") }
        s.family?.let { out.add("font-family:var(--type-${familyName(it)})") }
        s.weight?.let { out.add("font-weight:var(--weight-${weightName(it)})") }
        s.track?.let { out.add("letter-spacing:var(--track-${trackName(it)})") }
        return out.joinToString(";")
    }

    // Refusal rendering — the only path to the numeric tables. Two nearest
    // tokens by absolute distance, ties toward the smaller value, printed in
    // ascending value order.
    fun offRank(n: Int): String {
        val tokens = ranks.mapIndexed { i, r -> Token(rankName(r), SPACE_PX[i]) }
        return "$n is not a space rank; nearest: ${near(tokens, n, false)}"
    }

    fun offStep(n: Int): String {
        val tokens = steps.mapIndexed { i, s -> Token(stepName(s), STEP_SIZE[i], STEP_LINE[i]) }
        return "$n is not a type step; nearest: ${near(tokens, n, true)}"
    }

    fun offRadius(n: Int): String {
        val tokens = radii.mapIndexed { i, r -> Token(radiusName(r), RADIUS_PX[i]) }
        return "$n is not a radius; nearest: ${near(tokens, n, false)}"
    }

    fun offMotion(n: Int): String {
        val tokens = motions.mapIndexed { i, m -> Token(motionName(m), MOTION_MS[i]) }
        return "$n is not a motion; nearest: ${near(tokens, n, false)}"
    }

    private fun near(all: List<Token>, n: Int, typed: Boolean): String {
        val sorted = all.sortedWith(compareBy({ kotlin.math.abs(it.v - n) }, { it.v }))
        val two = sorted.take(2).sortedBy { it.v }
        return two.joinToString(", ") { e ->
            if (typed && e.line != null) "${e.name}(${e.v}/${e.line})" else "${e.name}(${e.v})"
        }
    }

    // Unknown-name refusals list the closed set in ladder order.
    fun badRank(s: String): String =
        "\"$s\" is not a space rank; space ranks: ${ranks.joinToString(", ") { rankName(it) }}"
    fun badStep(s: String): String =
        "\"$s\" is not a type step; type steps: ${steps.joinToString(", ") { stepName(it) }}"
    fun badRadius(s: String): String =
        "\"$s\" is not a radius; radii: ${radii.joinToString(", ") { radiusName(it) }}"
    fun badMotion(s: String): String =
        "\"$s\" is not a motion; motions: ${motions.joinToString(", ") { motionName(it) }}"
    fun badStroke(s: String): String =
        "\"$s\" is not a stroke; strokes: ${strokes.joinToString(", ") { strokeName(it) }}"
    fun badElevation(s: String): String =
        "\"$s\" is not an elevation; elevations: ${elevs.joinToString(", ") { elevName(it) }}"
    fun badMeasure(s: String): String =
        "\"$s\" is not a measure; measures: ${measures.joinToString(", ") { measureName(it) }}"
    fun badAlign(s: String): String =
        "\"$s\" is not an alignment; alignments: ${aligns.joinToString(", ") { alignName(it) }}"
    fun badFamily(s: String): String =
        "\"$s\" is not a family; families: ${families.joinToString(", ") { familyName(it) }}"
    fun badWeight(s: String): String =
        "\"$s\" is not a weight; weights: ${weights.joinToString(", ") { weightName(it) }}"
    fun badTrack(s: String): String =
        "\"$s\" is not a track; tracks: ${tracks.joinToString(", ") { trackName(it) }}"

    // Hex and ramp forms carry the roles-only law; any other unknown string
    // lists the closed role set.
    fun badRole(s: String): String {
        if (hexish(s) || rampish(s)) {
            return "\"$s\" is not a color role; color is roles only — hex and ramps are unrepresentable"
        }
        return "\"$s\" is not a color role; color roles: ${roles.joinToString(", ") { roleName(it) }}"
    }

    private fun hexish(s: String): Boolean = s.isNotEmpty() && s[0] == '#'

    // <ramp>-<index>: a lowercase word, a dash, digits only.
    private fun rampish(s: String): Boolean {
        val dash = s.lastIndexOf('-')
        if (dash <= 0 || dash == s.length - 1) return false
        for (i in 0 until dash) {
            val c = s[i]; if (c < 'a' || c > 'z') return false
        }
        for (i in dash + 1 until s.length) {
            val c = s[i]; if (c < '0' || c > '9') return false
        }
        return true
    }
}
