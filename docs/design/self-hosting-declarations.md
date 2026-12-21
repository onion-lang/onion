# Self-hosting: typing the declarations

> **Historical.** The Scala classes, stand-ins and `-Donion.standins` switches named below are
> gone: the compiler is all Onion. The Onion files and the behaviour described are current. See
> [status and verification](self-hosting-endgame.md).

The typing passes that read declarations, rather than method bodies, written in Onion (see
[self-hosting-bootstrap.md](self-hosting-bootstrap.md), "Late sources"). Their Scala stand-ins
are removed: the seed compiler builds these sources, and a missing Onion class is an internal
error. The table names the Scala class that still hands each part its input.

| Part | Onion source (`src/main/onion-late/onion/compiler/typing/`) | Called from |
|---|---|---|
| Header pass: every declared type gets its name | `OnionHeaderPass.on` | `Typing`, through the trait `HeaderPass` |
| A script's top level, field initializers, entry point | `OnionTopLevel.on` | `TopLevelTypingSupport`, `ClassInitializerSupport`, `EntryPointSupport` |
| Duplication pass: members declared twice, `forward` methods | `OnionDuplicationPass.on` | `Typing`, through the trait `DuplicationPass` |
| Bodies of declarations, defaults typed ahead | `OnionDeclarationBodies.on` | `DeclarationBodySupport` |
| Outline pass: type parameters, supertypes, member signatures | `OnionOutlinePass.on` | `TypingOutlinePass` |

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

## Duplication pass

The fourth typing pass is Onion code. Per declaration it reports:

- a field, method, constructor, global variable, function or extension method declared
  twice (E0009, E0010, E0025, ...);
- two functions, extension methods or constructors with one erased JVM signature (E0035);
- a repeated record component, or one named like `hashCode`/`toString`/`getClass` (E0086, E0010);
- a second `instance` for one trait and type, in any package (E0097).

It also generates the methods a `forward val` field contributes. The class-level checks it
then runs (`OnionDuplicationChecks.on`) were already Onion code.

## Bodies of declarations

The order a class body is typed in is Onion code: defaults held back until here, members in
source order, field initializers collected, then E0087 (a `def this` beside a primary
constructor), E0088 (a cycle of delegating constructors) and E0021 for the implicit
`super()`. So is the list of default jobs typed ahead of every body (#2653): one per
declaration with defaults, the names its defaults mention, and what a held-back one records.

## Outline pass

The second typing pass is Onion code. For every declared type it settles:

- type parameters, first as placeholders so a bound like `class C[T extends C[T]]` resolves;
- supertypes: a cycle is E0016, a class where an interface belongs E0018 or E0023;
- the signatures of fields, methods and constructors, in every access section;
- what a record generates (accessors, constructor, `equals`, `hashCode`, `toString`, `copy`)
  and what its `from re"..."`, `derive!` and `shape` clauses add (E0059 to E0063, E0076);
- enum constants, `values()`, `valueOf()` and the private constructor;
- extension methods as static methods (E0102 for a second block on one receiver);
- the script container's functions and globals, and type aliases.

The header and duplication passes reach the typing themselves (`HeaderPassAccess`,
`DuplicationAccess`, Onion classes in the same files). The others reach it through
`DeclarationBodyHost` and `OutlinePassHost`.

| Check | Result |
|---|---|
| Same class files, errors and warnings as the stand-ins | the whole suite with `-Donion.standins=check`: no difference |
