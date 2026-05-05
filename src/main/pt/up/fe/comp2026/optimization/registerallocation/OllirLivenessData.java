package pt.up.fe.comp2026.optimization.registerallocation;

import org.specs.comp.ollir.inst.Instruction;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

public class OllirLivenessData {

    private final Map<Instruction, Set<String>> use = new HashMap<>();
    private final Map<Instruction, Set<String>> def = new HashMap<>();
    private final Map<Instruction, Set<String>> in = new HashMap<>();
    private final Map<Instruction, Set<String>> out = new HashMap<>();

    public Set<String> getUse(Instruction instruction) {
        return use.computeIfAbsent(instruction, ignored -> new HashSet<>());
    }

    public Set<String> getDef(Instruction instruction) {
        return def.computeIfAbsent(instruction, ignored -> new HashSet<>());
    }

    public Set<String> getIn(Instruction instruction) {
        return in.computeIfAbsent(instruction, ignored -> new HashSet<>());
    }

    public Set<String> getOut(Instruction instruction) {
        return out.computeIfAbsent(instruction, ignored -> new HashSet<>());
    }

    public void setUse(Instruction instruction, Set<String> value) {
        use.put(instruction, new HashSet<>(value));
    }

    public void setDef(Instruction instruction, Set<String> value) {
        def.put(instruction, new HashSet<>(value));
    }

    public void setIn(Instruction instruction, Set<String> value) {
        in.put(instruction, new HashSet<>(value));
    }

    public void setOut(Instruction instruction, Set<String> value) {
        out.put(instruction, new HashSet<>(value));
    }
}