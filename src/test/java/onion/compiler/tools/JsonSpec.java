package onion.compiler.tools;

import org.junit.Test;

public class JsonSpec extends ShellTest {
    // Json library
    // parse() - primitives

    // parses null
    @Test public void test1ParsesNull() {
        var result = run("""

            import { onion.Json; }
            class Test {
            public:
              static def main(args: String[]): String {
                val obj = Json::parse("null")
                if (obj == null) {
                  return "null"
                } else {
                  return "not null"
                }
              }
            }
            """, "None");
        assertSuccess("null", result);
    }

    // parses true
    @Test public void test2ParsesTrue() {
        var result = run("""

            import { onion.Json; }
            class Test {
            public:
              static def main(args: String[]): String {
                val obj = Json::parse("true")
                return obj.toString()
              }
            }
            """, "None");
        assertSuccess("true", result);
    }

    // parses false
    @Test public void test3ParsesFalse() {
        var result = run("""

            import { onion.Json; }
            class Test {
            public:
              static def main(args: String[]): String {
                val obj = Json::parse("false")
                return obj.toString()
              }
            }
            """, "None");
        assertSuccess("false", result);
    }

    // parses integer
    @Test public void test4ParsesInteger() {
        var result = run("""

            import { onion.Json; }
            class Test {
            public:
              static def main(args: String[]): String {
                val obj = Json::parse("42")
                return obj.toString()
              }
            }
            """, "None");
        assertSuccess("42", result);
    }

    // parses negative integer
    @Test public void test5ParsesNegativeInteger() {
        var result = run("""

            import { onion.Json; }
            class Test {
            public:
              static def main(args: String[]): String {
                val obj = Json::parse("-123")
                return obj.toString()
              }
            }
            """, "None");
        assertSuccess("-123", result);
    }

    // parses floating-point
    @Test public void test6ParsesFloatingPoint() {
        var result = run("""

            import { onion.Json; }
            class Test {
            public:
              static def main(args: String[]): String {
                val obj = Json::parse("3.14")
                return obj.toString()
              }
            }
            """, "None");
        assertSuccess("3.14", result);
    }

    // parses simple string
    @Test public void test7ParsesSimpleString() {
        var result = run("""

            import { onion.Json; }
            class Test {
            public:
              static def main(args: String[]): String {
                val obj = Json::parse("\\"hello\\"")
                return obj.toString()
              }
            }
            """, "None");
        assertSuccess("hello", result);
    }
    // parse() - arrays

    // parses empty array
    @Test public void test8ParsesEmptyArray() {
        var result = run("""

            import { onion.Json; }
            class Test {
            public:
              static def main(args: String[]): String {
                val obj = Json::parse("[]")
                return Json::stringify(obj)
              }
            }
            """, "None");
        assertSuccess("[]", result);
    }

    // parses array with numbers
    @Test public void test9ParsesArrayWithNumbers() {
        var result = run("""

            import { onion.Json; }
            class Test {
            public:
              static def main(args: String[]): String {
                val obj = Json::parse("[1,2,3]")
                return Json::stringify(obj)
              }
            }
            """, "None");
        assertSuccess("[1,2,3]", result);
    }

    // parses array with mixed types
    @Test public void test10ParsesArrayWithMixedTypes() {
        var result = run("""

            import { onion.Json; }
            class Test {
            public:
              static def main(args: String[]): String {
                val obj = Json::parse("[1,\\"hello\\",true,null]")
                return Json::stringify(obj)
              }
            }
            """, "None");
        assertSuccess("[1,\"hello\",true,null]", result);
    }
    // parse() - objects

    // parses empty object
    @Test public void test11ParsesEmptyObject() {
        var result = run("""

            import { onion.Json; }
            class Test {
            public:
              static def main(args: String[]): String {
                val obj = Json::parse("{}")
                return Json::stringify(obj)
              }
            }
            """, "None");
        assertSuccess("{}", result);
    }

    // parses simple object
    @Test public void test12ParsesSimpleObject() {
        var result = run("""

            import { onion.Json; java.util.Map; }
            class Test {
            public:
              static def main(args: String[]): String {
                val obj = Json::parse("{\\"name\\": \\"John\\", \\"age\\": 30}")
                val name: String = Json::getString(obj, "name")
                val age: Integer = Json::getInt(obj, "age")
                return name + ":" + age.toString()
              }
            }
            """, "None");
        assertSuccess("John:30", result);
    }

    // parses nested object
    @Test public void test13ParsesNestedObject() {
        var result = run("""

            import { onion.Json; }
            class Test {
            public:
              static def main(args: String[]): String {
                val obj = Json::parse("{\\"person\\": {\\"name\\": \\"Alice\\"}}")
                val person = Json::get(obj, "person")
                val name: String = Json::getString(person, "name")
                return name
              }
            }
            """, "None");
        assertSuccess("Alice", result);
    }
    // parse() - escape sequences

    // parses escaped quote
    @Test public void test14ParsesEscapedQuote() {
        var result = run("""

            import { onion.Json; }
            class Test {
            public:
              static def main(args: String[]): String {
                val obj = Json::parse("\\"say \\\\\\"hello\\\\\\"\\"")
                return obj.toString()
              }
            }
            """, "None");
        assertSuccess("say \"hello\"", result);
    }

    // parses escaped backslash
    @Test public void test15ParsesEscapedBackslash() {
        var result = run("""

            import { onion.Json; }
            class Test {
            public:
              static def main(args: String[]): String {
                val obj = Json::parse("\\"path\\\\\\\\file\\"")
                return obj.toString()
              }
            }
            """, "None");
        assertSuccess("path\\file", result);
    }

    // parses newline escape
    @Test public void test16ParsesNewlineEscape() {
        var result = run("""

            import { onion.Json; }
            class Test {
            public:
              static def main(args: String[]): String {
                val obj = Json::parse("\\"line1\\\\nline2\\"")
                val s: String = obj.toString()
                if (s.contains("\\n")) {
                  return "has newline"
                } else {
                  return "no newline"
                }
              }
            }
            """, "None");
        assertSuccess("has newline", result);
    }
    // stringify()

    // stringifies null
    @Test public void test17StringifiesNull() {
        var result = run("""

            import { onion.Json; }
            class Test {
            public:
              static def main(args: String[]): String {
                return Json::stringify(null)
              }
            }
            """, "None");
        assertSuccess("null", result);
    }

    // stringifies boolean
    @Test public void test18StringifiesBoolean() {
        var result = run("""

            import { onion.Json; }
            class Test {
            public:
              static def main(args: String[]): String {
                val t = Json::parse("true")
                val f = Json::parse("false")
                return Json::stringify(t) + "," + Json::stringify(f)
              }
            }
            """, "None");
        assertSuccess("true,false", result);
    }

    // stringifies number
    @Test public void test19StringifiesNumber() {
        var result = run("""

            import { onion.Json; }
            class Test {
            public:
              static def main(args: String[]): String {
                return Json::stringify(new Integer(42))
              }
            }
            """, "None");
        assertSuccess("42", result);
    }

    // stringifies string
    @Test public void test20StringifiesString() {
        var result = run("""

            import { onion.Json; }
            class Test {
            public:
              static def main(args: String[]): String {
                return Json::stringify("hello")
              }
            }
            """, "None");
        assertSuccess("\"hello\"", result);
    }

    // stringifies empty array
    @Test public void test21StringifiesEmptyArray() {
        var result = run("""

            import { onion.Json; java.util.List; }
            class Test {
            public:
              static def main(args: String[]): String {
                val arr: List[Object] = Json::array()
                return Json::stringify(arr)
              }
            }
            """, "None");
        assertSuccess("[]", result);
    }

    // stringifies array with values
    @Test public void test22StringifiesArrayWithValues() {
        var result = run("""

            import { onion.Json; java.util.List; }
            class Test {
            public:
              static def main(args: String[]): String {
                val arr: List[Object] = Json::array()
                arr.add(new Integer(1))
                arr.add(new Integer(2))
                arr.add(new Integer(3))
                return Json::stringify(arr)
              }
            }
            """, "None");
        assertSuccess("[1,2,3]", result);
    }

    // stringifies empty object
    @Test public void test23StringifiesEmptyObject() {
        var result = run("""

            import { onion.Json; java.util.Map; }
            class Test {
            public:
              static def main(args: String[]): String {
                val obj: Map[String, Object] = Json::object()
                return Json::stringify(obj)
              }
            }
            """, "None");
        assertSuccess("{}", result);
    }

    // stringifies object with values
    @Test public void test24StringifiesObjectWithValues() {
        var result = run("""

            import { onion.Json; java.util.Map; }
            class Test {
            public:
              static def main(args: String[]): String {
                val obj: Map[String, Object] = Json::object()
                obj.put("name", "John")
                obj.put("age", new Integer(30))
                return Json::stringify(obj)
              }
            }
            """, "None");
        assertSuccess("{\"name\":\"John\",\"age\":30}", result);
    }

    // escapes special characters in strings
    @Test public void test25EscapesSpecialCharactersInStrings() {
        var result = run("""

            import { onion.Json; }
            class Test {
            public:
              static def main(args: String[]): String {
                return Json::stringify("line1\\nline2")
              }
            }
            """, "None");
        assertSuccess("\"line1\\nline2\"", result);
    }
    // #2993: a Java array or a non-List Collection was written as a quoted toString()
    // ("[I@2d1dee39", "[a]") instead of a JSON array.

    // writes a primitive array and a String array as JSON arrays
    @Test public void test26WritesAPrimitiveArrayAndAStringArrayAsJSONArrays() {
        var result = run("""

            import { onion.Json; }
            class Test {
            public:
              static def main(args: String[]): String {
                val arr = new Int[3]
                arr[0] = 1
                val names = new String[2]
                names[0] = "x"
                names[1] = "y"
                val empty = new Long[0]
                return Json::stringify(arr) + " " + Json::stringify(names) + " " + Json::stringify(empty)
              }
            }
            """, "None");
        assertSuccess("[1,0,0] [\"x\",\"y\"] []", result);
    }

    // writes a Set, and an array or Set nested in a Map, as JSON arrays
    @Test public void test27WritesASetAndAnArrayOrSetNestedInAMapAsJSONArrays() {
        var result = run("""

            import { onion.Json; java.util.LinkedHashSet; }
            class Test {
            public:
              static def main(args: String[]): String {
                val s = new LinkedHashSet[String]()
                s.add("b")
                s.add("a")
                val bytes = new Byte[2]
                bytes[1] = 7 as Byte
                return Json::stringify(s) + " " + Json::stringify(["tags": s, "raw": bytes])
              }
            }
            """, "None");
        assertSuccess("[\"b\",\"a\"] {\"tags\":[\"b\",\"a\"],\"raw\":[0,7]}", result);
    }

    // pretty-prints an array like a List
    @Test public void test28PrettyPrintsAnArrayLikeAList() {
        var result = run("""

            import { onion.Json; }
            class Test {
            public:
              static def main(args: String[]): String {
                val arr = new Int[2]
                arr[1] = 5
                if Json::stringifyPretty(arr) == Json::stringifyPretty([0, 5]) { return "same" }
                return "diff"
              }
            }
            """, "None");
        assertSuccess("same", result);
    }
    // stringifyPretty()

    // pretty-prints an object with indentation
    @Test public void test29PrettyPrintsAnObjectWithIndentation() {
        var result = run("""

            import { onion.Json; java.util.Map; }
            class Test {
            public:
              static def main(args: String[]): String {
                val obj: Map[String, Object] = Json::object()
                obj.put("name", "John")
                obj.put("age", new Integer(30))
                return Json::stringifyPretty(obj)
              }
            }
            """, "None");
        assertSuccess("{\n  \"name\": \"John\",\n  \"age\": 30\n}", result);
    }

    // pretty-prints a nested array inside an object
    @Test public void test30PrettyPrintsANestedArrayInsideAnObject() {
        var result = run("""

            import { onion.Json; java.util.Map; java.util.List; }
            class Test {
            public:
              static def main(args: String[]): String {
                val arr: List[Object] = Json::array()
                arr.add(new Integer(2))
                arr.add(new Integer(3))
                val obj: Map[String, Object] = Json::object()
                obj.put("a", new Integer(1))
                obj.put("b", arr)
                return Json::stringifyPretty(obj)
              }
            }
            """, "None");
        assertSuccess("{\n  \"a\": 1,\n  \"b\": [\n    2,\n    3\n  ]\n}", result);
    }
    // round-trip parse and stringify

    // round-trips simple object
    @Test public void test31RoundTripsSimpleObject() {
        var result = run("""

            import { onion.Json; }
            class Test {
            public:
              static def main(args: String[]): String {
                val json1 = "{\\"name\\":\\"John\\",\\"age\\":30}"
                val obj = Json::parse(json1)
                val json2 = Json::stringify(obj)
                return json2
              }
            }
            """, "None");
        assertSuccess("{\"name\":\"John\",\"age\":30}", result);
    }

    // round-trips nested structure
    @Test public void test32RoundTripsNestedStructure() {
        var result = run("""

            import { onion.Json; }
            class Test {
            public:
              static def main(args: String[]): String {
                val json1 = "{\\"data\\":[1,2,3]}"
                val obj = Json::parse(json1)
                val json2 = Json::stringify(obj)
                return json2
              }
            }
            """, "None");
        assertSuccess("{\"data\":[1,2,3]}", result);
    }
    // error handling

    // parseOrNull returns null on error
    @Test public void test33ParseOrNullReturnsNullOnError() {
        var result = run("""

            import { onion.Json; }
            class Test {
            public:
              static def main(args: String[]): String {
                val obj = Json::parseOrNull("{invalid json}")
                if (obj == null) {
                  return "null"
                } else {
                  return "not null"
                }
              }
            }
            """, "None");
        assertSuccess("null", result);
    }
    // helper methods

    // asObject returns null for non-object
    @Test public void test34AsObjectReturnsNullForNonObject() {
        var result = run("""

            import { onion.Json; java.util.Map; }
            class Test {
            public:
              static def main(args: String[]): String {
                val obj = Json::parse("42")
                val m: Map[String, Object] = Json::asObject(obj)
                if (m == null) {
                  return "null"
                } else {
                  return "not null"
                }
              }
            }
            """, "None");
        assertSuccess("null", result);
    }

    // asArray returns null for non-array
    @Test public void test35AsArrayReturnsNullForNonArray() {
        var result = run("""

            import { onion.Json; java.util.List; }
            class Test {
            public:
              static def main(args: String[]): String {
                val obj = Json::parse("42")
                val arr: List[Object] = Json::asArray(obj)
                if (arr == null) {
                  return "null"
                } else {
                  return "not null"
                }
              }
            }
            """, "None");
        assertSuccess("null", result);
    }

    // get() retrieves value by key
    @Test public void test36GetRetrievesValueByKey() {
        var result = run("""

            import { onion.Json; }
            class Test {
            public:
              static def main(args: String[]): String {
                val obj = Json::parse("{\\"key\\": \\"value\\"}")
                val value = Json::get(obj, "key")
                return value.toString()
              }
            }
            """, "None");
        assertSuccess("value", result);
    }

    // getInt() converts number to int
    @Test public void test37GetIntConvertsNumberToInt() {
        var result = run("""

            import { onion.Json; }
            class Test {
            public:
              static def main(args: String[]): String {
                val obj = Json::parse("{\\"count\\": 42}")
                val count: Integer = Json::getInt(obj, "count")
                return count.toString()
              }
            }
            """, "None");
        assertSuccess("42", result);
    }

    // getDouble() converts number to double
    @Test public void test38GetDoubleConvertsNumberToDouble() {
        var result = run("""

            import { onion.Json; }
            class Test {
            public:
              static def main(args: String[]): String {
                val obj = Json::parse("{\\"pi\\": 3.14}")
                return Json::getDouble(obj, "pi").toString()
              }
            }
            """, "None");
        assertSuccess("3.14", result);
    }

    // getBoolean() retrieves boolean value
    @Test public void test39GetBooleanRetrievesBooleanValue() {
        var result = run("""

            import { onion.Json; }
            class Test {
            public:
              static def main(args: String[]): String {
                val obj = Json::parse("{\\"active\\": true}")
                return Json::getBoolean(obj, "active").toString()
              }
            }
            """, "None");
        assertSuccess("true", result);
    }
    // Type inference with Java standard library methods

    // calls size() on asArray() return value
    @Test public void test40CallsSizeOnAsArrayReturnValue() {
        var result = run("""

            import { onion.Json; }
            class Test {
            public:
              static def main(args: String[]): String {
                val json = "[1,2,3]"
                val obj = Json::parse(json)
                val arr = Json::asArray(obj)
                val size = arr.size()
                return "Size: " + size
              }
            }
            """, "None");
        assertSuccess("Size: 3", result);
    }

    // chains method calls on asArray()
    @Test public void test41ChainsMethodCallsOnAsArray() {
        var result = run("""

            import { onion.Json; }
            class Test {
            public:
              static def main(args: String[]): String {
                val size = Json::asArray(Json::parse("[1,2,3]")).size()
                return "Count: " + size
              }
            }
            """, "None");
        assertSuccess("Count: 3", result);
    }

    // calls isEmpty() on asArray() return value
    @Test public void test42CallsIsEmptyOnAsArrayReturnValue() {
        var result = run("""

            import { onion.Json; }
            class Test {
            public:
              static def main(args: String[]): String {
                val arr = Json::asArray(Json::parse("[]"))
                val empty = arr.isEmpty()
                return "Empty: " + empty
              }
            }
            """, "None");
        assertSuccess("Empty: true", result);
    }

    // calls keySet() on asObject() return value
    @Test public void test43CallsKeySetOnAsObjectReturnValue() {
        var result = run("""

            import { onion.Json; }
            class Test {
            public:
              static def main(args: String[]): String {
                val obj = Json::asObject(Json::parse("{\\"a\\":1}"))
                return obj.keySet().toString()
              }
            }
            """, "None");
        assertSuccess("[a]", result);
    }
    // nesting depth

    // parseOrNull returns null on 5000 nested arrays instead of overflowing the stack
    @Test public void test44ParseOrNullReturnsNullOn5000NestedArraysInsteadOfOverflowingTheStack() {
        var result = run("""

            import { onion.Json; }
            class Test {
            public:
              static def main(args: String[]): String {
                val sb = new StringBuilder()
                for var i: Int = 0; i < 5000; i++ { sb.append("[") }
                for var i: Int = 0; i < 5000; i++ { sb.append("]") }
                val deep = Json::parseOrNull(sb.toString())
                var msg: String = "none"
                try {
                  Json::parse(sb.toString())
                } catch e: Json.JsonParseException {
                  msg = "threw"
                }
                return "" + (deep == null) + " " + msg
              }
            }
            """, "None");
        assertSuccess("true threw", result);
    }

    // still parses 400 nested objects
    @Test public void test45StillParses400NestedObjects() {
        var result = run("""

            import { onion.Json; }
            class Test {
            public:
              static def main(args: String[]): String {
                val sb = new StringBuilder()
                for var i: Int = 0; i < 400; i++ { sb.append("{\\"a\\":") }
                sb.append("1")
                for var i: Int = 0; i < 400; i++ { sb.append("}") }
                return "" + (Json::parseOrNull(sb.toString()) != null)
              }
            }
            """, "None");
        assertSuccess("true", result);
    }
}
