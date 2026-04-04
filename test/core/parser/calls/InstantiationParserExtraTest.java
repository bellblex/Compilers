package core.parser.calls;

import org.junit.Test;
import pt.up.fe.comp.test.env.JmmTestEnv;

import static pt.up.fe.comp.cp1.core.parser.RulesNames.EXPRESSION;
import static pt.up.fe.comp.cp1.core.parser.RulesNames.STATEMENT;
import static pt.up.fe.comp.cp1.core.parser.RulesNames.CLASS;

public class InstantiationParserEdgeCasesTest extends JmmTestEnv {

    public InstantiationParserEdgeCasesTest() {
        super("", "");
    }

    @Test
    public void testNewObjectAssignedToVar() {
        setDescription("assigning new object to a variable");
        parseSnippet("f = new Foo();", STATEMENT);
    }

    @Test
    public void testNewObjectPassedAsArgument() {
        setDescription("A new-expression may be passed as an argument to a method call");
        parseSnippet("a.foo(new Bar());", STATEMENT);
    }

    @Test
    public void testNewObjectUsedAsCallTarget() {
        setDescription("A method may be called directly on a new-expression");
        parseSnippet("new Foo().bar();", STATEMENT);
    }

    @Test
    public void testNewObjectInReturnExpr() {
        setDescription("A new-expression may appear in a return statement");
        parseSnippet("return new Foo();", STATEMENT);
    }

    @Test
    public void testNewWithoutClassName() {
        setDescription("new with only parentheses and no class name must fail");
        parseSnippetWithErrors("new ();", STATEMENT);
    }

    @Test
    public void testNewObjectMissingParens() {
        setDescription("new without parentheses should not parse");
        parseSnippetWithErrors("f = new Foo;", STATEMENT);
    }

    @Test
    public void testNewObjectMissingClosingParen() {
        setDescription("new with open paren but no closing paren should fail");
        parseSnippetWithErrors("f = new Foo(;", STATEMENT);
    }

    @Test
    public void testNewReservedKeywordAsClassName() {
        setDescription("new as a class name is illegal because it is a reserved keyword");
        parseSnippetWithErrors("class new {}", CLASS);
    }
}
