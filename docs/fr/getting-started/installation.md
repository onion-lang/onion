<!-- en: 046cef0142 -->
# Installation

Ce guide vous aide à installer et à configurer le langage Onion sur votre système.

<!-- en: 6dfa0e0906 -->
## Installer

Une seule commande. Elle ne demande ni Java ni droits d'administrateur, et fonctionne sur une machine vierge.

**Linux et macOS**

```bash
curl -fsSL https://raw.githubusercontent.com/onion-lang/onion/main/install.sh | sh
```

**Windows** (PowerShell)

```powershell
irm https://raw.githubusercontent.com/onion-lang/onion/main/install.ps1 | iex
```

Ouvrez un nouveau terminal et essayez :

```bash
onion repl          # type Onion, see the result
onion new hello     # start a project
```

Ce que fait l'installateur :

- **Onion :** il télécharge la dernière version et la vérifie avec les sommes de contrôle publiées. Vous obtenez `onion`, `onionc`, `onion-repl` et, pour les éditeurs, `onion-lsp`.
- **Java :** il utilise votre JDK 17 ou plus récent. S'il n'y en a pas, il télécharge un JDK ([Eclipse Temurin](https://adoptium.net/)) réservé à Onion. Votre propre Java reste tel quel.
- **PATH :** il ajoute les commandes au `PATH`, dans le fichier de démarrage de votre shell ou dans vos paramètres utilisateur Windows.

|  | Linux et macOS | Windows |
|---|---|---|
| Emplacement | `~/.local` | `%LOCALAPPDATA%\Onion` |
| Mettre à jour | Relancer la commande | Relancer la commande |
| Un autre emplacement | `ONION_INSTALL_DIR` | `ONION_INSTALL_DIR` |
| Une version précise | `--version=0.170.0` | `-Version 0.170.0` |
| Ne pas télécharger de JDK | `--no-jdk` | `-NoJdk` |
| Ne pas modifier le `PATH` | `--no-modify-path` | `-NoModifyPath` |
| Supprimer Onion | `--uninstall` | `-Uninstall` |

Les options se placent à la fin :

```bash
curl -fsSL https://raw.githubusercontent.com/onion-lang/onion/main/install.sh | sh -s -- --uninstall
```

```powershell
& ([scriptblock]::Create((irm https://raw.githubusercontent.com/onion-lang/onion/main/install.ps1))) -Uninstall
```

<!-- en: 87d4071324 -->
## Autres façons d'installer

<!-- en: 8dae5e9d9c -->
### Télécharger le ZIP

Il faut un JDK 17 ou plus récent.

1. Téléchargez `onion-dist-<version>.zip` depuis la [page des versions](https://github.com/onion-lang/onion/releases).
2. Décompressez l'archive :
   ```bash
   unzip onion-dist-*.zip -d onion-dist
   chmod +x onion-dist/bin/*    # Linux and macOS
   ```
3. Ajoutez son répertoire `bin` à votre `PATH`.

<!-- en: d096ce56f4 -->
### Compiler depuis les sources

Il faut un JDK 17 ou plus récent, et rien d'autre.

1. Clonez le dépôt :
   ```bash
   git clone https://github.com/onion-lang/onion.git
   cd onion
   ```

2. Construisez la distribution. La première exécution télécharge les dépendances, dont les versions sont figées.
   ```bash
   ./build.on dist
   ```

   Sous Windows, lancez plutôt `java -jar bootstrap/seed/onion-seed.jar build.on dist`.

   L'archive produite est `target/standalone/onion-dist.zip`. Vous pouvez aussi ajouter directement `target/standalone/dist/bin` au PATH.

3. Pour réunir le compilateur et ses dépendances dans un seul JAR, lancez
   ```bash
   ./build.on assembly
   java -jar target/standalone/onion-assembly.jar --help
   ```

4. Lancez l'installateur local si vous voulez les commandes dans `~/.local/bin` :
   ```bash
   ./install.sh --from-source
   ```

<!-- en: cce4f303a1 -->
## Vérifier l'installation

Vérifiez qu'Onion est bien installé :

```bash
# If using the distribution
onionc --help
onion repl
onion-repl

# If using the JAR directly
java -jar onion.jar --help
```

<!-- en: e7fd8331bd -->
## Temps de démarrage et options de la JVM

Onion démarre une JVM à chaque exécution, et le chargement du compilateur prend l'essentiel de ce temps. Partager ces classes au moyen d'une archive [AppCDS](https://openjdk.org/jeps/350) le divise à peu près par deux : mesuré sur JDK 25, `onion run/Hello.on` passe de 0,73 s à 0,38 s.

Les installateurs créent l'archive pour vous. Si vous avez installé depuis le ZIP de la distribution, créez-la une fois après l'extraction :

```bash
ONION_GENERATE_CDS=1 onion run/Hello.on
```

Cela écrit `lib/onion.jsa` (environ 15 Mo) à côté de `onion.jar`. La génération passe volontairement par le lanceur : une archive n'est utilisable que si le classpath est celui de sa création. Recréez-la après une mise à jour d'Onion ou un changement de JDK. En attendant, la JVM ignore sans bruit l'archive périmée et fonctionne normalement, sans le gain de vitesse.

Les autres options de la JVM vont dans `ONION_JAVA_OPTS` :

```bash
ONION_JAVA_OPTS="-Xmx4g" onion big-job.on
ONION_JAVA_OPTS="-agentlib:jdwp=transport=dt_socket,server=y,suspend=y,address=5005" onion script.on
```

Avec `ONION_DEBUG_STARTUP=1`, le lanceur ne masque plus les messages de la JVM sur le partage de classes. C'est le moyen de savoir pourquoi une archive est ignorée.

<!-- en: d8a3ec02db -->
### Encodage de la console (Windows)

Sous Windows, `onion`, `onionc`, `onion repl` et les commandes de projet écrivent leur sortie et leurs diagnostics en UTF-8 quand la sortie n'est pas une console Windows : un tube, un fichier ou un terminal comme Git Bash (mintty). Une vraie console (cmd.exe, PowerShell, Windows Terminal, le terminal de VS Code) garde sa propre page de codes, qu'elle affiche déjà correctement. stdout et stderr sont examinés séparément : `onion script.on > out.txt` écrit donc de l'UTF-8 dans le fichier, et les diagnostics restent lisibles dans la console. Rien ne change sur les autres plateformes. Les fichiers source sont lus en UTF-8, sauf indication contraire de `-encoding`.

L'entrée standard suit la même règle : `IO::readLine` et les autres lecteurs de `IO` décodent un tube ou un fichier en UTF-8 (`echo 日本語 | onion script.on`), et une console Windows dans sa propre page de codes, sur JDK 17 comme sur JDK 18+. Les autres plateformes lisent stdin en UTF-8, comme le faisait déjà JDK 18+. `onion.Files` et `file"…"` lisent et écrivent toujours le texte en UTF-8, quel que soit le jeu de caractères de la plateforme ; pour un autre encodage, `Files::readText`/`writeText` acceptent un `java.nio.charset.Charset`.

`ONION_CONSOLE_ENCODING` remplace ce choix :

```bash
ONION_CONSOLE_ENCODING=utf-8 onion script.on   # always UTF-8, consoles included (any OS)
ONION_CONSOLE_ENCODING=native onion script.on  # leave it to the JVM, as before
```

Sans valeur, ou avec `auto`, le comportement est celui décrit plus haut. Pour imposer un autre encodage, combinez `native` avec l'option de la JVM elle-même dans `ONION_JAVA_OPTS` : `-Dstdout.encoding=...` et `-Dstderr.encoding=...` sur JDK 19+, `-Dsun.stdout.encoding=...` et `-Dsun.stderr.encoding=...` sur JDK 17 et 18. L'entrée standard s'impose avec `-Donion.stdin.encoding=...`, que les lanceurs laissent tel quel ; avec `native`, stdin est décodé avec le jeu de caractères par défaut de la JVM, comme avant.

<!-- en: ba97e5b705 -->
### Le démon de compilation

Chaque exécution de `onionc` démarre une JVM, charge le compilateur et le compile à la volée avant d'arriver à votre fichier. Avec `ONION_DAEMON=1`, `onionc` confie la ligne de commande à un processus de compilation résident et relaie sa sortie et son code de retour. Ce processus démarre à la première utilisation ; il y en a un par utilisateur, par JDK et par installation d'Onion. Le démon garde le compilateur chaud entre les exécutions, si bien que compiler un seul fichier prend en général une fraction du temps :

```bash
export ONION_DAEMON=1
onionc Hello.on            # starts the daemon the first time, then reuses it
```

Le démon s'arrête seul après 30 minutes d'inactivité ; `java -cp onion.jar onion.tools.daemon.DaemonClient stop` (ou `status`) le pilote à la main. Il écoute sur une socket de domaine Unix, dans un répertoire que vous seul pouvez lire (`$XDG_RUNTIME_DIR` ou le répertoire temporaire ; à changer avec `ONION_DAEMON_SOCKET`), ce qui demande Java 16 ou plus récent. S'il est injoignable ou ne démarre pas, `onionc` compile simplement dans son propre processus, comme avant. `ONION_DAEMON_JAVA_OPTS` ajoute des options de la JVM au démon lui-même. `onion script.on` s'en sert aussi : le démon compile et renvoie les classes, et le programme s'exécute dans votre propre processus, comme toujours.

<!-- en: 663008ccfa -->
## Configurer l'IDE

<!-- en: 30a7a1d37e -->
### Visual Studio Code

L'extension Onion colore les fichiers `.on` et affiche les erreurs, la complétion et les références grâce au [serveur de langage](../tools/language-server.md). Elle n'est pas sur le Marketplace. Construisez-la une fois ; il faut [Node.js](https://nodejs.org/) 20 ou plus récent :

```bash
git clone https://github.com/onion-lang/onion.git
cd onion/vscode-onion
npm ci
npm run package                                     # writes onion-lang-<version>.vsix
code --install-extension onion-lang-*.vsix
```

- **Le serveur de langage** est `onion-lsp`, fourni avec toutes les façons d'installer Onion. L'extension le trouve dans le `PATH`. Sans lui, vous n'avez que les couleurs.
- **Si Onion se trouve ailleurs**, donnez à `ONION_HOME` le répertoire qui contient `bin`, ou à `onion.serverPath`, dans VS Code, le chemin de `onion-lsp`.

<!-- en: 2d5c74c8b5 -->
### Autres éditeurs

Tout éditeur compatible avec le Language Server Protocol peut lancer `onion-lsp`. Il communique par l'entrée et la sortie standard. Voir [Serveur de langage](../tools/language-server.md).

<!-- en: f37e3c5e46 -->
### IntelliJ IDEA

Pour développer le compilateur Onion lui-même :

Ouvrez la racine du dépôt et configurez un JDK. Lancez `./build.on test` dans le terminal pour récupérer les dépendances, compiler et exécuter les tests d'Onion.

<!-- en: 455dc78d44 -->
## Étapes suivantes

- [Tutoriel Bonjour, monde](hello-world.md) - Écrire votre premier programme Onion
- [Démarrage rapide](quick-start.md) - Découvrir l'essentiel
- Vous venez de [Java](../guide/from-java.md), [Kotlin](../guide/from-kotlin.md) ou [Python](../guide/from-python.md)
