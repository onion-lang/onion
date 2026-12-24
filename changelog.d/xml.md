### Added

- **`Xml::parse`, `Xml::stringify` and `file"pom.xml".xml()` read and write XML.** `feed.all("item")` finds elements, `item.textOf("title")` reads one. XML from a stranger is safe: no file, address or entity that the text names is opened.
