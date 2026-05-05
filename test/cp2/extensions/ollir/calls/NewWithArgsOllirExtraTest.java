package cp2.extensions.ollir.calls;

import org.junit.Test;
import org.specs.comp.ollir.ClassUnit;
import org.specs.comp.ollir.Method;
import org.specs.comp.ollir.inst.InvokeSpecialInstruction;
import org.specs.comp.ollir.inst.InvokeStaticInstruction;
import org.specs.comp.ollir.inst.InvokeVirtualInstruction;
import org.specs.comp.ollir.inst.NewInstruction;
import org.specs.comp.ollir.inst.utils.InstTypeUtils;
import pt.up.fe.comp.test.env.OllirTestEnv;

public class NewWithArgsOllirExtraTest extends OllirTestEnv {
    private static final String BASE_PATH = "cp2/extensions/ollir/calls/jmm/";
    private static final String RESOURCES_LOCATION = "test";

    public NewWithArgsOllirExtraTest() {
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
    public void testNewWithStaticCallArguments() {
        var method = toOllir("NewWithStaticCallArguments.jmm", "method");

        var statics = assertAtLeast(InvokeStaticInstruction.class, 3, method);
        var newInst = assertInstExists(NewInstruction.class, method).getFirst();
        var init = assertInstExists(InvokeSpecialInstruction.class, method).getFirst();

        assertEquals("constructor should receive three arguments", 3, init.getArguments().size());
        assertTrue("new should create a Date", InstTypeUtils.classTypeMatches(newInst.getReturnType(), "java.util.Date"));
        assertOrder(method, statics.get(0), statics.get(1), statics.get(2), newInst, init);
    }

    @Test
    public void testNewWithImplicitThisArguments() {
        var method = toOllir("NewWithImplicitThisArguments.jmm", "method");

        var calls = assertAtLeast(InvokeVirtualInstruction.class, 3, method);
        var newInst = assertInstExists(NewInstruction.class, method).getFirst();
        var init = assertInstExists(InvokeSpecialInstruction.class, method).getFirst();

        assertEquals("constructor should receive three arguments", 3, init.getArguments().size());
        assertTrue("new should create a Date", InstTypeUtils.classTypeMatches(newInst.getReturnType(), "java.util.Date"));
        assertOrder(method, calls.get(0), calls.get(1), calls.get(2), newInst, init);
    }
}
