package onion.compiler

import org.scalatest.funsuite.AnyFunSuite
import scala.jdk.CollectionConverters.*

class ClassTablesSpec extends AnyFunSuite:
  private final case class Entry(name: String, id: Int) extends Named

  test("ordered lookups replace an entry without moving it or changing earlier views"):
    val table = new OrderedTable[Entry]()
    val a = Entry("a", 1)
    val b = Entry("b", 2)
    table.add(a)
    table.add(b)
    val before = table.values()
    val next = Entry("a", 3)
    table.add(next)
    assert(before.asScala.toList == List(a, b))
    assert(table.values().asScala.toList == List(next, b))
    assert(table.getOrNull("a") == next)
    assert(table.getOrNull("absent") == null)
    assert(table.size() == 2)

  test("overload lookup preserves old lists and reuses the full list until a write"):
    val table = new MultiTable[Entry]()
    val first = Entry("run", 1)
    val second = Entry("run", 2)
    assert(!table.add(first))
    val before = table.get("run")
    val all = table.values()
    assert(table.get("absent").isEmpty)
    assert(table.values() eq all)
    assert(table.add(second))
    assert(before.asScala.toList == List(first))
    assert(all.asScala.toList == List(first))
    assert(table.get("run").asScala.toList == List(first, second))
    assert(table.values().asScala.toList == List(first, second))
    intercept[UnsupportedOperationException](table.get("run").clear())

  test("method traversal agrees with the seed across resizes, overloads and colliding names"):
    val groups = scala.collection.mutable.HashMap.empty[String, List[Entry]]
    val table = new MultiTable[Entry]()
    val names = List("Aa", "BB", "Aa", "foo", "copy", "toString") ++ (1 to 80).map(i => s"method$i")
    names.zipWithIndex.foreach: (name, id) =>
      val item = Entry(name, id)
      groups(name) = groups.getOrElse(name, Nil) :+ item
      table.add(item)
      assert(table.values().asScala.toList == groups.values.toList.flatten)

  test("shared classes and their arrays have a single identity across compilations"):
    val first = new ClassTable("", Some(ClassTable.shared))
    val second = new ClassTable("", Some(ClassTable.shared))
    val text = first.loadRequired("java.lang.String")
    assert(second.loadRequired("java.lang.String") eq text)
    assert(first.loadArray(text, 1) eq second.loadArray(text, 1))
    assert(first.loadDottedOrNull("java.util.Map.Entry") eq first.loadRequired("java.util.Map$Entry"))
    assert(first.load("java.lang.DoesNotExist").isEmpty)
    assert(first.loadOrNull("java.lang.DoesNotExist") == null)

  test("a compiler source under onion.* cannot seed the next run's shared array cache"):
    val name = "onion.compiler.RecompiledComponent"
    val first = TypedAST.ClassDefinition.newClass(0, name)
    val next = TypedAST.ClassDefinition.newClass(0, name)
    val table = ClassTable.shared
    val a = table.loadArray(first, 1)
    val b = table.loadArray(next, 1)
    assert(a.component eq first)
    assert(b.component eq next)
    assert(a ne b)

  test("applied types retain a stable cache key when a caller reuses an argument list"):
    val owner = TypedAST.ClassDefinition.newClass(0, "Pair")
    val args = new java.util.ArrayList[TypedAST.Type]()
    args.add(TypedAST.BasicType.INT)
    args.add(TypedAST.BasicType.LONG)
    val pair = TypedAST.AppliedClassType(owner, args)
    args.set(0, TypedAST.BasicType.DOUBLE)
    assert(pair.typeArguments.head eq TypedAST.BasicType.INT)
    assert(!(TypedAST.AppliedClassType(owner, args) eq pair))
    args.set(0, TypedAST.BasicType.INT)
    assert(TypedAST.AppliedClassType(owner, args) eq pair)
