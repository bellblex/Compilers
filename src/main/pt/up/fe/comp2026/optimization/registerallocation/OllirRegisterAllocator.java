package pt.up.fe.comp2026.optimization.registerallocation;

import pt.up.fe.comp.jmm.ollir.OllirResult;

public class OllirRegisterAllocator {

    private final int registerLimit;

    public OllirRegisterAllocator(int registerLimit) {
        this.registerLimit = registerLimit;
    }

    public OllirResult optimize(OllirResult ollirResult) {
        var classUnit = ollirResult.getOllirClass();

        classUnit.buildCFGs();
        classUnit.buildVarTables();

        for (var method : classUnit.getMethods()) {
            if (method.isConstructMethod()) {
                continue;
            }

            var allocator = new MethodRegisterAllocator(registerLimit);
            allocator.allocate(method);
        }

        return ollirResult;
    }
}