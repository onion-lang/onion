package onion.compiler.toolbox

import org.scalatest.funsuite.AnyFunSuite

class MethodInvokerSpec extends AnyFunSuite:
  test("invokes instance and static methods with the runtime argument types"):
    assert(MethodInvoker.call("on", "concat", Array[AnyRef]("ion")) == "onion")
    assert(MethodInvoker.callStatic(classOf[String], "valueOf", Array[AnyRef](new Object)).isInstanceOf[String])

  test("retains the cause of a lookup or invocation failure"):
    val missing = intercept[InvocationException](MethodInvoker.call("onion", "missing", Array.empty[AnyRef]))
    assert(missing.getCause.isInstanceOf[NoSuchMethodException])
    val thrown = intercept[InvocationException](MethodInvoker.callStatic(classOf[Integer], "valueOf", Array[AnyRef]("onion")))
    assert(thrown.getCause.isInstanceOf[java.lang.reflect.InvocationTargetException])
    assert(thrown.getCause.getCause.isInstanceOf[NumberFormatException])
