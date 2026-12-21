# Self-hosting: typing the declarations

The typing passes that read declarations, rather than method bodies, written in Onion. Each
keeps its Scala code as the stand-in, and `-Donion.standins=check` compares the two (see
[self-hosting-bootstrap.md](self-hosting-bootstrap.md), "Late sources").

| Part | Onion source (`src/main/onion-late/onion/compiler/typing/`) | Stand-in | Forced by |
|---|---|---|---|
| Header pass: every declared type gets its name | `OnionHeaderPass.on` | `TypingHeaderPass` | `-Donion.headerpass=scala` |
| A script's top level, field initializers, entry point | `OnionTopLevel.on` | `TopLevelTypingSupport`, `ClassInitializerSupport`, `EntryPointSupport` | `-Donion.toplevel=scala` |

## Header pass

The first typing pass is Onion code. For each unit it:

- builds the import list (the default imports, the unit's own package, each `import`);
- registers every class, interface, record, enum, extension container and type alias;
- registers the script's container class (`<file>Main`) when the unit has top-level code;
- reports a name taken twice (E0008, or E0097 for two lowered `instance`s);
- reports, once every unit has run, an import that names no class (and W0031 for an empty
  package).

The Onion code reaches the typing through `HeaderPassHost`, a Scala class: the class table,
the name resolvers, the alias registry, and Scala's collections.

## Top level, field initializers and entry point

Also Onion code:

- a script's top level: which statements go into `start`, which are field initializers,
  and the `args` binding (#2039);
- field initializers: typed as assignments, and placed in each constructor after the
  primary constructor's own assignments;
- the entry point: the synthesized `main`, or the user's `main` with the field initializers
  run first (#270) and W0014 for statements that never run (#278).

The body pass's own steps (typing a statement, a class body) stay where they are; the Onion
code calls them through `TopLevelHost`.

| Check | Result |
|---|---|
| Same class files, errors and warnings as the stand-ins | the whole suite with `-Donion.standins=check`: no difference |
