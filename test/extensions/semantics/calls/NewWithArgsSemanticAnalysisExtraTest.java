package extensions.semantics.calls;

import org.junit.Test;
import pt.up.fe.comp.test.env.JmmTestEnv;

public class NewWithArgsSemanticAnalysisExtraTest extends JmmTestEnv {

    private static final String BASE_PATH = "extensions/semantics/calls/semanticanalysis/";
    private static final String RESOURCES_LOCATION = "test";

    public NewWithArgsSemanticAnalysisExtraTest() {
        super(BASE_PATH, RESOURCES_LOCATION);
    }

    @Test
    public void newWithTooManyArgs() {
        setDescription("too many constructor args should fail");
        semantics("NewWithArgsTooManyFail.jmm", true);
    }

    @Test
    public void newWithExpressionArg() {
        setDescription("expression as constructor arg should work");
        semantics("NewWithArgsExpressionOk.jmm", false);
    }

    @Test
    public void newWithMethodCallArg() {
        setDescription("method call result as constructor arg should work");
        semantics("NewWithArgsMethodCallOk.jmm", false);
    }

    @Test
    public void newImmediateMethodCall() {
        setDescription("call method directly on newly created object");
        semantics("NewWithArgsImmediateCallOk.jmm", false);
    }
}
