package core.parser.statements;

import org.junit.Test;
import pt.up.fe.comp.test.env.JmmTestEnv;

import static pt.up.fe.comp.cp1.core.parser.RulesNames.STATEMENT;

public class WhileParserErrorExtraTest extends JmmTestEnv {

    public WhileParserErrorExtraTest() {
        super("", "");
    }

    @Test
    public void missingCondition() {
        setDescription("Parse a while statement without a condition");
        parseSnippetWithErrors("while() {}", STATEMENT);
        parseSnippet("while(a) {}", STATEMENT);
    }

    @Test
    public void missingBody() {
        setDescription("Parse a while statement without a body");
        parseSnippetWithErrors("while(a)", STATEMENT);
        parseSnippet("while(a) {}", STATEMENT);
    }

    @Test
    public void malformedConditionParentheses() {
        setDescription("Parse a while statement with malformed condition parentheses");
        parseSnippetWithErrors("while((a) {}", STATEMENT);
        parseSnippet("while(a) {}", STATEMENT);
    }
}