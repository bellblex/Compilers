package extensions.parser.calls;

import org.junit.Test;
import pt.up.fe.comp.test.env.JmmTestEnv;

import static pt.up.fe.comp.cp1.core.parser.RulesNames.STATEMENT;

public class NewWithArgsParserExtraTest extends JmmTestEnv {

    public NewWithArgsParserExtraTest() {
        super("", "");
    }

    @Test
    public void testNewWithMultipleArgs() {
        setDescription("new with multiple args should parse");
        parseSnippet("f = new Foo(1, true);", STATEMENT);
    }

    @Test
    public void testNewWithExpressionArg() {
        setDescription("new with expression as arg should parse");
        parseSnippet("f = new Foo(1 + 2);", STATEMENT);
    }

    @Test
    public void testNewWithCallArg() {
        setDescription("new with method call as arg should parse");
        parseSnippet("f = new Foo(a.bar());", STATEMENT);
    }

    @Test
    public void testNewWithArgsAndImmediateCall() {
        setDescription("calling method directly on new object with args");
        parseSnippet("new Foo(1).bar();", STATEMENT);
    }

    @Test
    public void testNewWithArgsTrailingComma() {
        setDescription("trailing comma in constructor args should fail");
        parseSnippetWithErrors("f = new Foo(1,);", STATEMENT);
    }
}
