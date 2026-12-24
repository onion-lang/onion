<!-- en: 6e6b808c1d -->
# Depuración

Empieza por lo que dice el informe de error. Después imprime, y solo entonces detén el programa con un depurador.

<!-- en: cd37de43b2 -->
## Leer el informe

Un script nombra la línea que falló y la muestra. `onion run` también, con las llamadas que llevaron hasta allí:

```console
$ onion cart.on
cart.on:6: error: IllegalArgumentException: negative count: ink
  6 |     if i.count() < 0 { throw new IllegalArgumentException("negative count: " + i.name()) }
  (run with --stacktrace for the full JVM trace)
```

| Ejecutaste | Para ver la traza completa |
|---|---|
| `onion script.on` | `onion --stacktrace script.on` |
| `onion run` | `onion run --verbose` |
| `onion test` | la línea que falla está en el informe; `--verbose` también muestra lo que imprimieron las pruebas |
| `java -jar app.jar` | siempre se imprime |

En una traza, busca tus propios archivos:

```text
	at cartMain.total(cart.on:6)
	at mainMain.main(main.on:3)
```

Las funciones de `cart.on` están en la clase `cartMain`. El código de una lambda tiene su propia clase, como `cartMain$Closure1`.

<!-- en: 55d5e50cdc -->
## Imprimir y registrar

- **`println(x)`** es lo más rápido. Los registros, las listas y los mapas muestran su contenido.
- **`Log::debug("cache", ["size": n])`** puede quedarse en el programa. Solo imprime con `ONION_LOG=debug`.

<!-- en: 1b3274d04f -->
## Preguntar por un tipo

Cuando el compilador no esté de acuerdo contigo sobre un tipo, pregúntale. `:type` en el REPL no ejecuta el código:

```text
$ onion repl
onion> val x = [1, 2]
onion> :type x.map { y -> y * 2.0 }
x.map { y -> y * 2.0 }: List[Double]
```

Un editor con el [servidor de lenguaje](../tools/language-server.md) lo muestra al señalar un nombre.

<!-- en: 3df8af2856 -->
## Ver las variables sin ir paso a paso

`onion debug` ejecuta el programa una vez y escribe un informe. Nadie tiene que sentarse ante un depurador, así que sirve para un agente de IA, para un registro y para las prisas. Una excepción viene con las variables de cada llamada:

```console
$ onion debug cart.on
[1] exception java.lang.IllegalArgumentException: negative count: ink  (not caught)
  at cart.on:6 in cartMain.total
    6 | if i.count() < 0 { throw new IllegalArgumentException("negative count: " + i.name()) }
    items: ArrayList = [Item(name=pen, price=120, count=2), Item(name=ink, price=80, count=-1)]
    sum: Int = 240
    i: Item = Item(name=ink, price=80, count=-1)
  at cart.on:11 in cartMain.start
    11 | println(total([new Item("pen", 120, 2), new Item("ink", 80, -1)]))
    args: String[] = []
exit code: 1
```

Para ver cómo se llegó a un valor, sigue una función. Cada línea muestra lo que cambió:

```console
$ onion debug --trace total cart.on
[1] trace of cartMain.total, called from cart.on:11
    items: ArrayList = [Item(name=pen, price=120, count=2), Item(name=ink, price=80, count=-1)]
    4 | var sum = 0    # sum = 0
    5 | foreach i in items {    # i = Item(name=pen, price=120, count=2)
    6 | if i.count() < 0 { throw new IllegalArgumentException("negative count: " + i.name()) }
    7 | sum += i.price() * i.count()    # sum: 0 -> 240
    5 | foreach i in items {    # i = Item(name=ink, price=80, count=-1)
```

| Quieres | Opción |
|---|---|
| Las variables en una línea o una función | `--at 7`, `--at cart.on:7`, `--at total`, `--at Cart.total` |
| Solo el paso que interesa | `--at "7 if sum > 100"` |
| Algunas expresiones en lugar de todas las variables | `--at 7 --show "i.name()" --show "sum / 2"` |
| Todas las líneas de una función | `--trace total` |
| También las excepciones que captura el programa | `--caught` |
| Más de los 5 primeros pasos por un lugar | `--hits 50` |
| Una respuesta antes de los 60 segundos | `--timeout 5` |

- **Funciona con** un script, con un proyecto mediante `onion debug run -- <arguments>` y con sus pruebas mediante `onion debug test <name>`. Las opciones van antes de esas palabras.
- **Un programa que no termina** se detiene al llegar al límite. El informe dice entonces dónde está cada hilo, con sus variables, y en un interbloqueo quién tiene el bloqueo.
- **Lo que imprime el programa** aparece en su sitio entre las paradas, después de `out|` o `err|`. De una salida larga se conservan las primeras y las últimas líneas.
- **Mostrar un valor** ejecuta su `toString()`. Un `--show` o un `if` también pueden llamar a los métodos del programa.
- **El código de salida** es `0` cuando se pudo ejecutar el programa. El del propio programa está en la última línea.

<!-- en: 10c394a06e -->
## Detenerse en una línea

En VS Code con la [extensión de Onion](../tools/language-server.md#vscode-integration), haz clic en el margen junto a la línea y pulsa F5. El programa se detiene ahí y muestra sus variables.

Otros editores compatibles con el Debug Adapter Protocol, como Neovim o Emacs, pueden hacer lo mismo. [Configúralo](../tools/language-server.md#debugging) con `onion-lsp --debug-adapter`.

<!-- en: e2ddc75f1f -->
### Con jdb

Cualquier depurador de la JVM puede detener un programa Onion y mostrar sus variables. Arranca el programa de modo que espere a uno:

```bash
export ONION_JAVA_OPTS="-agentlib:jdwp=transport=dt_socket,server=y,suspend=y,address=127.0.0.1:5005"
onion run                 # or: onion script.on
```

Conéctate desde otra terminal. `jdb` viene con el JDK:

```text
$ jdb -attach 127.0.0.1:5005
main[1] stop at cartMain:7
main[1] run
Breakpoint hit: "thread=main", cartMain.total(), line=7 bci=83
main[1] locals
Method arguments:
items = instance of java.util.ArrayList(id=1237)
Local variables:
sum = 0
i = instance of Item(id=1238)
main[1] print i
 i = "Item(name=pen, price=120, count=2)"
main[1] where
  [1] cartMain.total (cart.on:7)
  [2] mainMain.main (main.on:3)
```

| Comando | Qué hace |
|---|---|
| `stop at cartMain:7`, `stop in Item.name` | pone un punto de interrupción, por línea o por método |
| `locals`, `print i` | muestra las variables, o un solo valor |
| `next`, `step`, `cont` | va a la línea siguiente, entra en una llamada o continúa |
| `catch java.lang.IllegalArgumentException` | se detiene donde se lanza |

- Para un jar, pasa la misma opción a Java: `java -agentlib:jdwp=... -jar app.jar`.
- Ejecuta `unset ONION_JAVA_OPTS` cuando termines. Si no, cada comando `onion` esperará a un depurador.
- **Mantén la dirección `127.0.0.1`.** Quien pueda acceder al puerto puede ejecutar código en tu nombre.

<!-- en: 6fdef30d5e -->
## Un programa que se cuelga o va lento

Las herramientas del JDK funcionan con un programa Onion en marcha:

```bash
jps -l                                   # the process id
jcmd <pid> Thread.print                  # what every thread is doing now
jcmd <pid> GC.class_histogram            # which objects fill the memory
```

`Thread.print` nombra tus funciones y líneas, igual que una traza. Ejecútalo dos veces, con unos segundos de diferencia: la línea que aparezca en ambas es donde espera el programa.

Para ver en qué se va el tiempo, grábalo con Flight Recorder y abre el archivo en [JDK Mission Control](https://jdk.java.net/jmc/):

```bash
ONION_JAVA_OPTS="-XX:StartFlightRecording=filename=run.jfr" onion report.on
jfr summary run.jfr
```

Para medir una sola parte, usa `Timing::measure("load") { load() }`.

<!-- en: 488a45c01d -->
## Solo en producción

- Registra con campos, para poder buscar: `Log::error("could not save", ["id": id], e)`.
- `server.accessLog()` da a cada petición un `id`. La línea de una excepción lleva el mismo.
- [En producción](production.md) trata los registros, las métricas y las comprobaciones de estado.

<!-- en: e5c4aa8ce5 -->
## El compilador se equivoca

Si se cierra con un fallo interno, o un programa hace algo distinto de lo que dice su código, es un error de Onion. Reduce el programa todo lo que puedas e [infórmanos](https://github.com/onion-lang/onion/issues/new?template=friction.md).

<!-- en: 9904d3f4ca -->
## Próximos pasos

- [Ejecutor de scripts](../tools/script-runner.md) - Todas las opciones de `onion`
- [Códigos de error](../reference/error-codes.md) - Qué significa un error de compilación
