package dev.hanenashi.opule.nativeapp

internal enum class GalleryFormat(val label: String, val field: String, val separator: String = "\r\n") {
    URL("URL", "url"),
    MARKDOWN("Markdown", "markdown"),
    IMAGE("HTML obrázek", "image", "<br><br>\r\n"),
    LINK("HTML odkaz", "link", "<br><br>\r\n");

    fun render(files: List<GalleryFile>): String? {
        if (files.isEmpty()) return null
        val values = files.map { file ->
            if (this == URL) file.url else file.outputs[this]?.takeIf(String::isNotBlank) ?: return null
        }
        return values.joinToString(separator)
    }
}

internal data class GallerySelection(val ids: List<String> = emptyList()) {
    fun toggle(id: String): GallerySelection = GallerySelection(if (id in ids) ids - id else ids + id)

    fun extend(files: List<GalleryFile>, target: String): GallerySelection {
        val anchor = ids.lastOrNull() ?: return toggle(target)
        val from = files.indexOfFirst { it.id == anchor }
        val to = files.indexOfFirst { it.id == target }
        if (from < 0 || to < 0) return this
        val positions = if (from <= to) from..to else from downTo to
        return GallerySelection((ids + positions.map { files[it].id }).distinct())
    }

    fun resolve(files: List<GalleryFile>): List<GalleryFile> {
        val byId = files.associateBy { it.id }
        return ids.mapNotNull(byId::get)
    }
}
