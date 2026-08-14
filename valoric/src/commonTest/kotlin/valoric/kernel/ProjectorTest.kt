package valoric.kernel

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import valoric.kernel.ir.Ir
import valoric.kernel.project.Projector
import valoric.kernel.project.Target

class ProjectorTest {

    private fun sampleApp(): Ir.App {
        val root = Ir.Node(
            Ir.NodeId("root"),
            Ir.NodeKind.NStack(listOf(
                Ir.ChildEntry(Ir.NodeId("title"), "0", Ir.NodeKind.NText(Ir.CellId("t")),
                    Ir.Style(dir = Ir.Dir.DV, pad = Ir.SpaceRank.Inline), Ir.Role.Head, 0, 0, 320, 48),
                Ir.ChildEntry(Ir.NodeId("buy"), "1", Ir.NodeKind.NButton(Ir.CellId("b"), "Buy"),
                    Ir.Style(fill = "blue"), Ir.Role.Body, 0, 56, 120, 40),
            )),
        )
        val cells = mapOf(
            Ir.CellId("t") to Ir.Expr.XLit(Ir.Val.VStr("Valoric")),
            Ir.CellId("b") to Ir.Expr.XLit(Ir.Val.VStr("Buy")),
        )
        return Ir.App(1, cells, emptyMap(), root, 1L)
    }

    @Test
    fun projectsAllTargets() {
        val files = Projector.project(sampleApp(), Target.COMBOS["all"]!!, "Demo Doc")
        assertEquals(Target.entries.size, files.size)
        files.forEach { assertTrue(it.content.isNotEmpty(), "${it.target} must emit non-empty source") }
    }

    @Test
    fun litDefinesCustomElement() {
        val lit = Projector.project(sampleApp(), setOf(Target.LIT), "demo-doc").single()
        assertTrue(lit.content.contains("customElements.define('vlc-demo-doc'"), "registers the element")
        assertTrue(lit.content.contains("from 'lit'"), "imports lit")
    }

    @Test
    fun vanillaHasNoDependencies() {
        val js = Projector.project(sampleApp(), setOf(Target.JS), "demo-doc").single()
        assertTrue(!js.content.contains("from 'lit'"), "vanilla must not import lit")
        assertTrue(js.content.contains("attachShadow"), "uses shadow dom")
    }

    @Test
    fun nanostoreEmitsAtoms() {
        val ns = Projector.project(sampleApp(), setOf(Target.NANOSTORE), "demo-doc").single()
        assertTrue(ns.content.contains("\$tAtom"), "emits atom for cell t")
        assertTrue(ns.content.contains("from 'nanostores'"), "imports nanostores")
    }

    @Test
    fun cssEmitsTokensAndDarkMode() {
        val css = Projector.project(sampleApp(), setOf(Target.CSS), "demo-doc").single()
        assertTrue(css.content.contains("--vlc-accent"), "emits design tokens")
        assertTrue(css.content.contains("prefers-color-scheme: dark"), "carries dark mode")
    }

    @Test
    fun jsonEmitsCanonicalIr() {
        val json = Projector.project(sampleApp(), setOf(Target.JSON), "demo-doc").single()
        assertTrue(json.content.contains("\"v\": 1"), "emits version")
        assertTrue(json.content.contains("\"Valoric\""), "emits resolved cell value")
    }

    @Test
    fun comboWebIsDeterministic() {
        val a = Projector.project(sampleApp(), Target.COMBOS["web"]!!, "demo")
        val b = Projector.project(sampleApp(), Target.COMBOS["web"]!!, "demo")
        assertEquals(a.map { it.content }, b.map { it.content }, "same IR + combo => identical output")
    }

    @Test
    fun slugSanitizesName() {
        val files = Projector.project(sampleApp(), setOf(Target.LIT), "My Cool Doc!")
        assertTrue(files.first().path.startsWith("my-cool-doc"), "stems are slugified")
    }
}
