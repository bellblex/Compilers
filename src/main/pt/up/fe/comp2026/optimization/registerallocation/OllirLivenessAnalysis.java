package pt.up.fe.comp2026.optimization.registerallocation;

import org.specs.comp.ollir.Method;
import org.specs.comp.ollir.inst.Instruction;

import java.util.HashSet;

public class OllirLivenessAnalysis {

    private final OllirUseDefUtils useDef;

    public OllirLivenessAnalysis(OllirUseDefUtils useDef) {
        this.useDef = useDef;
    }

    public OllirLivenessData analyze(Method method) {
        var data = new OllirLivenessData();
        var instructions = method.getInstructions();

        for (var instruction : instructions) {
            data.setUse(instruction, useDef.getUse(instruction));
            data.setDef(instruction, useDef.getDef(instruction));
            data.setIn(instruction, new HashSet<>());
            data.setOut(instruction, new HashSet<>());
        }

        boolean changed;

        do {
            changed = false;

            for (int i = instructions.size() - 1; i >= 0; i--) {
                var instruction = instructions.get(i);

                var oldIn = new HashSet<>(data.getIn(instruction));
                var oldOut = new HashSet<>(data.getOut(instruction));

                var newOut = computeOut(instruction, data);
                var newIn = computeIn(instruction, data, newOut);

                data.setOut(instruction, newOut);
                data.setIn(instruction, newIn);

                if (!oldIn.equals(newIn) || !oldOut.equals(newOut)) {
                    changed = true;
                }
            }

        } while (changed);

        return data;
    }

    private HashSet<String> computeOut(Instruction instruction, OllirLivenessData data) {
        var out = new HashSet<String>();

        for (var successor : instruction.getSuccessorsAsInst()) {
            out.addAll(data.getIn(successor));
        }

        return out;
    }

    private HashSet<String> computeIn(
            Instruction instruction,
            OllirLivenessData data,
            HashSet<String> out
    ) {
        var in = new HashSet<>(data.getUse(instruction));

        var outMinusDef = new HashSet<>(out);
        outMinusDef.removeAll(data.getDef(instruction));

        in.addAll(outMinusDef);

        return in;
    }
}