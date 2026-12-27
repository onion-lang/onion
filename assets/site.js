// The theme toggle, the menu on narrow screens, the copy buttons and the search. Pages work without it.
(() => {
  const root = document.documentElement, body = document.body, words = body.dataset
  // The frame's ids carry a prefix, because a heading may be called "main" or "search"
  const find = id => document.getElementById('site-' + id)

  // Theme
  find('theme').addEventListener('click', () => {
    const now = root.dataset.theme || (matchMedia('(prefers-color-scheme: dark)').matches ? 'dark' : 'light')
    root.dataset.theme = now === 'dark' ? 'light' : 'dark'
    try { localStorage.setItem('theme', root.dataset.theme) } catch (e) { /* storage is off: the choice lasts for this page */ }
  })

  // Menu
  const menu = find('menu')
  const setMenu = open => {
    body.classList.toggle('menu-open', open)
    menu.setAttribute('aria-expanded', open)
  }
  menu.addEventListener('click', () => setMenu(!body.classList.contains('menu-open')))
  matchMedia('(min-width: 76.01rem)').addEventListener('change', () => setMenu(false))

  // The navigation column starts at the current page
  const side = find('side'), current = side.querySelector('ul ul [aria-current]')
  if (current && side.scrollHeight > side.clientHeight) side.scrollTop = current.offsetTop - side.clientHeight / 2

  // The list of languages closes on a click elsewhere, and on Escape
  const languages = find('languages')
  document.addEventListener('click', event => { if (!languages.contains(event.target)) languages.open = false })
  languages.addEventListener('keydown', event => {
    if (event.key !== 'Escape' || !languages.open) return
    languages.open = false
    languages.querySelector('summary').focus()
  })

  // Copy buttons
  if (navigator.clipboard) {
    for (const block of document.querySelectorAll('.code')) {
      const button = document.createElement('button')
      button.type = 'button'
      button.className = 'copy'
      button.textContent = words.copy
      button.addEventListener('click', async () => {
        await navigator.clipboard.writeText(block.querySelector('code').textContent)
        button.textContent = words.copied
        setTimeout(() => { button.textContent = words.copy }, 1500)
      })
      block.append(button)
    }
  }

  // Search
  const dialog = find('search'), query = find('query'), results = find('results'), count = find('count')
  const CJK = '\\u3005-\\u30ff\\u3400-\\u9fff\\uf900-\\ufaff'
  const LIMIT = 40
  let index = null

  // A page may be read from any depth, so addresses in the index are below data-root.
  const read = language => fetch(words.root + 'search/' + language + '.json')
    .then(answer => { if (!answer.ok) throw new Error(answer.status); return answer.json() })
  // A translation covers part of the site: the pages it lacks are found in English.
  const readAll = async () => {
    if (!words.prefix) return read(root.lang)
    const [own, english] = await Promise.all([read(root.lang), read('en')])
    const page = item => item.u.split('#')[0], known = new Set(own.map(page))
    return own.concat(english.filter(item => !known.has(words.prefix + page(item))))
  }
  // Turkish: `İ` in lower case has a dot of its own, and `ı` is often typed as `i`.
  const fold = text => text.toLowerCase().replaceAll('\u0307', '').replaceAll('ı', 'i')
  const load = () => index ??= readAll()
    .then(list => list.map(item => ({ ...item, page: fold(item.p), head: fold(item.h), text: fold(item.t) })))
    .catch(error => { index = null; throw error })

  // Japanese has no spaces, so a query is cut where the script changes: `map関数` is `map` and `関数`.
  const termsOf = text => {
    const lower = fold(text.normalize('NFKC'))
    return [...new Set(lower.match(new RegExp(`[${CJK}]+|[^\\s${CJK}]+`, 'g')) || [])]
  }
  const pairsOf = terms => {
    const pairs = terms.flatMap(term => new RegExp(`^[${CJK}]{3,}$`).test(term)
      ? Array.from({ length: term.length - 1 }, (_, i) => term.slice(i, i + 2)) : [term])
    return [...new Set(pairs)]
  }

  const startsWord = (text, at) => at === 0 || !/[a-z0-9]/.test(text[at - 1])
  const rate = (item, term) => {
    let score = 0
    const title = item.head || item.page, inTitle = title.indexOf(term)
    if (inTitle >= 0) score += title === term ? 60 : startsWord(title, inTitle) ? 30 : 15
    else if (item.page.includes(term)) score += 8
    const at = item.text.indexOf(term)
    if (at >= 0) score += (startsWord(item.text, at) ? 5 : 2) + Math.min(4, item.text.split(term, 6).length - 2)
    return score
  }
  const search = (items, text) => {
    const pick = (terms, needed) => items.map(item => {
      const scores = terms.map(term => rate(item, term))
      const hits = scores.filter(score => score > 0).length
      return { item, hits, score: hits < needed ? 0 : scores.reduce((sum, score) => sum + score, 0) }
    }).filter(found => found.score > 0).sort((a, b) => b.hits - a.hits || b.score - a.score)
    const terms = termsOf(text)
    if (!terms.length) return { terms, found: [] }
    const found = pick(terms, terms.length)
    if (found.length) return { terms, found }
    // Nothing holds every word: accept sections with most of the character pairs.
    const pairs = pairsOf(terms)
    return pairs.length > terms.length ? { terms: pairs, found: pick(pairs, Math.ceil(pairs.length * .6)) } : { terms, found: [] }
  }

  const highlight = (node, text, terms) => {
    const escaped = [...terms].sort((a, b) => b.length - a.length).map(term => term.replace(/[.*+?^${}()|[\]\\]/g, '\\$&'))
    text.split(new RegExp(`(${escaped.join('|')})`, 'i')).forEach((part, i) => {
      if (i % 2) node.append(Object.assign(document.createElement('mark'), { textContent: part }))
      else node.append(part)
    })
    return node
  }
  const excerpt = (item, terms) => {
    const places = terms.map(term => item.text.indexOf(term)).filter(at => at >= 0)
    const at = places.length ? Math.min(...places) : 0
    const from = at < 50 ? 0 : at - 40
    return (from ? '…' : '') + item.t.slice(from, from + 150) + (from + 150 < item.t.length ? '…' : '')
  }

  const show = async () => {
    const text = query.value.trim()
    let items
    try { items = await load() } catch (e) { count.textContent = words.failed; return }
    if (text !== query.value.trim()) return
    const { terms, found } = search(items, text)
    results.replaceChildren(...found.slice(0, LIMIT).map(({ item }) => {
      const link = document.createElement('a')
      link.href = words.root + item.u
      if (item.h) link.append(Object.assign(document.createElement('small'), { textContent: item.p }))
      link.append(highlight(document.createElement('b'), item.h || item.p, terms))
      link.append(highlight(document.createElement('span'), excerpt(item, terms), terms))
      const row = document.createElement('li')
      row.append(link)
      return row
    }))
    results.scrollTop = 0
    count.textContent = !text ? '' : found.length ? `${found.length} ${words.results}` : words.none
  }
  const open = () => {
    if (dialog.open) return
    setMenu(false)
    dialog.showModal()
    query.select()
    load().catch(() => {})
  }

  find('find').addEventListener('click', open)
  let typing
  query.addEventListener('input', event => {
    clearTimeout(typing)
    if (!event.isComposing) typing = setTimeout(show, 80)
  })
  query.addEventListener('compositionend', show)
  dialog.querySelector('form').addEventListener('submit', event => {
    // Enter opens the first result; the close button closes.
    const first = results.querySelector('a')
    if (document.activeElement !== query) return
    event.preventDefault()
    if (first) first.click()
  })
  dialog.addEventListener('click', event => { if (event.target === dialog || event.target.closest('a')) dialog.close() })
  dialog.addEventListener('keydown', event => {
    // A search field spends the first Escape on clearing itself. An input method also uses the key.
    if (event.key === 'Escape' && !event.isComposing) { event.preventDefault(); dialog.close(); return }
    if (event.key !== 'ArrowDown' && event.key !== 'ArrowUp') return
    const links = [...results.querySelectorAll('a')]
    if (!links.length) return
    event.preventDefault()
    const next = links.indexOf(document.activeElement) + (event.key === 'ArrowDown' ? 1 : -1)
    if (next < 0) query.focus()
    else links[Math.min(next, links.length - 1)].focus()
  })
  document.addEventListener('keydown', event => {
    if (event.key === 'Escape' && body.classList.contains('menu-open')) { setMenu(false); menu.focus() }
    const editing = event.target.closest?.('input, textarea, select, [contenteditable]')
    if ((event.key === '/' && !editing && !event.ctrlKey && !event.metaKey && !event.altKey) || (event.key.toLowerCase() === 'k' && (event.ctrlKey || event.metaKey))) {
      event.preventDefault()
      open()
    }
  })
})()
