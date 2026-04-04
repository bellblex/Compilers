package core.parser.calls;

import org.junit.Test;
import pt.up.fe.comp.test.env.JmmTestEnv;

import static pt.up.fe.comp.cp1.core.parser.RulesNames.EXPRESSION;
import static pt.up.fe.comp.cp1.core.parser.RulesNames.STATEMENT;

public class CallParserEdgeCasesTest extends JmmTestEnv {

    public CallParserEdgeCasesTest() {
        super("", "");
    }

    @Test
    public void testCallResultInArithmetic() {
        setDescription("call result should work as part of an arithmetic expression");
        parseSnippet("a.foo() + 1;", STATEMENT);
    }

    @Test
    public void testCallResultAsArgument() {
        setDescription("A method call result may be passed as argument to another call");
        parseSnippet("a.foo(b.bar());", STATEMENT);
    }

    @Test
    public void testCallResultInCondition() {
        setDescription("A method call result may be used as the expression in an if condition");
        parseSnippet("if (a.isReady()) a.run();", STATEMENT);
    }

    @Test
    public void testCallOnNewObject() {
        setDescription("calling a method directly on a new object should parse");
        parseSnippet("new Foo().bar();", STATEMENT);
    }


    @Test
    public void testCallOnThis() {
        setDescription("A method may be called on 'this'");
        parseSnippet("this.foo();", STATEMENT);
    }

    @Test
    public void testCallOnThisWithMultipleArgs() {
        setDescription("A method on 'this' may have multiple arguments");
        parseSnippet("this.foo(a, b, c);", STATEMENT);
    }

    @Test
    public void testCallWithExpressionArgs() {
        setDescription("Call arguments may be arbitrary expressions");
        parseSnippet("a.foo(1 + 2, b < 3);", STATEMENT);
    }

    @Test
    public void testDeepNestedCall() {
        setDescription("Deeply nested call expressions must parse");
        parseSnippet("a.foo(b.bar(c.baz(1)));", STATEMENT);
    }

    @Test
    public void testChainedMethodCalls() {
        setDescription("Chained method calls (a.foo().bar()) must parse");
        parseSnippet("a.foo().bar();", STATEMENT);
    }

    @Test
    public void testCallWithoutDot() {
        setDescription("missing dot between object and method call");
        parseSnippetWithErrors("a foo();", STATEMENT);
    }

    @Test
    public void testCallMissingMethodName() {
        setDescription("A dot with no method name after it must fail");
        parseSnippetWithErrors("a.();", STATEMENT);
    }
}
