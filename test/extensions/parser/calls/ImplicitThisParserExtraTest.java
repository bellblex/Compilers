package extensions.parser.calls;

import org.junit.Test;
import pt.up.fe.comp.test.env.JmmTestEnv;

import static pt.up.fe.comp.cp1.core.parser.RulesNames.STATEMENT;

public class ImplicitThisParserExtraTest extends JmmTestEnv {

    public ImplicitThisParserExtraTest() {
        super("", "");
    }

    @Test
    public void testImplicitCallNoArgs() {
        setDescription("implicit call with no args should parse");
        parseSnippet("foo();", STATEMENT);
    }

    @Test
    public void testImplicitCallMultipleArgs() {
        setDescription("implicit call with multiple args should parse");
        parseSnippet("foo(1, true, a);", STATEMENT);
    }

    @Test
    public void testImplicitCallWithExpressionArg() {
        setDescription("implicit call with expression as arg should parse");
        parseSnippet("foo(1 + 2);", STATEMENT);
    }

    @Test
    public void testImplicitCallResultInArithmetic() {
        setDescription("implicit call result used in arithmetic");
        parseSnippet("x = foo() + 1;", STATEMENT);
    }

    @Test
    public void testImplicitCallResultAsArgument() {
        setDescription("implicit call result passed as arg to another call");
        parseSnippet("bar(foo());", STATEMENT);
    }

    @Test
    public void testImplicitCallResultAsArgumentToExplicitCall() {
        setDescription("implicit call result as arg to explicit call");
        parseSnippet("a.bar(foo());", STATEMENT);
    }

    @Test
    public void testImplicitCallInIfCondition() {
        setDescription("implicit call used as if condition");
        parseSnippet("if (isReady()) foo();", STATEMENT);
    }

    @Test
    public void testImplicitCallMissingClosingParen() {
        setDescription("missing closing paren should fail");
        parseSnippetWithErrors("foo(1;", STATEMENT);
    }

    @Test
    public void testImplicitCallDoubleComma() {
        setDescription("double comma in args should fail");
        parseSnippetWithErrors("foo(1,,2);", STATEMENT);
    }
}
