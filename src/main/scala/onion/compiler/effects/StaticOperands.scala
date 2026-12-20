package onion.compiler.effects

import onion.compiler.TypedAST
import onion.compiler.TypedAST._

import scala.collection.mutable
import scala.jdk.CollectionConverters._

/**
 * Statically known operands for `--plan` (FRICTION F11).
 *
 * A capability tied to a tool parameter (`write(out)`) already tells `--plan` what the
 * effect is about. A bare one (`net`, `exec`, `env`) used to print
 * `(operand not statically known)` even when the operand sat in the source as a
 * literal. This object reads those literals off the typed AST: for every external call
 * reachable from a tool (the tool's body, closures it creates, and program-defined
 * methods it calls, transitively), a small table says which argument is the operand of
 * which effect, and a light resolver decides whether that argument is known.
 *
 * The resolver knows exactly these forms, and nothing else:
 *
 *   - a string literal
 *   - a concatenation or interpolation whose leading part is a literal (a PREFIX:
 *     `"https://api.example.com/q=" + x`); only a URL's host is read off a prefix
 *   - a local `val` of the same body, assigned exactly once, whose initializer is one
 *     of these forms
 *   - `System::getenv("NAME")`, rendered `$NAME` where it is used as an operand
 *
 * Soundness: the result is a LOWER BOUND. Every known operand is one the program can
 * really reach, but not every operand is known. Each effect carries `unresolved`, set
 * when at least one contributing call site's operand could not be determined (or the
 * effect came from somewhere with no call site to read, such as a super-constructor
 * call), so the plan can say so instead of implying the list is complete. Operands
 * passed INTO a program-defined helper are not followed (no interprocedural binding):
 * a helper that forwards its parameter to `Http::get` is unresolved even when every
 * caller passes a literal.
 *
 * For `exec`, the operand is the command NAME (the first element of `Proc`'s varargs),
 * but each call site's whole argument vector is kept as well, element by element, with
 * `None` where an argument is not a literal: `Proc::capture("gh", "pr", "list", q)` is
 * `gh pr list` and one unknown. `--plan` shows the literals with `…` for the unknowns.
 *
 * An effect-table entry may also attach FIXED operands to a method
 * (`Class#m=net:api.example.com,env:API_KEY`, see [[EffectTable]]); a library uses this
 * to say which host its client talks to. They join `known` for every call of that
 * method, and such a call counts as resolved for that effect even when no argument is
 * read: the operand does not depend on the arguments.
 */
object StaticOperands {

  /**
   * What is known about one effect's operands in one tool. `commands` is filled for
   * `exec` only: one argument vector per distinct call site whose command name is
   * known, `None` standing for an argument that is not a literal.
   */
  final case class Operands(known: Seq[String], unresolved: Boolean,
                            commands: Seq[Seq[Option[String]]] = Nil)

  /** A statically known string, or what is known about it. */
  private sealed trait Str
  private final case class Exact(value: String) extends Str
  private final case class Prefix(value: String) extends Str
  private final case class EnvVar(name: String) extends Str

  /** Resolution depth bound: a `val` chain longer than this is not followed. */
  private val Fuel = 16

  private val FilesReadPath: Set[String] =
    Set("readText", "readLines", "readBytes", "exists", "isDirectory", "isFile", "size",
        "list", "listFiles", "glob")
  private val FilesWritePath: Set[String] =
    Set("writeText", "writeBytes", "writeLines", "appendText", "delete", "mkdirs")
  private val FilesCopyLike: Set[String] = Set("copy", "copyDir", "move")
  private val HttpUrlFirst: Set[String] =
    Set("get", "post", "put", "delete", "postJson", "getResponse", "postResponse")
  /** `Http.Request` methods that return a copy with the same URL (the builder steps). */
  private val HttpRequestSteps: Set[String] =
    Set("header", "headers", "body", "timeoutSeconds", "timeoutMillis")

  /**
   * The statically known operands of `tool`, per effect, in [[Effect.all]] order. Only
   * effects with at least one known operand appear; for the rest the plan keeps its
   * previous rendering.
   */
  def forTool(tool: MethodDefinition, units: collection.Set[EffectInference.Unit0],
              classes: Seq[ClassDefinition],
              table: EffectTable.Table = EffectTable.builtin): Seq[(Effect, Operands)] = {
    val walk = ToolOperands.inOnion
    if (walk == null) standInForTool(tool, units, classes, table)
    else {
      val knownOps = mutable.LinkedHashMap[Effect, mutable.LinkedHashSet[String]]()
      val open = mutable.Set[Effect]()
      val argvs = mutable.LinkedHashSet[Seq[Option[String]]]()
      walk.collect(tool, units, classes, table, new ToolOperandSink {
        def known(effect: String, operand: String): Unit =
          knownOps.getOrElseUpdate(Effect.parse(effect).get, mutable.LinkedHashSet[String]()) += operand
        def unresolved(effect: String): Unit = open += Effect.parse(effect).get
        def command(argv: java.util.List[String]): Unit = argvs += argv.asScala.toSeq.map(Option(_))
      })
      val found = operandsOf(knownOps, open, argvs)
      if (onion.compiler.StandIns.checking && found != standInForTool(tool, units, classes, table))
        EffectParts.disagree(s"the static operands of ${tool.name}")
      found
    }
  }

  private def operandsOf(known: mutable.LinkedHashMap[Effect, mutable.LinkedHashSet[String]],
                         unresolved: mutable.Set[Effect],
                         commands: mutable.LinkedHashSet[Seq[Option[String]]]): Seq[(Effect, Operands)] =
    Effect.all.flatMap { e =>
      known.get(e).filter(_.nonEmpty).map(ops => e -> Operands(ops.toSeq, unresolved.contains(e),
        if (e == Effect.Exec) commands.toSeq else Nil))
    }

  private def standInForTool(tool: MethodDefinition, units: collection.Set[EffectInference.Unit0],
                             classes: Seq[ClassDefinition],
                             table: EffectTable.Table): Seq[(Effect, Operands)] = {
    val known = mutable.LinkedHashMap[Effect, mutable.LinkedHashSet[String]]()
    val unresolved = mutable.Set[Effect]()
    val commands = mutable.LinkedHashSet[Seq[Option[String]]]()
    val seen = mutable.Set[EffectInference.Unit0](tool)
    val queue = mutable.Queue[EffectInference.Unit0](tool)
    while (queue.nonEmpty) {
      val unit = queue.dequeue()
      val facts = EffectInference.bodyFacts(unit, units, classes, table)
      val locals = singleAssignmentVals(unit, facts)
      unresolved ++= facts.unsitedEffects
      for (site <- facts.sites; effect <- site.effects) {
        // Fixed operands the effect table attaches to the callee (`Class#m=net:host`):
        // known for every call of it, whatever its arguments are.
        val fixed = site.tableOperands.collect { case (`effect`, op) => op }
        for (op <- fixed) {
          known.getOrElseUpdate(effect, mutable.LinkedHashSet[String]()) += op
          if (effect == Effect.Exec) commands += Seq(Some(op))
        }
        operand(site, effect, locals) match {
          case Some(op) =>
            known.getOrElseUpdate(effect, mutable.LinkedHashSet[String]()) += op
            if (effect == Effect.Exec) procArgv(site, locals).foreach(commands += _)
          case None     => if (fixed.isEmpty) unresolved += effect
        }
      }
      for (callee <- facts.callees if !seen.contains(callee)) {
        seen += callee
        queue.enqueue(callee)
      }
    }
    operandsOf(known, unresolved, commands)
  }

  /**
   * The contract fragment for `operands` — `"staticOperands":{"net":{"known":[...],
   * "unresolved":false},...}` — or None when nothing is known (the contract then stays
   * byte-for-byte what it was). An `exec` entry also carries
   * `"commands":[["gh","pr","list",null,...],...]`, each call site's argument vector
   * with `null` for an argument that is not a literal; `known` stays the command names.
   */
  def contractFragment(operands: Seq[(Effect, Operands)]): Option[String] = {
    val text = EffectText.inOnion
    if (text == null || operands.isEmpty) standInContractFragment(operands)
    else {
      val entries = operands.map { case (e, ops) =>
        val commands =
          if (ops.commands.isEmpty) null
          else ops.commands.map(argv => java.util.Arrays.asList(argv.map(_.orNull)*)).asJava
        text.operandsEntry(e.name, ops.known.toArray, ops.unresolved, commands)
      }
      val found = Some(text.operandsFragment(entries.toArray))
      if (onion.compiler.StandIns.checking && found != standInContractFragment(operands))
        EffectParts.disagree("the staticOperands of a contract")
      found
    }
  }

  private def standInContractFragment(operands: Seq[(Effect, Operands)]): Option[String] =
    if (operands.isEmpty) None
    else Some(operands.map { case (e, ops) =>
      val known = ops.known.map(quote).mkString("[", ",", "]")
      val commands =
        if (ops.commands.isEmpty) ""
        else ops.commands.map(_.map(_.fold("null")(quote)).mkString("[", ",", "]"))
          .mkString(""","commands":[""", ",", "]")
      s""""${e.name}":{"known":$known,"unresolved":${ops.unresolved}$commands}"""
    }.mkString("\"staticOperands\":{", ",", "}"))

  private def quote(s: String): String = "\"" + standInJsonEscape(s) + "\""

  /**
   * Inserts `fragment` as the last key of `tool`'s entry in the contract JSON built by
   * Rewriting (`{"tool":"name","params":...,"capabilities":[...]}`). Returns the
   * contract unchanged if the entry cannot be found — a plan without literal operands
   * is the old plan, never a broken one.
   */
  def insertIntoContract(contract: String, toolName: String, fragment: String): String = {
    val text = EffectText.inOnion
    if (text == null) standInInsertIntoContract(contract, toolName, fragment)
    else {
      val found = text.insertIntoContract(contract, toolName, fragment)
      if (onion.compiler.StandIns.checking && found != standInInsertIntoContract(contract, toolName, fragment))
        EffectParts.disagree(s"the contract of $toolName")
      found
    }
  }

  private def standInInsertIntoContract(contract: String, toolName: String, fragment: String): String = {
    val head = "{\"tool\":\"" + standInJsonEscape(toolName) + "\",\"params\":"
    val start = contract.indexOf(head)
    if (start < 0) return contract
    val capsKey = "\"capabilities\":["
    val capsAt = contract.indexOf(capsKey, start)
    if (capsAt < 0) return contract
    // Capability entries are `name` or `name(param)` (anything else is E0079 and
    // never reaches here), so the first `]}` after the key closes this entry.
    val close = contract.indexOf("]}", capsAt + capsKey.length)
    if (close < 0) return contract
    contract.substring(0, close + 1) + "," + fragment + contract.substring(close + 1)
  }

  def jsonEscape(s: String): String = {
    val text = EffectText.inOnion
    if (text == null) standInJsonEscape(s)
    else {
      val found = text.jsonEscape(s)
      if (onion.compiler.StandIns.checking && found != standInJsonEscape(s)) EffectParts.disagree(s"the JSON text of $s")
      found
    }
  }

  private def standInJsonEscape(s: String): String =
    s.flatMap {
      case '"'  => "\\\""
      case '\\' => "\\\\"
      case '\n' => "\\n"
      case '\r' => "\\r"
      case '\t' => "\\t"
      case c if c < ' ' => f"\\u${c.toInt}%04x"
      case c    => c.toString
    }

  // ---- locals ------------------------------------------------------------------

  /** Locals of the unit's own frame that are immutable and written exactly once, at
   *  the body's top frame (not from inside a closure), mapped to their initializer. */
  private def singleAssignmentVals(unit: EffectInference.Unit0,
                                   facts: EffectInference.BodyFacts): Map[Int, Term] = {
    val frame = unit match {
      case md: MethodDefinition       => md.getFrame
      case cd: ConstructorDefinition  => cd.frame
      case _                          => null
    }
    if (frame == null) return Map.empty
    val immutable = frame.allBindings.filter(b => !b.isMutable).map(_.index).toSet
    facts.localWrites.groupBy(_._1).collect {
      case (index, Seq((_, value, 0))) if immutable.contains(index) => index -> value
    }
  }

  // ---- the operand table ---------------------------------------------------------

  /** Locals as the reader written in Onion takes them. */
  private def javaLocals(locals: Map[Int, Term]): java.util.Map[Integer, Term] = {
    val out = new java.util.HashMap[Integer, Term]()
    for ((k, v) <- locals) out.put(Integer.valueOf(k), v)
    out
  }

  private def operand(site: EffectInference.ExternalSite, effect: Effect,
                      locals: Map[Int, Term]): Option[String] = {
    val reader = OperandReader.inOnion
    if (reader == null) standInOperand(site, effect, locals)
    else {
      val found = Option(reader.operand(site.className, site.methodName, site.method, site.target,
        site.args.toArray, site.depth, effect.name, javaLocals(locals)))
      if (onion.compiler.StandIns.checking) {
        val expected = standInOperand(site, effect, locals)
        if (found != expected)
          throw new IllegalStateException(s"the parts written in Onion and their Scala stand-ins disagree: the operand of ${site.className}#${site.methodName}, $found against $expected")
      }
      found
    }
  }

  private def standInOperand(site: EffectInference.ExternalSite, effect: Effect,
                             locals: Map[Int, Term]): Option[String] = {
    def arg(i: Int): Option[Str] =
      if (i < site.args.length) resolve(site.args(i), locals, site.depth, Fuel) else None
    def stringParam(i: Int): Boolean =
      site.method != null && i < site.method.arguments.length && isString(site.method.arguments(i))

    (site.className, site.methodName, effect) match {
      case ("onion.Files", m, Effect.Read) if FilesReadPath(m) && stringParam(0)  => path(arg(0))
      case ("onion.Files", m, Effect.Write) if FilesWritePath(m) && stringParam(0) => path(arg(0))
      case ("onion.Files", m, Effect.Read) if FilesCopyLike(m) && stringParam(0)   => path(arg(0))
      case ("onion.Files", m, Effect.Write) if FilesCopyLike(m) && stringParam(1)  => path(arg(1))
      case ("onion.FileResource", _, Effect.Read | Effect.Write) =>
        path(resource(site.target, locals, site.depth, "file", "onion.FileResource", Fuel))
      case ("onion.Http", m, Effect.Net) if HttpUrlFirst(m) && stringParam(0) => host(arg(0))
      case ("onion.HttpResource", _, Effect.Net) =>
        host(resource(site.target, locals, site.depth, "http", "onion.HttpResource", Fuel))
      case ("onion.Http$Request", "send" | "sendOrThrow", Effect.Net) =>
        host(httpRequest(site.target, locals, site.depth, Fuel))
      case ("onion.Net", "connect", Effect.Net) if stringParam(0) => exactOrEnv(arg(0))
      case ("onion.Proc", "capture" | "run" | "exec", Effect.Exec)          => command(site, 0, locals)
      case ("onion.Proc", "captureIn" | "runIn" | "execIn", Effect.Exec)    => command(site, 1, locals)
      case ("java.lang.System", "getenv", Effect.Env) if site.args.length == 1 => envName(arg(0))
      case ("onion.Config", "getEnv", Effect.Env) if stringParam(0)            => envName(arg(0))
      case _ => None
    }
  }

  private def isString(t: TypedAST.Type): Boolean = t match {
    case null              => false
    case n: NullableType   => isString(n.innerType)
    case other             => other.name == "java.lang.String"
  }

  /** The command name of a varargs `Proc` call: the first element of the packed array. */
  private def command(site: EffectInference.ExternalSite, index: Int,
                      locals: Map[Int, Term]): Option[String] =
    if (index >= site.args.length) None
    else site.args(index) match {
      case a: NewArrayWithValues if a.values.nonEmpty =>
        exactOrEnv(resolve(a.values(0), locals, site.depth, Fuel))
      case _ => None
    }

  /**
   * The whole argument vector of a varargs `Proc` call whose command name is known: the
   * name as [[command]] reads it, then each further argument if it is an exact literal
   * (or a once-assigned `val` of one), `None` otherwise. A literal PREFIX is not an
   * argument (`"updated:>=" + since` is not `updated:>=`), and neither is an env var:
   * its value is not in the source.
   */
  private def procArgv(site: EffectInference.ExternalSite,
                       locals: Map[Int, Term]): Option[Seq[Option[String]]] = {
    val reader = OperandReader.inOnion
    if (reader == null) standInArgv(site, locals)
    else {
      val argv = reader.argv(site.className, site.methodName, site.args.toArray, site.depth, javaLocals(locals))
      val found = Option(argv).map(_.asScala.toSeq.map(Option(_)))
      if (onion.compiler.StandIns.checking) {
        val expected = standInArgv(site, locals)
        if (found != expected)
          throw new IllegalStateException(s"the parts written in Onion and their Scala stand-ins disagree: the command line of ${site.className}#${site.methodName}, $found against $expected")
      }
      found
    }
  }

  private def standInArgv(site: EffectInference.ExternalSite,
                          locals: Map[Int, Term]): Option[Seq[Option[String]]] = {
    val index = site.methodName match {
      case "capture" | "run" | "exec"       => 0
      case "captureIn" | "runIn" | "execIn" => 1
      case _                                => return None
    }
    if (site.className != "onion.Proc" || index >= site.args.length) None
    else site.args(index) match {
      case a: NewArrayWithValues if a.values.nonEmpty =>
        command(site, index, locals).map { name =>
          Option(name) +: a.values.toSeq.drop(1).map { v =>
            resolve(v, locals, site.depth, Fuel) match {
              case Some(Exact(x)) => Some(x)
              case _              => None
            }
          }
        }
      case _ => None
    }
  }

  private def exactOrEnv(s: Option[Str]): Option[String] = s match {
    case Some(Exact(v)) if v.nonEmpty => Some(v)
    case Some(EnvVar(n))              => Some("$" + n)
    case _                            => None
  }

  private def path(s: Option[Str]): Option[String] = exactOrEnv(s)

  private def envName(s: Option[Str]): Option[String] = s match {
    case Some(Exact(v)) if v.nonEmpty => Some(v)
    case _                            => None
  }

  private val Scheme = """^[A-Za-z][A-Za-z0-9+.\-]*://""".r

  /** The host (with port, without any user-info) of a known URL. A prefix counts only
   *  when it already runs past the authority (`/`, `?` or `#` follows the host). */
  private def host(s: Option[Str]): Option[String] = s match {
    case Some(EnvVar(n))  => Some("$" + n)
    case Some(Exact(u))   => authority(u, complete = true)
    case Some(Prefix(u))  => authority(u, complete = false)
    case _                => None
  }

  private def authority(url: String, complete: Boolean): Option[String] =
    Scheme.findPrefixMatchOf(url).flatMap { m =>
      val rest = url.substring(m.end)
      val end = rest.indexWhere(c => c == '/' || c == '?' || c == '#')
      if (end < 0 && !complete) None
      else {
        val auth = if (end < 0) rest else rest.substring(0, end)
        val hostPort = auth.substring(auth.lastIndexOf('@') + 1)
        if (hostPort.isEmpty) None else Some(hostPort)
      }
    }

  // ---- the resolver --------------------------------------------------------------

  private def is(m: TypedAST.Method, cls: String, name: String): Boolean =
    m != null && m.name == name && m.affiliation != null && m.affiliation.name == cls

  private def resolve(t: Term, locals: Map[Int, Term], depth: Int, fuel: Int): Option[Str] =
    if (fuel <= 0) None
    else t match {
      case s: StringValue   => Option(s.value).map(Exact(_))
      case a: AsInstanceOf  => resolve(a.target, locals, depth, fuel - 1)
      case n: NonNullAssert => resolve(n.target, locals, depth, fuel - 1)
      case r: RefLocal if r.frame == depth =>
        // The initializer was written at the body's top frame (depth 0).
        locals.get(r.index).flatMap(v => resolve(v, locals, 0, fuel - 1))
      case c: CallStatic if is(c.method, "java.lang.String", "valueOf") && c.parameters.length == 1 =>
        resolve(c.parameters(0), locals, depth, fuel - 1)
      case c: CallStatic if is(c.method, "java.lang.System", "getenv") && c.parameters.length == 1 =>
        resolve(c.parameters(0), locals, depth, fuel - 1) match {
          case Some(Exact(n)) if n.nonEmpty => Some(EnvVar(n))
          case _                            => None
        }
      case c: Call if is(c.method, "java.lang.String", "concat") && c.parameters.length == 1 =>
        concat(resolve(c.target, locals, depth, fuel - 1), resolve(c.parameters(0), locals, depth, fuel - 1))
      case c: Call if is(c.method, "java.lang.StringBuilder", "toString") && c.parameters.isEmpty =>
        builder(c.target, locals, depth, fuel - 1)
      case _ => None
    }

  /** A fresh `StringBuilder` chain, as string interpolation lowers to. */
  private def builder(t: Term, locals: Map[Int, Term], depth: Int, fuel: Int): Option[Str] =
    if (fuel <= 0) None
    else t match {
      case n: NewObject if n.parameters.isEmpty && n.constructor.affiliation != null
          && n.constructor.affiliation.name == "java.lang.StringBuilder" => Some(Exact(""))
      case c: Call if is(c.method, "java.lang.StringBuilder", "append") && c.parameters.length == 1 =>
        concat(builder(c.target, locals, depth, fuel - 1), resolve(c.parameters(0), locals, depth, fuel - 1))
      case _ => None
    }

  /** Only an exact left part survives a concatenation; anything unknown after it turns
   *  the result into a prefix, and anything unknown before it loses everything. */
  private def concat(left: Option[Str], right: Option[Str]): Option[Str] = (left, right) match {
    case (Some(Exact(a)), Some(Exact(b))) => Some(Exact(a + b))
    case (Some(Exact(a)), _)              => if (a.nonEmpty) Some(Prefix(a)) else None
    case (Some(Prefix(a)), _)             => Some(Prefix(a))
    case _                                => None
  }

  /** The URL an `Http.Request` receiver was built from: back through its builder steps
   *  (`.header(..)`, `.body(..)`, ...) and once-assigned `val`s to `Http::request(m, url)`. */
  private def httpRequest(t: Term, locals: Map[Int, Term], depth: Int, fuel: Int): Option[Str] =
    if (fuel <= 0 || t == null) None
    else t match {
      case a: AsInstanceOf  => httpRequest(a.target, locals, depth, fuel - 1)
      case n: NonNullAssert => httpRequest(n.target, locals, depth, fuel - 1)
      case r: RefLocal if r.frame == depth =>
        locals.get(r.index).flatMap(v => httpRequest(v, locals, 0, fuel - 1))
      case c: Call if c.method != null && HttpRequestSteps(c.method.name) && c.method.affiliation != null
          && c.method.affiliation.name == "onion.Http$Request" =>
        httpRequest(c.target, locals, depth, fuel - 1)
      case c: CallStatic if is(c.method, "onion.Http", "request") && c.parameters.length == 2 =>
        resolve(c.parameters(1), locals, depth, fuel - 1)
      case _ => None
    }

  /** The path/URL a `FileResource`/`HttpResource` receiver was built from. */
  private def resource(t: Term, locals: Map[Int, Term], depth: Int, factory: String,
                       cls: String, fuel: Int): Option[Str] =
    if (fuel <= 0 || t == null) None
    else t match {
      case a: AsInstanceOf  => resource(a.target, locals, depth, factory, cls, fuel - 1)
      case n: NonNullAssert => resource(n.target, locals, depth, factory, cls, fuel - 1)
      case r: RefLocal if r.frame == depth =>
        locals.get(r.index).flatMap(v => resource(v, locals, 0, factory, cls, fuel - 1))
      case c: CallStatic if is(c.method, "onion.Resources", factory) && c.parameters.length == 1 =>
        resolve(c.parameters(0), locals, depth, fuel - 1)
      case n: NewObject if n.parameters.length == 1 && n.constructor.affiliation != null
          && n.constructor.affiliation.name == cls =>
        resolve(n.parameters(0), locals, depth, fuel - 1)
      case _ => None
    }
}

/**
 * What `--plan` reads off one external call, as the version written in Onion
 * (`src/main/onion-late/onion/compiler/effects/OnionStaticOperands.on`, a late source
 * loaded by name) answers it. [[StaticOperands]] keeps its Scala bodies as the stand-in.
 */
trait OperandReader {
  /** The operand of the effect named `effect` at one call, or null when it is not known. */
  def operand(className: String, methodName: String, method: TypedAST.Method, target: Term,
              args: Array[Term], depth: Int, effect: String, locals: java.util.Map[Integer, Term]): String
  /** A `Proc` call's argument vector (null for an argument that is not a literal), or null. */
  def argv(className: String, methodName: String, args: Array[Term], depth: Int,
           locals: java.util.Map[Integer, Term]): java.util.List[String]
}

object OperandReader {
  private val chosen: OperandReader =
    if (System.getProperty("onion.effects", "onion") == "scala") null
    else
      try Class.forName("onion.compiler.effects.OnionStaticOperands").getConstructor().newInstance().asInstanceOf[OperandReader]
      catch { case _: ClassNotFoundException => null }

  /** The reader written in Onion; null in the build step that compiles it, with `-Donion.effects=scala` and inside [[onion.compiler.StandIns.run]]. */
  def inOnion: OperandReader = if (chosen == null || onion.compiler.StandIns.forced) null else chosen
}
