<!-- en: f9e52d688d -->
# Tools

Un `tool` est une fonction dont la limite de capacités est vérifiée. Une seule déclaration donne un programme en ligne de commande, `--help`, un contrat lisible par une machine et une simulation avec `--plan`. De plus, le compilateur prouve que le corps ne peut pas dépasser la déclaration (`E0077` à l'appel fautif s'il essaie ; `E0078` s'il déclare trop).

La suite de trois commandes qu'un agent exécute :

```bash
$ onion Snapshot.on --contract
[{"tool":"snapshot","params":[{"name":"src","type":"String","role":"positional"},
  {"name":"dst","type":"String","role":"positional"},
  {"name":"tag","type":"String","role":"flag","default":"latest"}],
  "returns":"Int","capabilities":["read(src)","write(dst)","console"]}]

$ onion Snapshot.on notes.txt backup.txt --plan
plan: `snapshot` would
  read    src = notes.txt
  write   dst = backup.txt
  console
(nothing was executed)

$ onion Snapshot.on notes.txt backup.txt --tag nightly
snapshot [nightly]: 1 file copied
```

**Snapshot.on**

```onion
tool snapshot(src: String, dst: String, tag: String = "latest"): Int
  requires { read(src), write(dst), console }
{
  val data = Files::readText(src)
  Files::writeText(dst, data)
  IO::println("snapshot [" + tag + "]: 1 file copied")
  return 0
}
```

Les paramètres obligatoires deviennent positionnels, ceux qui ont une valeur par défaut deviennent des options `--name`, et une valeur par défaut `Boolean` devient un interrupteur. Quand une option est absente, sa valeur par défaut est évaluée comme l'expression d'origine, dans le langage.

La démonstration complète est `run/ToolDemo.on`, dans le dépôt : un outil qui résume des journaux et combine une limite `shape` pour les entrées désordonnées avec une limite de capacités pour les effets. Le chapitre du guide explique chaque élément : [Tools et capacités](../guide/tools.md).
