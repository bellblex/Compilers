package core.semantics.calls;

import org.junit.Test;
import pt.up.fe.comp.test.env.JmmTestEnv;

public class LocalCallsSemanticAnalysisExtraTest extends JmmTestEnv {

    private static final String BASE_PATH = "core/semantics/calls/semanticanalysis/";
    private static final String RESOURCES_LOCATION = "test";

    public LocalCallsSemanticAnalysisExtraTest() {
        super(BASE_PATH, RESOURCES_LOCATION);
    }

    @Test
    public void tooManyArguments() {
        setDescription("too many args should fail");
        semantics("LocalMethodTooManyArgsFail.jmm", true);
    }

    @Test
    public void zeroArgsToNonZeroParamMethod() {
        setDescription("zero args to method that needs some should fail");
        semantics("LocalMethodZeroArgsToNonZeroFail.jmm", true);
    }

    @Test
    public void callOnPrimitiveInt() {
        setDescription("calling method on an int variable must fail");
        semantics("LocalCallOnPrimitiveFail.jmm", true);
    }

    @Test
    public void callOnPrimitiveBool() {
        setDescription("calling method on a boolean variable must fail");
        semantics("LocalCallOnBoolFail.jmm", true);
    }

    @Test
    public void callResultUsedInArithmetic() {
        setDescription("Using a method call result in an arithmetic expression must pass");
        semantics("LocalCallResultInArithmeticOk.jmm", false);
    }

    @Test
    public void callResultPassedAsArgument() {
        setDescription("Passing a method call result as argument to another call must pass");
        semantics("LocalCallResultAsArgOk.jmm", false);
    }

    @Test
    public void callResultInIfCondition() {
        setDescription("boolean call result as if condition should work");
        semantics("LocalCallResultInIfConditionOk.jmm", false);
    }

    @Test
    public void callResultInIfConditionWrongType() {
        setDescription("An int returning call used as an if condition must fail");
        semantics("LocalCallResultInIfConditionFail.jmm", true);
    }

    @Test
    public void recursiveCall() {
        setDescription("method calling itself recursively must pass");
        semantics("LocalMethodRecursiveOk.jmm", false);
    }

    @Test
    public void arrayPassedWhereIntExpected() {
        setDescription("passing an int[] where an int is expected must fail");
        semantics("LocalMethodArrayAsIntFail.jmm", true);
    }
}