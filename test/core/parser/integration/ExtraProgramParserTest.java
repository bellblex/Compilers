package core.parser.integration;

import org.junit.Test;
import pt.up.fe.comp.test.env.JmmTestEnv;

public class ExtraProgramParserTest extends JmmTestEnv {

    public ExtraProgramParserTest() {
        super("", "");
    }

    @Test
    public void parsesClassWithArrayLoopAndLength() {
        parseSnippet("""
                package p.q;
                import util.io;
                class SumArray {
                    int sum(int[] values) {
                        int i;
                        int acc;
                        i = 0;
                        acc = 0;
                        while (i < values.length) {
                            acc = acc + values[i];
                            i = i + 1;
                        }
                        return acc;
                    }
                }""");
    }
}


