package core.parser.statements;

import org.junit.Test;
import pt.up.fe.comp.test.env.JmmTestEnv;

import static pt.up.fe.comp.cp1.core.parser.RulesNames.METHOD;
import static pt.up.fe.comp.cp1.core.parser.RulesNames.STATEMENT;

public class ReturnParserExtraTest extends JmmTestEnv {

    public ReturnParserExtraTest() {
        super("", "");
    }

    @Test
    public void returnParenthesizedExpression() {
        setDescription("Parse a return statement with a parenthesized expression");
        parseSnippet("return (1 + 2);", STATEMENT);
    }

    @Test
    public void returnMethodCallExpression() {
        setDescription("Parse a return statement with a method call expression");
        parseSnippet("return this.foo();", STATEMENT);
    }

    @Test
    public void methodWithReturnInsideIf() {
        setDescription("Parse a method with return statements inside an if/else");
        parseSnippet("""
                int foo() {
                    if(a) return 1; else return 0;
                }""", METHOD);
    }

    @Test
    public void methodWithReturnInsideWhile() {
        setDescription("Parse a method with a return statement inside a while");
        parseSnippet("""
                int foo() {
                    while(a) {
                        return 1;
                    }
                }""", METHOD);
    }
}