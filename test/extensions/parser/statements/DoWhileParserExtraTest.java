package extensions.parser.statements;

import org.junit.Test;
import pt.up.fe.comp.test.env.JmmTestEnv;

import static pt.up.fe.comp.cp1.core.parser.RulesNames.STATEMENT;

public class DoWhileParserExtraTest extends JmmTestEnv {

    public DoWhileParserExtraTest() {
        super("", "");
    }

    @Test
    public void testDoWhileWithIfBody() {
        setDescription("Test that a do-while loop with an if statement as body is parsed correctly");
        parseSnippet("""
                do
                    if (q) a.foo();
                while (i < 10);""", STATEMENT);
    }

    @Test
    public void testDoWhileWithMethodCallCondition() {
        setDescription("Test that a do-while loop with a method call condition is parsed correctly");
        parseSnippet("do {} while (a.foo());", STATEMENT);
    }

    @Test
    public void testDoWhileWithUnaryCondition() {
        setDescription("Test that a do-while loop with a unary condition is parsed correctly");
        parseSnippet("do {} while (!done);", STATEMENT);
    }

    @Test
    public void testDoWhileWithArrayAccessCondition() {
        setDescription("Test that a do-while loop with an array access condition is parsed correctly");
        parseSnippet("do {} while (flags[i]);", STATEMENT);
    }

    @Test
    public void testDoWhileNestedInFor() {
        setDescription("Test that a do-while loop nested inside a for loop body is parsed correctly");
        parseSnippet("""
                for (i = 0; i < 10; i=i+1) {
                    do {
                        a.foo();
                    } while (b);
                }""", STATEMENT);
    }

    @Test
    public void testDoWhileWithParenthesizedCondition() {
        setDescription("Test that a do-while loop with a parenthesized condition is parsed correctly");
        parseSnippet("do {} while ((i < 10));", STATEMENT);
    }
}