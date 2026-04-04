package extensions.semantics.calls;

import org.junit.Test;
import pt.up.fe.comp.test.env.JmmTestEnv;

public class LocalStaticMethodSemanticAnalysisExtraTest extends JmmTestEnv {

    private static final String BASE_PATH = "extensions/semantics/calls/semanticanalysis/";
    private static final String RESOURCES_LOCATION = "test";

    public LocalStaticMethodSemanticAnalysisExtraTest() {
        super(BASE_PATH, RESOURCES_LOCATION);
    }

    @Test
    public void nonStaticCalledAsStatic() {
        setDescription("calling instance method via ClassName.method() should fail");
        semantics("NonStaticCalledAsStaticFail.jmm", true);
    }

    @Test
    public void staticMethodCallingAnotherStatic() {
        setDescription("static method can call another static method");
        semantics("StaticCallingStaticOk.jmm", false);
    }

    @Test
    public void staticMethodWrongArgCount() {
        setDescription("wrong number of args to static method should fail");
        semantics("StaticMethodWrongArgCountFail.jmm", true);
    }

    @Test
    public void staticMethodWrongArgType() {
        setDescription("wrong arg type to static method should fail");
        semantics("StaticMethodWrongArgTypeFail.jmm", true);
    }

    @Test
    public void staticMethodResultInArithmetic() {
        setDescription("static method return value used in arithmetic");
        semantics("StaticMethodResultInArithmeticOk.jmm", false);
    }
}
