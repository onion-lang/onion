### Fixed

- **`m[key] == x` is false when the key is absent.**
  - Before: a NullPointerException, unless the type said `T?`. A `select` on such a value threw as well.
  - Now: `null` equals only `null`, whatever the type says. This also covers a Java method that returned null, and a
    boxed number or boolean against a primitive.
- **`onion --effects` counts what `==` on a nullable operand calls.** Before: an `equals` that prints was missed there.
