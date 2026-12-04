package com.innovify.skillswap

import com.innovify.skillswap.shared.application.Texts
import org.w3c.dom.Element
import java.io.File
import java.util.Locale
import javax.xml.parsers.DocumentBuilderFactory

/**
 * Texts read straight from the string resources of the app, so the label tests check the real English
 * (res/values) and Latin American Spanish (res/values-b+es+419) wording without a device.
 */
class ResourceTexts(private val folder: String) : Texts {

    val strings = mutableMapOf<String, String>()
    val plurals = mutableMapOf<String, Map<String, String>>()

    init {
        val file = listOf("src/main/res/$folder/strings.xml", "app/src/main/res/$folder/strings.xml")
            .map(::File).first { it.exists() }
        val root = DocumentBuilderFactory.newInstance().newDocumentBuilder().parse(file).documentElement
        val stringNodes = root.getElementsByTagName("string")
        for (i in 0 until stringNodes.length) {
            val node = stringNodes.item(i) as Element
            strings[node.getAttribute("name")] = unescape(node.textContent)
        }
        val pluralNodes = root.getElementsByTagName("plurals")
        for (i in 0 until pluralNodes.length) {
            val node = pluralNodes.item(i) as Element
            val items = node.getElementsByTagName("item")
            plurals[node.getAttribute("name")] = (0 until items.length).associate {
                val item = items.item(it) as Element
                item.getAttribute("quantity") to unescape(item.textContent)
            }
        }
    }

    // A translation may omit app_name and the other non-translatable texts: they come from res/values.
    private val fallback: ResourceTexts? = if (folder == "values") null else english

    override fun get(id: Int, vararg args: Any): String {
        val name = nameOf(id, R.string::class.java)
        val text = strings[name] ?: fallback?.strings?.get(name) ?: error("Missing string $name in $folder")
        return String.format(Locale.US, text, *args)
    }

    override fun plural(id: Int, count: Int, vararg args: Any): String {
        val name = nameOf(id, R.plurals::class.java)
        val forms = plurals[name] ?: error("Missing plurals $name")
        val text = (if (count == 1) forms["one"] else forms["other"]) ?: forms.getValue("other")
        return String.format(Locale.US, text, *args)
    }

    private fun nameOf(id: Int, type: Class<*>): String =
        type.fields.first { it.getInt(null) == id }.name

    private fun unescape(raw: String): String =
        raw.trim().removeSurrounding("\"").replace("\\'", "'").replace("\\\"", "\"").replace("\\n", "\n")

    companion object {
        val english by lazy { ResourceTexts("values") }
        val spanish by lazy { ResourceTexts("values-b+es+419") }
    }
}
