package onion.compiler.tools

import org.scalatest.funspec.AnyFunSpec

/** `OnionMath::clamp(v, min, max)` with `min > max` is an error, not a silent `min` (#3526). */
class OnionMathClampBoundsSpec extends AnyFunSpec {

  it("clamp rejects min > max and names both bounds") {
    val e = intercept[IllegalArgumentException](onion.OnionMath.clamp(5.0, 10.0, 0.0))
    assert(e.getMessage.contains("10.0") && e.getMessage.contains("0.0"))
  }

  it("clampInt rejects min > max and names both bounds") {
    val e = intercept[IllegalArgumentException](onion.OnionMath.clampInt(5, 10, 0))
    assert(e.getMessage.contains("10") && e.getMessage.contains("0"))
  }

  it("valid bounds still clamp, including min == max and a NaN value") {
    assert(onion.OnionMath.clamp(5.0, 0.0, 1.0) == 1.0)
    assert(onion.OnionMath.clamp(-5.0, 0.0, 1.0) == 0.0)
    assert(onion.OnionMath.clamp(0.5, 0.0, 1.0) == 0.5)
    assert(onion.OnionMath.clamp(9.0, 3.0, 3.0) == 3.0)
    assert(onion.OnionMath.clamp(Double.NaN, 0.0, 1.0).isNaN)
    assert(onion.OnionMath.clampInt(7, 0, 5) == 5)
    assert(onion.OnionMath.clampInt(-7, 0, 5) == 0)
    assert(onion.OnionMath.clampInt(4, 4, 4) == 4)
  }
}
