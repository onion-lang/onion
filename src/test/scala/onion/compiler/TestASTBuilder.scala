package onion.compiler

import scala.jdk.CollectionConverters.*

import org.scalatest.funspec.AnyFunSpec
import org.scalatest.diagrams.Diagrams
import java.util.{List as JList}

/**
 * Test implementation of ASTBuilder that demonstrates how the builder pattern
 * allows for custom AST construction behavior without modifying the parser.
 */
class TestASTBuilder extends DefaultASTBuilder {
  
  // Track all method declarations for analysis
  var methodCount = 0
  var methodNames = List.empty[String]
  
  override def createMethodDeclaration(
    location: Location,
    modifiers: Int,
    name: String,
    args: JList[AST.Argument],
    returnType: AST.TypeNode,
    body: AST.BlockExpression,
    typeParameters: JList[AST.TypeParameter] = JList.of()
  ): AST.MethodDeclaration = {
    // Custom behavior: track method statistics
    methodCount += 1
    methodNames = methodNames :+ name
    
    // Could also perform transformations here, e.g.:
    // - Add logging to method bodies
    // - Inject security checks
    // - Optimize certain patterns
    
    super.createMethodDeclaration(location, modifiers, name, args, returnType, body, typeParameters)
  }
  
  // Example: Automatically add toString methods to records
  override def createRecordDeclaration(
    location: Location,
    modifiers: Int,
    name: String,
    args: JList[AST.Argument],
    typeParameters: JList[AST.TypeParameter] = JList.of()
  ): AST.RecordDeclaration = {
    // Could inject additional methods here
    super.createRecordDeclaration(location, modifiers, name, args, typeParameters)
  }
}

/**
 * Logging AST builder that prints AST construction for debugging
 */
class LoggingASTBuilder extends DefaultASTBuilder {
  
  override def createClassDeclaration(
    location: Location,
    modifiers: Int,
    name: String,
    superClass: AST.TypeNode,
    interfaces: JList[AST.TypeNode],
    defaultSection: AST.AccessSection,
    sections: JList[AST.AccessSection],
    typeParameters: JList[AST.TypeParameter] = JList.of()
  ): AST.ClassDeclaration = {
    println(s"Creating class: $name at $location")
    super.createClassDeclaration(location, modifiers, name, superClass, interfaces, defaultSection, sections, typeParameters)
  }
  
  override def createMethodDeclaration(
    location: Location,
    modifiers: Int,
    name: String,
    args: JList[AST.Argument],
    returnType: AST.TypeNode,
    body: AST.BlockExpression,
    typeParameters: JList[AST.TypeParameter] = JList.of()
  ): AST.MethodDeclaration = {
    println(s"Creating method: $name with ${args.size()} arguments at $location")
    super.createMethodDeclaration(location, modifiers, name, args, returnType, body, typeParameters)
  }
}

/**
 * Validating AST builder that enforces coding standards
 */
class ValidatingASTBuilder extends DefaultASTBuilder {
  
  override def createMethodDeclaration(
    location: Location,
    modifiers: Int,
    name: String,
    args: JList[AST.Argument],
    returnType: AST.TypeNode,
    body: AST.BlockExpression,
    typeParameters: JList[AST.TypeParameter] = JList.of()
  ): AST.MethodDeclaration = {
    // Enforce naming conventions
    if (!name.matches("[a-z][a-zA-Z0-9]*")) {
      throw new IllegalArgumentException(s"Method name '$name' does not follow camelCase convention at $location")
    }
    
    // Enforce parameter limits
    if (args.size() > 10) {
      throw new IllegalArgumentException(s"Method '$name' has too many parameters (${args.size()}) at $location")
    }
    
    super.createMethodDeclaration(location, modifiers, name, args, returnType, body, typeParameters)
  }
  
  override def createClassDeclaration(
    location: Location,
    modifiers: Int,
    name: String,
    superClass: AST.TypeNode,
    interfaces: JList[AST.TypeNode],
    defaultSection: AST.AccessSection,
    sections: JList[AST.AccessSection],
    typeParameters: JList[AST.TypeParameter] = JList.of()
  ): AST.ClassDeclaration = {
    // Enforce naming conventions
    if (!name.matches("[A-Z][a-zA-Z0-9]*")) {
      throw new IllegalArgumentException(s"Class name '$name' does not follow PascalCase convention at $location")
    }
    
    super.createClassDeclaration(location, modifiers, name, superClass, interfaces, defaultSection, sections, typeParameters)
  }
}

class ASTBuilderSpec extends AnyFunSpec with Diagrams {
  describe("ASTBuilder pattern") {
    it("allows custom AST construction behavior") {
      val testBuilder = new TestASTBuilder()
      val location = new Location(1, 1)
      
      // Create some methods
      testBuilder.createMethodDeclaration(
        location, 
        AST.M_PUBLIC, 
        "doSomething", 
        JList.of(),
        null, 
        AST.BlockExpression(location, JList.of(), null)
      )
      
      testBuilder.createMethodDeclaration(
        location, 
        AST.M_PRIVATE, 
        "helper", 
        JList.of(),
        null, 
        AST.BlockExpression(location, JList.of(), null)
      )
      
      assert(testBuilder.methodCount == 2)
      assert(testBuilder.methodNames == List("doSomething", "helper"))
    }
    
    it("supports validation during AST construction") {
      val validatingBuilder = new ValidatingASTBuilder()
      val location = new Location(1, 1)
      
      // Valid method name
      validatingBuilder.createMethodDeclaration(
        location,
        AST.M_PUBLIC,
        "validMethodName",
        JList.of(),
        null,
        AST.BlockExpression(location, JList.of(), null)
      )
      
      // Invalid method name should throw
      intercept[IllegalArgumentException] {
        validatingBuilder.createMethodDeclaration(
          location,
          AST.M_PUBLIC,
          "InvalidMethodName", // Starts with capital
          JList.of(),
          null,
          AST.BlockExpression(location, JList.of(), null)
        )
      }
      
      // Too many parameters should throw
      val tooManyArgs = (1 to 11).map(i => AST.Argument(location, s"arg$i", null, null, false)).toList
      intercept[IllegalArgumentException] {
        validatingBuilder.createMethodDeclaration(
          location,
          AST.M_PUBLIC,
          "methodWithTooManyArgs",
          tooManyArgs.asJava,
          null,
          AST.BlockExpression(location, JList.of(), null)
        )
      }
    }
  }
}
