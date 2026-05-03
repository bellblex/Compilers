package cp2.extensions.ollir.calls;

import org.junit.Test;
import org.specs.comp.ollir.ClassUnit;
import org.specs.comp.ollir.LiteralElement;
import org.specs.comp.ollir.Method;
import org.specs.comp.ollir.inst.CallInstruction;
import org.specs.comp.ollir.inst.CondBranchInstruction;
import org.specs.comp.ollir.inst.InvokeSpecialInstruction;
import org.specs.comp.ollir.inst.InvokeStaticInstruction;
import org.specs.comp.ollir.inst.InvokeVirtualInstruction;
import org.specs.comp.ollir.inst.NewInstruction;
import org.specs.comp.ollir.inst.utils.InstTypeUtils;
import org.specs.comp.ollir.type.BuiltinKind;
import org.specs.comp.ollir.type.BuiltinType;
import pt.up.fe.comp.test.env.OllirTestEnv;

public class CallsOllirExtraTest extends OllirTestEnv {
    private static final String BASE_PATH = "cp2/extensions/ollir/calls/jmm/";
    private static final String RESOURCES_LOCATION = "test";

    public CallsOllirExtraTest() {
        super(BASE_PATH, RESOURCES_LOCATION);
    }

    public ClassUnit toOllir(String resourceName) {
        var ollirResult = jmmToOllir(resourceName);
        var classUnit = ollirResult.getOllirClass();

        assertNotNull("OllIR class unit should not be null", classUnit);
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
    public void testStaticResultAsVirtualArgument() {
        var method = toOllir("StaticResultAsVirtualArgument.jmm", "method");

        var read = findCall(assertInstExists(InvokeStaticInstruction.class, method), "read");
        var consume = findCall(assertInstExists(InvokeVirtualInstruction.class, method), "consume");

        assertEquals("consume should have one argument", 1, consume.getArguments().size());
        assertTrue("consume argument should be int", BuiltinType.is(consume.getArguments().getFirst().getType(), BuiltinKind.INT32));
        assertOrder(method, read, consume);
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
