package core.parser.statements;

import org.junit.Test;
import pt.up.fe.comp.jmm.ast.Kind;
import pt.up.fe.comp.test.env.JmmTestEnv;
import pt.up.fe.comp2026.jmm.ast.JmmKind;

public class CompoundStmtParserErrorExtraTest extends JmmTestEnv {

    private static final Kind STATEMENT = JmmKind.STMT;

    public CompoundStmtParserErrorExtraTest() {
        super("", "");
    }

    @Test
    public void missingStatementBetweenBraces() {
        setDescription("Parse a malformed compound statement with invalid content between braces");
        parseSnippetWithErrors("{ ; }", STATEMENT);
        parseSnippet("{ a=0; }", STATEMENT);
    }

    @Test
    public void missingInnerClosingBrace() {
        setDescription("Parse a compound statement with a missing inner closing brace");
        parseSnippetWithErrors("{ { a=0; }", STATEMENT);
        parseSnippet("{ { a=0; } }", STATEMENT);
    }
}