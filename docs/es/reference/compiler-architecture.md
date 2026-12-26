<!-- en: b887ec83ad -->
# Arquitectura del compilador

El compilador de Onion convierte archivos `.on` en bytecode de la JVM en siete fases. Está escrito en Onion.

<!-- en: c2585966fd -->
## Visión general

```
.on files
    ↓
[1] Parsing                      → untyped AST
    ↓
[2] Rewriting                    → simpler untyped AST
    ↓
[3] Typing                       → typed AST
    ↓
[4] TailCallOptimization         → typed AST
    ↓
[5] MutualRecursionOptimization  → typed AST
    ↓
[6] BytecodeGeneration           → class files
    ↓
[7] ContractChecks
```

`pipeline/PipelineRunner.on` ejecuta las fases en orden. Una fase que encuentra errores detiene la compilación. Una fase que se cae se notifica como `I0000`, con el nombre de la fase.

Para ver el tiempo que tarda cada fase, compila con `--profile-compile`.

<!-- en: 88821731d4 -->
## Dónde está el código fuente

El compilador está en dos árboles, porque la [construcción](../contributing/building.md#how-the-build-works) compila uno antes que el otro:

| Árbol | Qué contiene |
|---|---|
| `src/main/onion/onion/compiler/` | El escáner, los dos árboles sintácticos, la búsqueda de clases, los valores de error |
| `src/main/onion-late/onion/compiler/` | Las fases en sí |

Las rutas que siguen parten de `onion/compiler/` en uno de los dos.

<!-- en: 9fd482972c -->
## Fase 1: análisis sintáctico

El analizador es de descenso recursivo y está escrito a mano. Lee los tokens de `parser/OnionScanner.on` y construye el AST sin tipos, definido en `AST.on`.

La gramática está repartida entre los archivos de `parser/`:

| Archivo | Qué analiza |
|---|---|
| `TypeParser.on` | Tipos y parámetros |
| `LiteralParser.on` | Números y cadenas |
| `ExpressionParser.on` | Operadores, llamadas, lambdas |
| `StatementParser.on` | Bloques, flujo de control, patrones |
| `DeclarationParser.on` | Funciones, tipos, miembros |
| `OnionFastParser.on` | El archivo completo y sus importaciones |

Cuando el analizador falla, `OnionSourceParsing.on` lo ejecuta de nuevo en modo de recuperación. Esa pasada reúne varios errores de sintaxis en vez de solo el primero.

<!-- en: 9676dbb48f -->
## Fase 2: reescritura

`rewrite/OnionRewriting.on` convierte la sintaxis cómoda en otra más simple, antes de que se conozca ningún tipo:

| Lo escrito | Dónde se transforma |
|---|---|
| `main` con parámetros, `tool` | `CommandLineRewriting.on` |
| `from re"..."`, `derive!`, `shape` | `RecordRewriting.on` |
| `do[M] { ... }` | `DoRewriting.on` |
| Instancias de traits | `TraitRewriting.on` |
| Un `enum` con `case` | `AdtEnumLowering.on` |

<!-- en: 5f9abc45ca -->
## Fase 3: tipado

`typing/TypingRun.on` hace cuatro pasadas sobre todos los archivos:

1. `OnionHeaderPass.on` registra las clases, interfaces, records, enumeraciones y alias.
2. `OnionOutlinePass.on` resuelve los miembros, los supertipos y los parámetros de tipo.
3. `TypingBodyPass.on` comprueba los cuerpos de métodos y constructores, e infiere los tipos.
4. `OnionDuplicationPass.on` encuentra miembros duplicados y métodos que el borrado de tipos hace iguales.

Después comprueba los efectos y los contratos. El resultado es el AST con tipos, definido en `TypedAST.on`: cada expresión tiene un tipo y cada nombre apunta a lo que significa.

Archivos de `typing/` que conviene conocer:

| Archivo | Qué hace |
|---|---|
| `OnionExpressionDispatch.on` | Envía cada clase de expresión al código que determina su tipo |
| `OnionNameResolution.on` | Encuentra el tipo que significa un nombre |
| `MethodResolution.on` | Elige entre sobrecargas |
| `GenericMethodTypeArguments.on` | Infiere los argumentos de tipo de una llamada |
| `OnionMethodCalls.on` | Determina el tipo de las llamadas a métodos |

Las clases se buscan mediante `ClassTable.on`; las variables locales, mediante `LocalContext.on`.

<!-- en: 67be83bc16 -->
## Fase 4: optimización de llamadas de cola

`optimization/OnionTailCallOptimization.on` convierte en un bucle un método que se llama a sí mismo en posición de cola. Debe ser un método que nada pueda redefinir: private, static, final o de una clase que nada pueda extender.

<!-- en: 2afd6b3975 -->
## Fase 5: optimización de la recursión mutua

`optimization/OnionMutualRecursionOptimization.on` convierte en un solo bucle un grupo de métodos `@TailRecursive` que se llaman entre sí. Avisa con `W0016` cuando un grupo no cumple las condiciones.

<!-- en: 1b7f753a7e -->
## Fase 6: generación de código

`backend/asm/OnionCodeGeneration.on` escribe los archivos de clase con la biblioteca [ASM](https://asm.ow2.io/). Funcionan en Java 17 o posterior.

| Archivo en `backend/asm/` | Qué hace |
|---|---|
| `OnionCodeVisitor.on` | Envía cada nodo del AST con tipos al código que lo emite |
| `MethodEmitter.on` | Escribe un método |
| `OnionLocalSlots.on` | Asigna sus ranuras a las variables locales |
| `AsmUtil.on` | Hace corresponder los tipos de Onion con los de la JVM |

<!-- en: 4a30e2176c -->
## Fase 7: comprobación de contratos

`verification/OnionContractChecks.on` ejecuta partes del programa que acaba de compilar:

- un contraejemplo de una cláusula `history`;
- un predicado con `ensures result`, con valores de muestra;
- cada `Shape`: lo que imprime debe volver a leerse como el mismo valor.

Solo se ejecuta código sin efectos externos.

<!-- en: 162a4d4b9f -->
## Resultados y errores

`OnionCompiler.on` es la puerta de entrada para las herramientas. `compile` devuelve un `CompilationOutcome`:

- `Success(classes)`: los archivos de clase, en memoria;
- `Failure(errors)`: una lista de `CompileError`.

`compileDetailed` da además los avisos, los tiempos y los árboles.

`CompilationReporter.on` imprime un error con su código, su lugar y, a menudo, una sugerencia:

```
Wrong.on:1:14: [E0000] type Int is expected, but type String is used.
  hint: read a number from a text with `.toInt()`, or with `.toIntOrNull()` when it may be no number.
  1 | val x: Int = "hello"
    |              ~~~~~~~
1 error to fix.
```

[Códigos de error](error-codes.md) explica todos los códigos.

<!-- en: dc785b21c2 -->
## Las herramientas

Los comandos comparten el compilador. Sus puntos de entrada están en `src/main/onion-late/onion/tools/`:

| Comando | Archivo |
|---|---|
| `onionc` | `OnionCompilerFrontend.on` |
| `onion` | `OnionShell.on`, que ejecuta un script mediante `OnionScriptRunner.on` |
| `onion repl` | `Repl.on` |

`onion` mantiene en memoria las clases de un script y las carga mediante `OnionClassLoader.on`.

<!-- en: dbdbc5822d -->
## Autoalojamiento

Un compilador escrito en su propio lenguaje necesita una copia anterior de sí mismo para arrancar. Esa copia es la semilla, `bootstrap/seed/onion-seed.jar`. `./build.on test-bootstrap` comprueba que el nuevo compilador reproduce sus propios archivos de clase byte a byte.

<!-- en: 83ffe8871c -->
## Próximos pasos

- [Especificación del lenguaje](specification.md) - Detalles del lenguaje
- [Compilar desde el código fuente](../contributing/building.md) - Construir el compilador
- [Guía de desarrollo](../contributing/development.md) - Cambiar el compilador
