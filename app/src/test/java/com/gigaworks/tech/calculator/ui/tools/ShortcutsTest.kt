package com.gigaworks.tech.calculator.ui.tools

import com.gigaworks.tech.calculator.BuildConfig
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.w3c.dom.Element
import java.io.File
import javax.xml.parsers.DocumentBuilderFactory

/** Nothing else notices when shortcuts.xml names a class, package or tool that has changed. */
class ShortcutsTest {

    private val shortcuts = DocumentBuilderFactory.newInstance().newDocumentBuilder()
        .parse(File("src/main/res/xml/shortcuts.xml")).documentElement.children("shortcut")

    private fun Element.children(tag: String): List<Element> {
        val nodes = getElementsByTagName(tag)
        return (0 until nodes.length).map { nodes.item(it) as Element }
    }

    @Test
    fun `launchers can show every shortcut`() {
        assertEquals(4, shortcuts.size)
        assertEquals(4, shortcuts.distinctBy { it.getAttribute("android:shortcutId") }.size)
    }

    @Test
    fun `every intent opens a class of this app`() {
        shortcuts.flatMap { it.children("intent") }.forEach {
            assertEquals(BuildConfig.APPLICATION_ID, it.getAttribute("android:targetPackage"))
            val name = it.getAttribute("android:targetClass")
            val path = "src/main/java/" + name.replace('.', '/') + ".kt"
            assertTrue(name, File(path).exists())
        }
    }

    @Test
    fun `number tools get a tool with fields`() {
        val tools = shortcuts.map { it.children("intent").last() }
            .filter { it.getAttribute("android:targetClass").endsWith("NumberToolActivity") }
            .map { intent ->
                intent.children("extra")
                    .single { it.getAttribute("android:name") == NumberToolActivity.EXTRA_TOOL }
                    .getAttribute("android:value")
            }
        assertEquals(listOf(Tool.SPLIT_BILL, Tool.DISCOUNT, Tool.LOAN), tools.map(Tool::valueOf))
        assertTrue(tools.all { Tool.valueOf(it).fields.isNotEmpty() })
    }
}
