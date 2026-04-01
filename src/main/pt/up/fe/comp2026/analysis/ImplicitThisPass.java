package pt.up.fe.comp2026.analysis;

import pt.up.fe.comp.jmm.analysis.table.MethodSymbol;
import pt.up.fe.comp.jmm.analysis.table.SymbolTable;
import pt.up.fe.comp.jmm.ast.JmmNode;
import pt.up.fe.comp2026.symboltable.JmmSymbolTable;

import java.util.ArrayList;
import java.util.Optional;

import static pt.up.fe.comp2026.jmm.ast.JmmKind.*;

public class ImplicitThisPass extends AnalysisVisitorWithTable {

    public ImplicitThisPass(SymbolTable table) {
        super(table);
    }

    @Override
    protected void buildVisitor() {
        addVisit(IMPLICIT_CALL_EXPR, this::visitImplicitCall);
    }

    private Void visitImplicitCall(JmmNode call, SymbolTable unused) {
        var methodName = call.get("name");
        var currentClass = simpleName(table.getFullyQualifiedName());

        var argNodes = new ArrayList<JmmNode>();
        for (int i = 0; i < call.getNumChildren(); i++) {
            argNodes.add(call.getChild(i));
        }

        var resolvedMethod = resolveMethodInClassHierarchy(this.table, methodName);

        if (resolvedMethod.isEmpty()) {
            addReport(newError(call,
                    "Method '" + methodName + "' was not found in class '" +
                            currentClass + "' or its superclasses"));
        } else {
            var method = resolvedMethod.get();
            var params = method.parameters();

            if (argNodes.size() != params.size()) {
                addReport(newError(call,
                        "Method '" + methodName + "' expects " + params.size()
                                + " arguments but got " + argNodes.size()));
            } else {
                for (int i = 0; i < argNodes.size(); i++) {
                    var argType = types.safeGetExprType(argNodes.get(i));
                    var paramType = params.get(i).type();
                    if (argType == null) continue;
                    if (!types.isAssignable(paramType, argType)) {
                        addReport(newError(argNodes.get(i),
                                "Argument " + (i + 1) + " of call to '" + methodName
                                        + "' has type '" + argType + "' but expected '" + paramType + "'"));
                    }
                }
            }
        }

        // Normaliza SEMPRE para MethodCallExpr com this
        normalizeToMethodCall(call, methodName, argNodes);
        return null;
    }

    private void normalizeToMethodCall(JmmNode call, String methodName, ArrayList<JmmNode> argNodes) {
        var newCall = call.copy(METHOD_CALL_EXPR);
        newCall.put("method", methodName);

        var thisNode = call.copy(THIS_EXPR);
        newCall.add(thisNode, 0);

        for (int i = 0; i < argNodes.size(); i++) {
            newCall.add(argNodes.get(i), i + 1);
        }

        call.replace(newCall);
    }

    private Optional<MethodSymbol> resolveMethodInClassHierarchy(JmmSymbolTable rootTable, String methodName) {
        Optional<SymbolTable> currentOpt = Optional.of(rootTable);
        while (currentOpt.isPresent()) {
            var methods = currentOpt.get().getMethods(methodName);
            if (!methods.isEmpty()) return Optional.of(methods.getFirst());
            var superFqcn = currentOpt.get().getSuperFullyQualifiedName();
            if (superFqcn == null) return Optional.empty();
            currentOpt = rootTable.getImportedSymbolTable(superFqcn);
        }
        return Optional.empty();
    }

    private String simpleName(String fqcn) {
        var idx = fqcn.lastIndexOf('.');
        return idx < 0 ? fqcn : fqcn.substring(idx + 1);
    }
}