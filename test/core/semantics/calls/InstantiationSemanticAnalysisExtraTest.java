package core.semantics.calls;

import org.junit.Test;
import pt.up.fe.comp.test.env.JmmTestEnv;

public class InstantiationSemanticAnalysisExtraTest extends JmmTestEnv {

    private static final String BASE_PATH = "core/semantics/calls/semanticanalysis/";
    private static final String RESOURCES_LOCATION = "test";

    public InstantiationSemanticAnalysisExtraTest() {
        super(BASE_PATH, RESOURCES_LOCATION);
    }

    @Test
    public void instantiateAndCallMethod() {
        setDescription("create object and call method on it");
        semantics("InstantiateAndCallOk.jmm", false);
    }

    @Test
    public void instantiateSelfAndCallMethod() {
        setDescription("class creates instance of itself and calls a method");
        semantics("InstantiateSelfAndCallOk.jmm", false);
    }

    @Test
    public void instantiateUnknownClass() {
        setDescription("using a class that was never imported should fail");
        semantics("InstantiateUnknownClassFail.jmm", true);
    }

    @Test
    public void instantiateAndAssignToParentType() {
        setDescription("assign subclass instance to parent type variable");
        semantics("InstantiateAssignToParentOk.jmm", false);
    }
}