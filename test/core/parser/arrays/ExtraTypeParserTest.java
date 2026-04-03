package core.parser.arrays;

import org.junit.Test;
import pt.up.fe.comp.test.env.JmmTestEnv;

import static pt.up.fe.comp.cp1.core.parser.RulesNames.TYPE;

public class ExtraTypeParserTest extends JmmTestEnv {

    public ExtraTypeParserTest() {
        super("", "");
    }

    @Test
    public void parsesIntArrayType() {
        parseSnippet("int[]", TYPE);
    }

    @Test
    public void parsesBooleanArrayType() {
        parseSnippet("boolean[]", TYPE);
    }
}


