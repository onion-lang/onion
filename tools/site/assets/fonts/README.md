# Fonts of the documentation site

The site serves these files itself, so a page looks the same on Windows, macOS and Linux.
Each is a variable font under the SIL Open Font License; the licences are beside them.

| Files | Font | From |
|---|---|---|
| `inter-*` | Inter: text | `@fontsource-variable/inter` 5.3.2 (npm), unchanged |
| `jetbrains-mono-*` | JetBrains Mono: code | `@fontsource-variable/jetbrains-mono` 5.3.1 (npm), unchanged |
| `noto-sans-jp-common` | Noto Sans JP: the kana, and the kanji `docs/ja/` used on 2026-12-24 | a subset, below |
| `noto-sans-jp-more` | The rest of the JIS level 1 kanji | a subset, below |

- `tools/site/assets/site.css` says which characters each file holds (`unicode-range`).
- A new kanji in the Japanese pages needs no work. The browser then loads `more` too (550 KB).
- Chinese and Korean pages use the reader's system fonts for their own characters.

To make the Japanese files again, take `NotoSansJP[wght].ttf` from
[google/fonts](https://github.com/google/fonts/tree/main/ofl/notosansjp) and use
[fontTools](https://github.com/fonttools/fonttools):

```bash
fonttools varLib.instancer 'NotoSansJP[wght].ttf' wght=400:700 -o jp.ttf
pyftsubset jp.ttf --unicodes="<the unicode-range>" --flavor=woff2 \
  --layout-features=kern,palt,ccmp,locl --output-file=noto-sans-jp-common.woff2
```
