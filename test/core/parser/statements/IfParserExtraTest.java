package core.parser.statements;

import org.junit.Test;
import pt.up.fe.comp.test.env.JmmTestEnv;

import static pt.up.fe.comp.cp1.core.parser.RulesNames.METHOD;
import static pt.up.fe.comp.cp1.core.parser.RulesNames.STATEMENT;

public class IfParserExtraTest extends JmmTestEnv {

    public IfParserExtraTest() {
        super("", "");
    }

    @Test
    public void ifWithMethodCallCondition() {
        setDescription("Parse an if statement with a method call condition");
        parseSnippet("if(a.foo()) {} else {}", STATEMENT);
    }

    @Test
    public void ifWithReturnBranchesInsideMethod() {
        setDescription("Parse a method with an if statement returning from both branches");
        parseSnippet("""
                int foo() {
                    if(a) return 1; else return 0;
                }""", METHOD);
    }

    @Test
    public void ifWithCompoundThenSingleElse() {
        setDescription("Parse an if statement with a compound then-branch and single else statement");
        parseSnippet("""
                if(a) { b=0; c=1; } else d=2;
                """, STATEMENT);
    }

    @Test
    public void ifInsideWhileInsideMethod() {
        setDescription("Parse a method with an if nested inside a while");
        parseSnippet("""
                void foo() {
                    while(a) {
                        if(b) c=0; else c=1;
                    }
                }""", METHOD);
    }
}