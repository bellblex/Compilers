package core.parser.statements;

import org.junit.Test;
import pt.up.fe.comp.test.env.JmmTestEnv;

import static pt.up.fe.comp.cp1.core.parser.RulesNames.METHOD;
import static pt.up.fe.comp.cp1.core.parser.RulesNames.STATEMENT;

public class WhileParserExtraTest extends JmmTestEnv {

    public WhileParserExtraTest() {
        super("", "");
    }

    @Test
    public void whileWithMethodCallCondition() {
        setDescription("Parse a while statement with a method call condition");
        parseSnippet("while(a.foo()) {}", STATEMENT);
    }

    @Test
    public void whileWithReturnBodyInsideMethod() {
        setDescription("Parse a method with a while statement whose body is a return");
        parseSnippet("""
                int foo() {
                    while(a) return 1;
                }""", METHOD);
    }

    @Test
    public void whileWithCompoundBodyContainingIf() {
        setDescription("Parse a while statement with a compound body containing an if");
        parseSnippet("""
                while(a) {
                    if(b) c=0; else c=1;
                }""", STATEMENT);
    }

    @Test
    public void whileInsideIfInsideMethod() {
        setDescription("Parse a method with a while nested inside an if");
        parseSnippet("""
                void foo() {
                    if(a) {
                        while(b) {}
                    } else {}
                }""", METHOD);
    }
}