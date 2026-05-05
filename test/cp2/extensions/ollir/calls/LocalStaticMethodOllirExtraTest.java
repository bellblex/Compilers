package cp2.extensions.ollir.calls;

import org.junit.Test;
import org.specs.comp.ollir.ClassUnit;
import org.specs.comp.ollir.LiteralElement;
import org.specs.comp.ollir.inst.CallInstruction;
import org.specs.comp.ollir.inst.InvokeStaticInstruction;
import org.specs.comp.ollir.inst.utils.InstTypeUtils;
import org.specs.comp.ollir.type.BuiltinKind;
import org.specs.comp.ollir.type.BuiltinType;
import pt.up.fe.comp.test.env.OllirTestEnv;

public class LocalStaticMethodOllirExtraTest extends OllirTestEnv {
    private static final String BASE_PATH = "cp2/extensions/ollir/calls/jmm/";
    private static final String RESOURCES_LOCATION = "test";

    public LocalStaticMethodOllirExtraTest() {
        super(BASE_PATH, RESOURCES_LOCATION);
    }

    public ClassUnit toOllir(String resourceName) {
        var ollirResult = jmmToOllir(resourceName);
        var classUnit = ollirResult.getOllirClass();

        assertNotNull("Ollir class unit should not be null", classUnit);
        assertEquals("Class name not what was expected", resourceName.replace(".jmm", ""), classUnit.getClassName());

        return classUnit;
    }

    @Test
    public void testLocalStaticFromStaticMethod() {
        var classUnit = toOllir("LocalStaticFromStaticMethod.jmm");
        var method = classUnit.getMethods().stream()
                .filter(m -> m.getMethodName().equals("method"))
                .findFirst()
                .orElseThrow();

        var call = findCall(assertInstExists(InvokeStaticInstruction.class, method), "one");

        assertTrue("static call caller should be the current class",
                InstTypeUtils.classTypeMatches(call.getCaller().getType(), classUnit.getClassFullyQualifiedName()));
        assertTrue("static call should return int", BuiltinType.is(call.getReturnType(), BuiltinKind.INT32));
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
