package core.parser.statements;

import org.junit.Test;
import pt.up.fe.comp.test.env.JmmTestEnv;

import static pt.up.fe.comp.cp1.core.parser.RulesNames.METHOD;
import static pt.up.fe.comp.cp1.core.parser.RulesNames.STATEMENT;

public class CompoundStmtParserExtraTest extends JmmTestEnv {

    public CompoundStmtParserExtraTest() {
        super("", "");
    }

    @Test
    public void compoundWithIfAndWhile() {
        setDescription("Parse a compound statement with if and while statements inside");
        parseSnippet("""
                {
                    if(a) {} else {}
                    while(b) {}
                }""", STATEMENT);
    }

    @Test
    public void compoundWithReturnInsideMethod() {
        setDescription("Parse a method with a compound statement containing a return");
        parseSnippet("""
                int foo() {
                    {
                        return 1;
                    }
                }""", METHOD);
    }

    @Test
    public void deeplyNestedCompoundsWithStatements() {
        setDescription("Parse deeply nested compound statements with statements at multiple levels");
        parseSnippet("""
                {
                    a=0;
                    {
                        b=1;
                        {
                            c=2;
                        }
                    }
                }""", STATEMENT);
    }

    @Test
    public void compoundWithSequentialMixedStatements() {
        setDescription("Parse a compound with mixed sequential statements");
        parseSnippet("""
                {
                    a=0;
                    if(b) c=1; else c=2;
                    d.foo();
                    return;
                }""", STATEMENT);
    }
}