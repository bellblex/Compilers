package extensions.semantics.calls;

import org.junit.Test;
import pt.up.fe.comp.test.env.JmmTestEnv;

public class ImplicitThisSemanticAnalysisExtraTest extends JmmTestEnv {

    private static final String BASE_PATH = "extensions/semantics/calls/semanticanalysis/";
    private static final String RESOURCES_LOCATION = "test";

    public ImplicitThisSemanticAnalysisExtraTest() {
        super(BASE_PATH, RESOURCES_LOCATION);
    }

    @Test
    public void implicitThisWrongArgCount() {
        setDescription("calling with too few args should fail");
        semantics("ImplicitThisWrongArgCountFail.jmm", true);
    }

    @Test
    public void implicitThisTooManyArgs() {
        setDescription("calling with too many args should fail");
        semantics("ImplicitThisTooManyArgsFail.jmm", true);
    }

    @Test
    public void implicitThisResultInArithmetic() {
        setDescription("use result of implicit call in arithmetic");
        semantics("ImplicitThisResultInArithmeticOk.jmm", false);
    }

    @Test
    public void implicitThisResultAsIfCondition() {
        setDescription("boolean method call result used as if condition");
        semantics("ImplicitThisResultAsIfConditionOk.jmm", false);
    }

    @Test
    public void implicitThisRecursive() {
        setDescription("recursive call without this. should work");
        semantics("ImplicitThisRecursiveOk.jmm", false);
    }
}
