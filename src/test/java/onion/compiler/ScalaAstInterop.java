package onion.compiler;

import onion.compiler.environment.AsmRefs;
import onion.compiler.environment.ReflectionRefs;

/** Supply the InnerClasses metadata for Scala's nested TypedAST members. */
public final class ScalaAstInterop {
    private ScalaAstInterop() {}

    public static final class CountingMethod extends AsmRefs.AsmMethodRef {
        public int reads;

        public CountingMethod(org.objectweb.asm.tree.MethodNode node, TypedAST.ClassType owner, ClassTable table) {
            super(node, owner, table, java.util.Collections.emptyMap(), false, null);
        }

        @Override public TypedAST.Type[] arguments() {
            reads++;
            return super.arguments();
        }
    }

    public static TypedAST.ClassType reflectedClass(Class<?> klass, ClassTable table) {
        return new ReflectionRefs.ReflectClassType(klass, table);
    }
}
