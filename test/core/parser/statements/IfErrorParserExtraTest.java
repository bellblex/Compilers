package core.parser.statements;

import org.junit.Test;
import pt.up.fe.comp.test.env.JmmTestEnv;

import static pt.up.fe.comp.cp1.core.parser.RulesNames.STATEMENT;

public class IfErrorParserExtraTest extends JmmTestEnv {

    public IfErrorParserExtraTest() {
        super("", "");
    }

    @Test
    public void missingCondition() {
        setDescription("Parse an if statement without a condition");
        parseSnippetWithErrors("if() {} else {}", STATEMENT);
        parseSnippet("if(a) {} else {}", STATEMENT);
    }

    @Test
    public void missingThenBranch() {
        setDescription("Parse an if statement without a then-branch");
        parseSnippetWithErrors("if(a) else {}", STATEMENT);
        parseSnippet("if(a) {} else {}", STATEMENT);
    }

    @Test
    public void missingClosingParenthesisInCondition() {
        setDescription("Parse an if statement with a missing closing parenthesis in the condition");
        parseSnippetWithErrors("if(a {} else {}", STATEMENT);
        parseSnippet("if(a) {} else {}", STATEMENT);
    }
}