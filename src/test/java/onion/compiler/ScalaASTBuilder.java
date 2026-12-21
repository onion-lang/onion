package onion.compiler;

import scala.collection.immutable.List;
import scala.Option;

/** Expose the nested AST types to Scala test subclasses. See ScalaAstInterop. */
public class ScalaASTBuilder extends DefaultASTBuilder {
    @Override
    public AST.ClassDeclaration createClassDeclaration(
        Location location,
        int modifiers,
        String name,
        AST.TypeNode superClass,
        List<AST.TypeNode> interfaces,
        Option<AST.AccessSection> defaultSection,
        List<AST.AccessSection> sections,
        List<AST.TypeParameter> typeParameters
    ) {
        return super.createClassDeclaration(location, modifiers, name, superClass, interfaces, defaultSection, sections, typeParameters);
    }

    @Override
    public AST.RecordDeclaration createRecordDeclaration(
        Location location,
        int modifiers,
        String name,
        List<AST.Argument> args,
        List<AST.TypeParameter> typeParameters
    ) {
        return super.createRecordDeclaration(location, modifiers, name, args, typeParameters);
    }

    @Override
    public AST.MethodDeclaration createMethodDeclaration(
        Location location,
        int modifiers,
        String name,
        List<AST.Argument> args,
        AST.TypeNode returnType,
        AST.BlockExpression body,
        List<AST.TypeParameter> typeParameters
    ) {
        return super.createMethodDeclaration(location, modifiers, name, args, returnType, body, typeParameters);
    }
}
