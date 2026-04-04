package extensions.parser.statements;

import org.junit.Test;
import pt.up.fe.comp.test.env.JmmTestEnv;

import static pt.up.fe.comp.cp1.core.parser.RulesNames.STATEMENT;

public class ForLoopParserExtraTest extends JmmTestEnv {

    public ForLoopParserExtraTest() {
        super("", "");
    }

    @Test
    public void testForLoopSingleStatementBody() {
        setDescription("Test that a for loop with a single statement body is parsed correctly");
        parseSnippet("for (i = 0; i < 10; i=i+1) a.foo();", STATEMENT);
    }

    @Test
    public void testForLoopWithMethodCallCondition() {
        setDescription("Test that a for loop with a method call as condition is parsed correctly");
        parseSnippet("for (i = 0; a.foo(); i=i+1) {}", STATEMENT);
    }

    @Test
    public void testForLoopWithUnaryCondition() {
        setDescription("Test that a for loop with a unary condition is parsed correctly");
        parseSnippet("for (i = 0; !done; i=i+1) {}", STATEMENT);
    }

    @Test
    public void testForLoopWithParenthesizedCondition() {
        setDescription("Test that a for loop with a parenthesized condition is parsed correctly");
        parseSnippet("for (i = 0; (i < 10); i=i+1) {}", STATEMENT);
    }

    @Test
    public void testForLoopWithComplexAssignments() {
        setDescription("Test that a for loop with more complex init and update assignments is parsed correctly");
        parseSnippet("for (i = a + 1; i < 10; i = i * 2) {}", STATEMENT);
    }

    @Test
    public void testForLoopWithDoWhileBody() {
        setDescription("Test that a for loop with a do-while as body is parsed correctly");
        parseSnippet("""
                for (i = 0; i < 10; i=i+1)
                    do {
                        a.foo();
                    } while (b);""", STATEMENT);
    }
}