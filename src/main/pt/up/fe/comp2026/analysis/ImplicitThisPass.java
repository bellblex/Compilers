package pt.up.fe.comp2026.analysis;

import pt.up.fe.comp.jmm.analysis.table.MethodSymbol;
import pt.up.fe.comp.jmm.analysis.table.SymbolTable;
import pt.up.fe.comp.jmm.ast.JmmNode;
import pt.up.fe.comp2026.symboltable.JmmSymbolTable;

import java.util.ArrayList;
import java.util.Optional;

import static pt.up.fe.comp2026.jmm.ast.JmmKind.IMPLICIT_CALL_EXPR;
import static pt.up.fe.comp2026.jmm.ast.JmmKind.METHOD_CALL_EXPR;
import static pt.up.fe.comp2026.jmm.ast.JmmKind.THIS_EXPR;

public class ImplicitThisPass extends AnalysisVisitorWithTable {

    public ImplicitThisPass(SymbolTable table) {
        super(table);
    }

    @Override
    protected void buildVisitor() {
        addVisit(IMPLICIT_CALL_EXPR, this::visitImplicitCall);
    }

    private Void visitImplicitCall(JmmNode call, SymbolTable unused) {
        String methodName = call.get("name");
        String currentClass = getSimpleName(table.getFullyQualifiedName());

        ArrayList<JmmNode> argNodes = new ArrayList<>();
        for (int i = 0; i < call.getNumChildren(); i++) {
            argNodes.add(call.getChild(i));
        }

        Optional<MethodSymbol> resolvedMethod = findMethodInHierarchy(this.table, methodName, argNodes);

        if (resolvedMethod.isEmpty()) {
            addReport(newError(call,
                    "Method '" + methodName + "' was not found in class '"
                            + currentClass + "' or its superclasses"));
        } else {
            validateArguments(call, methodName, argNodes, resolvedMethod.get());
        }

        convertToThisCall(call, methodName, argNodes);
        return null;
    }

    private void validateArguments(JmmNode call, String methodName,
                                   ArrayList<JmmNode> argNodes, MethodSymbol method) {
        var params = method.parameters();

        if (argNodes.size() != params.size()) {
            addReport(newError(call,
                    "Method '" + methodName + "' expects " + params.size()
                            + " arguments but got " + argNodes.size()));
            return;
        }

        for (int i = 0; i < argNodes.size(); i++) {
            var argType = types.safeGetExprType(argNodes.get(i));
            var paramType = params.get(i).type();

            if (argType == null) {
                continue;
            }

            if (!types.isAssignable(paramType, argType)) {
                addReport(newError(argNodes.get(i),
                        "Argument " + (i + 1) + " of call to '" + methodName
                                + "' has type '" + argType + "' but expected '" + paramType + "'"));
            }
        }
    }

    private void convertToThisCall(JmmNode call, String methodName, ArrayList<JmmNode> argNodes) {
        JmmNode newCall = call.copy(METHOD_CALL_EXPR);
        newCall.put("method", methodName);

        JmmNode thisNode = call.copy(THIS_EXPR);
        newCall.add(thisNode, 0);

        for (int i = 0; i < argNodes.size(); i++) {
            newCall.add(argNodes.get(i), i + 1);
        }

        call.replace(newCall);
    }

    private Optional<MethodSymbol> findMethodInHierarchy(JmmSymbolTable rootTable, String methodName, ArrayList<JmmNode> argNodes) {
        Optional<SymbolTable> currentTable = Optional.of(rootTable);

        while (currentTable.isPresent()) {
            var methods = currentTable.get().getMethods(methodName);

            for (var method : methods) {
                if (method.parameters().size() == argNodes.size()) {
                    return Optional.of(method);
                }
            }
            if (!methods.isEmpty()) {
                return Optional.of(methods.getFirst());
            }

            String superclassFullName = currentTable.get().getSuperFullyQualifiedName();
            if (superclassFullName == null) {
                return Optional.empty();
            }
            currentTable = rootTable.getImportedSymbolTable(superclassFullName);
        }

        return Optional.empty();
    }

    private String getSimpleName(String fullyQualifiedName) {
        int lastDot = fullyQualifiedName.lastIndexOf('.');
        if (lastDot < 0) {
            return fullyQualifiedName;
        }
        return fullyQualifiedName.substring(lastDot + 1);
    }
}