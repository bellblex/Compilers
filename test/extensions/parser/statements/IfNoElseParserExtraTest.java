package extensions.parser.statements;

import org.junit.Test;
import pt.up.fe.comp.test.env.JmmTestEnv;
import pt.up.fe.comp2026.jmm.ast.JmmKind;

import static pt.up.fe.comp.cp1.core.parser.RulesNames.METHOD;
import static pt.up.fe.comp.cp1.core.parser.RulesNames.STATEMENT;

public class IfNoElseParserExtraTest extends JmmTestEnv {

    public IfNoElseParserExtraTest() {
        super("", "");
    }

    @Test
    public void testIfWithoutElseWithReturn() {
        setDescription("Test that an if without else and with a return statement body is parsed correctly");
        parseSnippet("if (q) return 1;", STATEMENT);
    }

    @Test
    public void testIfWithoutElseWithCompoundBody() {
        setDescription("Test that an if without else and with a compound body is parsed correctly");
        parseSnippet("""
                if (q) {
                    a.foo();
                    b.bar();
                }""", STATEMENT);
    }

    @Test
    public void testIfWithoutElseInsideWhile() {
        setDescription("Test that an if without else nested inside a while loop is parsed correctly");
        parseSnippet("""
                while (q) {
                    if (r)
                        a.foo();
                }""", STATEMENT);
    }

    @Test
    public void testIfWithoutElseInsideDoWhile() {
        setDescription("Test that an if without else nested inside a do-while is parsed correctly");
        parseSnippet("""
                do {
                    if (q)
                        a.foo();
                } while (r);""", STATEMENT);
    }

    @Test
    public void testMultipleStatementsAfterIf() {
        setDescription("Test that statements after an if without else are parsed as separate statements");
        var jmmRes = parseSnippet("""
                void foo() {
                    if (q)
                        a.foo();
                    b.bar();
                    c.baz();
                }""", METHOD);

        assertNotNull("Method should not be null", jmmRes.rootNode());
        var root = jmmRes.rootNode();
        assertEquals("Method should have 3 statements", 3, root.getChildren(JmmKind.STMT).size());
    }

    @Test
    public void testIfElseBindingToNearestIf() {
        setDescription("Test that an else binds to the nearest if when outer if has no else");
        parseSnippet("""
                if (q)
                    if (r)
                        a.foo();
                    else
                        b.bar();""", STATEMENT);
    }
}