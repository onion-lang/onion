package onion.compiler;

import onion.compiler.environment.ReflectionRefs;
import onion.compiler.pipeline.DebugArtifacts;
import onion.compiler.rewrite.RewritingPhase;
import onion.compiler.rewrite.UnitRewriter;
import scala.Option;
import scala.collection.immutable.Seq;

/**
 * javac records the InnerClasses metadata for the Scala AST members in these
 * signatures. Without it, scalac treats AST$Expression and AST.Expression as
 * unrelated types when it reads the class files produced by Onion.
 */
public final class ScalaAstInterop {
    private ScalaAstInterop() {}

    public static TypedAST.ClassType reflectedClass(Class<?> klass, ClassTable table) {
        return new ReflectionRefs.ReflectClassType(klass, table);
    }

    public static Seq<AST.CompilationUnit> rewrite(CompilerConfig config, Seq<AST.CompilationUnit> units) {
        return RewritingPhase.rewrite(config, units);
    }

    public static AST.Expression rewriteExpression(UnitRewriter rewriter, AST.Expression expression) {
        return rewriter.rewriteExpression(expression);
    }

    public static AST.BlockExpression rewriteBlock(UnitRewriter rewriter, AST.BlockExpression block) {
        return rewriter.rewriteBlockExpression(block);
    }

    public static Option<Seq<TypedAST.ClassDefinition>> typedClasses(DebugArtifacts artifacts) {
        return artifacts.typedClasses();
    }
}
