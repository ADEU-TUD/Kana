package io.github.thepytales.llmhub.docs

import java.io.File

/**
 * Official forms of the TU Dresden that come with the app (resources/formulare), unchanged as published. The agent
 * fills them with read_pdf_form and fill_pdf like an attached PDF: file = the form's name (e.g. "Dienstreiseantrag").
 */
object BundledForms {
    data class Form(
        /** Name the model uses in read_pdf_form/fill_pdf (file = …). */
        val name: String,
        /** Resource file under /formulare. */
        val resource: String,
        /** Official title and version of the form. */
        val title: String,
        /** Where the form is published. */
        val source: String,
        /** Other words that name the form. */
        val aliases: List<String> = emptyList(),
    )

    val all = listOf(
        Form(
            name = "Dienstreiseantrag",
            resource = "dienstreiseantrag.pdf",
            title = "Beantragung einer Dienstreise (D2.3/32, Stand 02.03.2023)",
            source = "https://tu-dresden.de/ga/ressourcen/dateien/finanzierung/travel-award/Dienstreise_Formular_D2-3-32_Stand_Maerz-2023.pdf",
            aliases = listOf("Dienstreise", "Dienstreiseantrag TUD", "Beantragung einer Dienstreise", "D2.3/32", "D2-3-32"),
        ),
    )

    /** The bundled form [name] refers to (name, alias or file name, case and spaces ignored), or null. */
    fun find(name: String?): Form? {
        val n = key(name ?: return null).removeSuffix("pdf")
        if (n.isEmpty()) return null
        return all.firstOrNull { f -> (listOf(f.name, f.resource) + f.aliases).any { key(it).removeSuffix("pdf") == n } }
    }

    /** Copy of [form] in [dir] (kept if it is already there and complete), to be read or filled like an attachment. */
    fun copy(form: Form, dir: File): File {
        val bytes = bytes(form)
        dir.mkdirs()
        val out = File(dir, form.name + ".pdf")
        if (!out.exists() || out.length() != bytes.size.toLong()) out.writeBytes(bytes)
        return out
    }

    fun bytes(form: Form): ByteArray =
        (BundledForms::class.java.getResourceAsStream("/formulare/${form.resource}") ?: error("Ressource formulare/${form.resource} fehlt"))
            .use { it.readBytes() }

    /** Line for the agent's instructions. */
    fun help(): String =
        "Mitgelieferte Formulare der TU Dresden (ohne Anhang mit read_pdf_form und fill_pdf nutzbar, file = Name): " +
            all.joinToString("; ") { "„${it.name}“ – ${it.title}" } + ". "

    private fun key(s: String) = s.lowercase().filter { it.isLetterOrDigit() }
}
