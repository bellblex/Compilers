package extensions.semantics.entitiesandops;

import org.junit.Test;

public class IncrementDecrementLvalueSemanticAnalysisExtraTest extends pt.up.fe.comp.test.env.JmmTestEnv {

    public IncrementDecrementLvalueSemanticAnalysisExtraTest() {
        super("", "");
    }

    @Test
    public void incrementDecrementRequireAssignableOperand() {
        setDescription("++/-- should only accept assignable int operands (lvalues)");

        semanticsFromSnippet("""
                package x;
                class IncDecLvalueOk {
                    int inc(int value) {
                        return ++value;
                    }
                }""", false);

        semanticsFromSnippet("""
                package x;
                class IncDecOnExpressionFail {
                    int inc(int value) {
                        return ++(value + 1);
                    }
                }""", true);

        semanticsFromSnippet("""
                package x;
                class DecOnLiteralFail {
                    int dec() {
                        return --1;
                    }
                }""", true);
    }
}

