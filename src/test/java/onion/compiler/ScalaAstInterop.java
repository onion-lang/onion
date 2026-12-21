package onion.compiler;

import onion.compiler.environment.ReflectionRefs;
import onion.compiler.pipeline.DebugArtifacts;
import scala.Option;
import scala.collection.immutable.Seq;

/** Supply the InnerClasses metadata for Scala's nested TypedAST.ClassDefinition. */
public final class ScalaAstInterop {
    private ScalaAstInterop() {}

    public static TypedAST.ClassType reflectedClass(Class<?> klass, ClassTable table) {
        return new ReflectionRefs.ReflectClassType(klass, table);
    }

    public static Option<Seq<TypedAST.ClassDefinition>> typedClasses(DebugArtifacts artifacts) {
        return artifacts.typedClasses();
    }
}
