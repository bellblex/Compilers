package core.parser.statements;

import org.junit.Test;
import pt.up.fe.comp.test.env.JmmTestEnv;

import static pt.up.fe.comp.cp1.core.parser.RulesNames.STATEMENT;

public class ReturnParserErrorExtraTest extends JmmTestEnv {

    public ReturnParserErrorExtraTest() {
        super("", "");
    }

    @Test
    public void missingSemicolon() {
        setDescription("Parse a return statement without a semicolon");
        parseSnippetWithErrors("return 1", STATEMENT);
        parseSnippet("return 1;", STATEMENT);
    }

    @Test
    public void malformedParenthesizedReturn() {
        setDescription("Parse a return statement with malformed parenthesized expression");
        parseSnippetWithErrors("return (1 + 2;", STATEMENT);
        parseSnippet("return (1 + 2);", STATEMENT);
    }
}