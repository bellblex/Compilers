package extensions.parser.calls;

import org.junit.Test;
import pt.up.fe.comp.test.env.JmmTestEnv;

import static pt.up.fe.comp.cp1.core.parser.RulesNames.STATEMENT;

public class LocalStaticMethodsExtraTest extends JmmTestEnv {

    public LocalStaticMethodsExtraTest() {
        super("", "");
    }

    @Test
    public void testStaticCallWithExpressionArg() {
        setDescription("static call with expression as arg should parse");
        parseSnippet("MyClass.foo(1 + 2);", STATEMENT);
    }

    @Test
    public void testStaticCallWithMultipleArgs() {
        setDescription("static call with multiple args should parse");
        parseSnippet("MyClass.foo(1, true, a);", STATEMENT);
    }
}
