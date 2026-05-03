package cp2.extensions.ollir.calls;

import org.junit.Test;
import org.specs.comp.ollir.ClassUnit;
import org.specs.comp.ollir.LiteralElement;
import org.specs.comp.ollir.Method;
import org.specs.comp.ollir.inst.CallInstruction;
import org.specs.comp.ollir.inst.CondBranchInstruction;
import org.specs.comp.ollir.inst.InvokeVirtualInstruction;
import org.specs.comp.ollir.type.BuiltinKind;
import org.specs.comp.ollir.type.BuiltinType;
import pt.up.fe.comp.test.env.OllirTestEnv;

public class LocalCallsOllirExtraTest extends OllirTestEnv {
    private static final String BASE_PATH = "cp2/extensions/ollir/calls/jmm/";
    private static final String RESOURCES_LOCATION = "test";

    public LocalCallsOllirExtraTest() {
        super(BASE_PATH, RESOURCES_LOCATION);
    }

    public ClassUnit toOllir(String resourceName) {
        var ollirResult = jmmToOllir(resourceName);
        var classUnit = ollirResult.getOllirClass();

        assertNotNull("Ollir class unit should not be null", classUnit);
        assertEquals("Class name not what was expected", resourceName.replace(".jmm", ""), classUnit.getClassName());

        return classUnit;
    }

    public Method toOllir(String resourceName, String methodName) {
        var classUnit = toOllir(resourceName);
        var method = classUnit.getMethods().stream()
                .filter(m -> m.getMethodName().equals(methodName))
                .findFirst();

        assertEquals("Method '" + methodName + "' should exist", true, method.isPresent());

        return method.orElseThrow();
    }

    @Test
    public void testVoidCallsInsideBothBranches() {
        var method = toOllir("VoidCallsInsideBranches.jmm", "method");

        var branch = assertInstExists(CondBranchInstruction.class, method).getFirst();
        var calls = assertAtLeast(InvokeVirtualInstruction.class, 2, method);

        var firstSink = findCall(calls, "sink");
        assertTrue("sink should return void", BuiltinType.is(firstSink.getReturnType(), BuiltinKind.VOID));
        assertOrder(method, branch, firstSink);
    }

    private <T extends CallInstruction> T findCall(Iterable<T> calls, String methodName) {
        for (var call : calls) {
            if (call.getMethodName() instanceof LiteralElement literal
                    && literal.getLiteral().equals(methodName)) {
                return call;
            }
        }

        fail("Expected call to method '" + methodName + "'");
        return null;
    }
}
