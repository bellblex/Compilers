package pt.up.fe.comp2026.optimization.ollir;

import pt.up.fe.comp.jmm.analysis.table.MethodSymbol;
import pt.up.fe.comp.jmm.analysis.table.SymbolTable;
import pt.up.fe.comp.jmm.analysis.table.type.JmmType;
import pt.up.fe.comp.jmm.ast.AJmmVisitor;
import pt.up.fe.comp.jmm.ast.JmmNode;
import pt.up.fe.comp2026.ast.AstUtils;
import pt.up.fe.comp2026.ast.TypeUtils;
import pt.up.fe.comp2026.ast.VisibilityModifier;
import pt.up.fe.comp2026.jmm.ast.JmmAttributes;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

import static pt.up.fe.comp2026.jmm.ast.JmmKind.*;

/**
 * Generates OLLIR code from JmmNodes that are not expressions.
 */
public class OllirGeneratorVisitor extends AJmmVisitor<Void, String> {

    private static final String SPACE = " ";
    private static final String END_STMT = ";\n";
    private static final String NL = "\n";

    private final SymbolTable table;

    private final TypeUtils types;
    private final OptUtils ollirTypes;
    private final OllirExprGeneratorVisitor exprVisitor;

    private MethodSymbol currentMethod;

    public OllirGeneratorVisitor(SymbolTable table) {
        this.table = table;
        this.types = new TypeUtils(table);
        this.ollirTypes = new OptUtils(types);
        this.exprVisitor = new OllirExprGeneratorVisitor(table, ollirTypes);
        this.currentMethod = null;
    }

    @Override
    protected void buildVisitor() {
        addVisit(PROGRAM, this::visitProgram);
        addVisit(PACKAGE_DECL, this::visitPackageDecl);
        addVisit(IMPORT_DECL, this::visitImportDecl);
        addVisit(CLASS_DECL, this::visitClass);

        addVisit(VAR_DECL, this::simpleVarDecl);
        addVisit(PARAM, this::visitParam);
        addVisit(METHOD_DECL, this::visitMethodDecl);

        addVisit(COMPOUND_STMT, this::visitCompoundStmt);
        addVisit(IF_STMT, this::visitIfStmt);
        addVisit(DO_WHILE_STMT, this::visitDoWhileStmt);
        addVisit(WHILE_STMT, this::visitWhileStmt);
        addVisit(FOR_STMT, this::visitForStmt);
        addVisit(EXPR_STMT, this::visitExprStmt);
        addVisit(RETURN_STMT, this::visitReturn);
        addVisit(ASSIGN_STMT, this::visitAssignStmt);
        addVisit(ARRAY_ASSIGN_STMT, this::visitArrayAssignStmt);

        setDefaultVisit(this::defaultVisit);
    }

    private String visitProgram(JmmNode node, Void unused) {
        StringBuilder code = new StringBuilder();

        node.getChildren().stream()
                .map(this::visit)
                .forEach(code::append);

        return code.toString();
    }

    private String visitPackageDecl(JmmNode packageDecl, Void unused) {
        return "package "
                + String.join(".", packageDecl.getObjectAsList(JmmAttributes.PACKAGE_DECL.PATH.getKey(), String.class))
                + ";\n";
    }

    private String visitImportDecl(JmmNode importDecl, Void unused) {
        return "import "
                + String.join(".", importDecl.getObjectAsList(JmmAttributes.IMPORT_DECL.PATH.getKey(), String.class))
                + ";\n";
    }

    private String visitClass(JmmNode node, Void unused) {
        StringBuilder code = new StringBuilder();

        code.append(NL);
        code.append(ollirTypes.sanitizeId(table.getClassName()));

        var superName = table.getSuper();
        if (superName != null && !superName.isBlank()) {
            code.append(" extends ").append(ollirTypes.sanitizeId(superName));
        }

        code.append(" {\n\n");

        /*
         * Fields must be emitted at the beginning of the class.
         *
         * This handles the arbitrary-position requirement because the source grammar allows:
         * (varDecl | methodDecl)*
         */
        for (var field : AstUtils.getClassFields(node)) {
            code.append("   ").append(buildFieldDecl(field));
        }

        if (!AstUtils.getClassFields(node).isEmpty()) {
            code.append(NL);
        }

        code.append(buildConstructor(node));
        code.append(NL);

        for (var method : AstUtils.getClassMethods(node)) {
            code.append(visit(method));
        }

        code.append("}\n");

        return code.toString();
    }

    private String buildFieldDecl(JmmNode varDecl) {
        var fieldName = ollirTypes.sanitizeId(varDecl.get(JmmAttributes.VAR_DECL.NAME.getKey()));
        var fieldType = ollirTypes.toOllirType(AstUtils.getVarDeclTypeNode(varDecl));

        /*
         * Your grammar does not support field visibility:
         *
         * varDecl : typeNode=type name=ID ('=' expr)? ';'
         *
         * So do not emit public/private/protected for fields.
         */
        return ".field " + fieldName + fieldType + END_STMT;
    }

    private String buildConstructor(JmmNode classNode) {
        StringBuilder code = new StringBuilder();

        code.append("   .construct().V {\n");

        code.append("      invokespecial(this")
                .append(getSuperOllirType())
                .append(", \"<init>\").V;\n");

        for (var field : AstUtils.getClassFields(classNode)) {
            var initializer = AstUtils.getVarDeclInitializer(field);

            if (initializer.isEmpty()) {
                continue;
            }

            var expr = exprVisitor.visit(initializer.get());

            code.append(indent(expr.getComputation(), "      "));

            var fieldName = ollirTypes.sanitizeId(field.get(JmmAttributes.VAR_DECL.NAME.getKey()));
            var fieldType = ollirTypes.toOllirType(AstUtils.getVarDeclTypeNode(field));

            code.append("      putfield(this, ")
                    .append(fieldName)
                    .append(fieldType)
                    .append(", ")
                    .append(expr.getCode())
                    .append(").V;\n");
        }

        code.append("   }\n");

        return code.toString();
    }

    private String getSuperOllirType() {
        var superName = table.getSuper();

        if (superName == null || superName.isBlank()) {
            superName = "java.lang.Object";
        }

        var lastDot = superName.lastIndexOf('.');
        var simpleSuperName = lastDot >= 0 ? superName.substring(lastDot + 1) : superName;

        return "." + ollirTypes.sanitizeId(simpleSuperName);
    }

    private String visitMethodDecl(JmmNode node, Void unused) {
        currentMethod = table.getMethod(TypeUtils.with(table).getMethodDeclSignature(node)).orElseThrow();

        StringBuilder code = new StringBuilder();

        code.append("   .method ");

        code.append(toOllirVisibility(AstUtils.getMethodVisibility(node)));

        if (AstUtils.isStaticMethod(node)) {
            code.append("static ");
        }

        var methodName = ollirTypes.sanitizeId(node.get(JmmAttributes.METHOD_DECL.NAME.getKey()));
        code.append(methodName);

        var paramsCode = node.getChildren(PARAM).stream()
                .map(this::visit)
                .collect(Collectors.joining(", "));

        code.append("(").append(paramsCode).append(")");

        var retType = ollirTypes.toOllirType(currentMethod.returnType());
        code.append(retType);

        code.append(" {\n");

        var stmts = node.getChildren(STMT);

        for (var stmt : stmts) {
            code.append(indent(visit(stmt), "      "));
        }

        if (types.isVoid(currentMethod.returnType())
                && stmts.stream().noneMatch(RETURN_STMT::check)) {
            code.append("      ret.V;\n");
        }

        code.append("   }\n\n");

        currentMethod = null;

        return code.toString();
    }

    private String simpleVarDecl(JmmNode varDecl, Void unused) {
        return ollirTypes.sanitizeId(varDecl.get(JmmAttributes.VAR_DECL.NAME.getKey()))
                + ollirTypes.toOllirType(AstUtils.getVarDeclTypeNode(varDecl))
                + ";";
    }

    private String visitParam(JmmNode param, Void unused) {
        return ollirTypes.sanitizeId(param.get(JmmAttributes.PARAM.NAME.getKey()))
                + ollirTypes.toOllirType(AstUtils.getParamTypeNode(param));
    }

    private String visitAssignStmt(JmmNode node, Void unused) {
        var rhs = exprVisitor.visit(node.getChild(0));

        var varName = node.get(JmmAttributes.ASSIGN_STMT.VAR.getKey());

        JmmType varType = types.getVariableType(node, varName);

        if (varType == null) {
            throw new RuntimeException("Could not get type for variable: " + varName);
        }

        var varOllirType = ollirTypes.toOllirType(varType);
        var safeVarName = ollirTypes.sanitizeId(varName);

        StringBuilder code = new StringBuilder();

        code.append(rhs.getComputation());

        if (types.isFieldAccess(node, varName)) {
            code.append("putfield(this, ")
                    .append(safeVarName)
                    .append(varOllirType)
                    .append(", ")
                    .append(rhs.getCode())
                    .append(").V")
                    .append(END_STMT);

            return code.toString();
        }

        code.append(safeVarName)
                .append(varOllirType)
                .append(SPACE)
                .append(ollirTypes.assignOp(varType))
                .append(SPACE)
                .append(rhs.getCode())
                .append(END_STMT);

        return code.toString();
    }

    private String visitArrayAssignStmt(JmmNode node, Void unused) {
        var varName = node.get(JmmAttributes.ARRAY_ASSIGN_STMT.VAR.getKey());

        var indexExprs = AstUtils.getArrayAssignIndexes(node);
        var valueNode = AstUtils.getArrayAssignValue(node);

        StringBuilder code = new StringBuilder();

        List<String> indicesCode = new ArrayList<>();
        for (var idx : indexExprs) {
            var r = exprVisitor.visit(idx);
            code.append(r.getComputation());
            indicesCode.add(r.getCode());
        }

        var valueResult = exprVisitor.visit(valueNode);
        code.append(valueResult.getComputation());

        JmmType varType = types.getVariableType(node, varName);
        if (varType == null) {
            throw new RuntimeException("Could not get type for variable: " + varName);
        }

        if (indicesCode.isEmpty()) {
            throw new RuntimeException("Array assignment has no index expressions");
        }

        JmmType currentArrayType = varType;
        if (types.getArrayElementType(currentArrayType) == null) {
            throw new RuntimeException("Variable " + varName + " is not an array");
        }

        String safeVarName = ollirTypes.sanitizeId(varName);
        String varOllirType = ollirTypes.toOllirType(varType);
        String currentArrayCode;

        if (types.isFieldAccess(node, varName)) {
            String tempArr = ollirTypes.nextTemp() + varOllirType;
            code.append(tempArr)
                    .append(SPACE)
                    .append(ollirTypes.assignOp(varType))
                    .append(SPACE)
                    .append("getfield(this, ")
                    .append(safeVarName)
                    .append(varOllirType)
                    .append(")")
                    .append(varOllirType)
                    .append(END_STMT);
            currentArrayCode = tempArr;
        } else {
            currentArrayCode = safeVarName + varOllirType;
        }

        // Flatten multidimensional writes: t0 := a[i0]; t0[i1] := v
        for (int i = 0; i < indicesCode.size() - 1; i++) {
            JmmType nestedArrayType = types.getArrayElementType(currentArrayType);
            if (nestedArrayType == null) {
                throw new RuntimeException("Too many indexes in assignment to '" + varName + "'");
            }

            String nestedArrayOllirType = ollirTypes.toOllirType(nestedArrayType);
            String tempNestedArray = ollirTypes.nextTemp() + nestedArrayOllirType;

            String access = currentArrayCode + "[" + indicesCode.get(i) + "]" + nestedArrayOllirType;

            code.append(tempNestedArray)
                    .append(SPACE)
                    .append(ollirTypes.assignOp(nestedArrayType))
                    .append(SPACE)
                    .append(access)
                    .append(END_STMT);

            currentArrayCode = tempNestedArray;
            currentArrayType = nestedArrayType;
        }

        JmmType elementType = types.getArrayElementType(currentArrayType);
        if (elementType == null) {
            throw new RuntimeException("Could not determine element type for assignment to '" + varName + "'");
        }

        String lastIndex = indicesCode.get(indicesCode.size() - 1);
        String dest = currentArrayCode + "[" + lastIndex + "]" + ollirTypes.toOllirType(elementType);
        code.append(dest)
                .append(SPACE)
                .append(ollirTypes.assignOp(elementType))
                .append(SPACE)
                .append(valueResult.getCode())
                .append(END_STMT);

        return code.toString();
    }

    private String visitCompoundStmt(JmmNode node, Void unused) {
        StringBuilder code = new StringBuilder();

        for (var stmt : node.getChildren()) {
            code.append(visit(stmt));
        }

        return code.toString();
    }

    private String buildForAssignment(JmmNode node) {
        var varName = node.get("var");
        var rhs = exprVisitor.visit(node.getChild(0));

        JmmType varType = types.getVariableType(node, varName);

        if (varType == null) {
            throw new RuntimeException("Could not get type for variable: " + varName);
        }

        var varOllirType = ollirTypes.toOllirType(varType);
        var safeVarName = ollirTypes.sanitizeId(varName);

        StringBuilder code = new StringBuilder();

        code.append(rhs.getComputation());

        code.append(safeVarName)
                .append(varOllirType)
                .append(SPACE)
                .append(ollirTypes.assignOp(varType))
                .append(SPACE)
                .append(rhs.getCode())
                .append(END_STMT);

        return code.toString();
    }

    private String visitIfStmt(JmmNode node, Void unused) {
        var condition = exprVisitor.visit(node.getChild(0));
        var thenStmt = node.getChild(1);

        var thenLabel = ollirTypes.nextTemp("if_then");
        var endLabel = ollirTypes.nextTemp("if_end");

        StringBuilder code = new StringBuilder();

        code.append(condition.getComputation());

        code.append("if (")
                .append(condition.getCode())
                .append(") goto ")
                .append(thenLabel)
                .append(END_STMT);

        if (node.getNumChildren() > 2) {
            var elseStmt = node.getChild(2);
            code.append(visit(elseStmt));
        }

        code.append("goto ")
                .append(endLabel)
                .append(END_STMT);

        code.append(thenLabel)
                .append(":\n");

        code.append(visit(thenStmt));

        code.append(endLabel)
                .append(":\n");

        return code.toString();
    }

    private String visitWhileStmt(JmmNode node, Void unused) {
        var condition = exprVisitor.visit(node.getChild(0));
        var bodyStmt = node.getChild(1);

        var condLabel = ollirTypes.nextTemp("while_cond");
        var bodyLabel = ollirTypes.nextTemp("while_body");
        var endLabel = ollirTypes.nextTemp("while_end");

        StringBuilder code = new StringBuilder();

        code.append(condLabel).append(":\n");

        code.append(condition.getComputation());

        code.append("if (")
                .append(condition.getCode())
                .append(") goto ")
                .append(bodyLabel)
                .append(END_STMT);

        code.append("goto ")
                .append(endLabel)
                .append(END_STMT);

        code.append(bodyLabel).append(":\n");

        code.append(visit(bodyStmt));

        code.append("goto ")
                .append(condLabel)
                .append(END_STMT);

        code.append(endLabel).append(":\n");

        return code.toString();
    }

    private String visitDoWhileStmt(JmmNode node, Void unused) {
        var bodyStmt = node.getChild(0);
        var condition = exprVisitor.visit(node.getChild(1));

        var bodyLabel = ollirTypes.nextTemp("do_while_body");
        var endLabel = ollirTypes.nextTemp("do_while_end");

        StringBuilder code = new StringBuilder();

        code.append(bodyLabel).append(":\n");

        code.append(visit(bodyStmt));

        code.append(condition.getComputation());

        code.append("if (")
                .append(condition.getCode())
                .append(") goto ")
                .append(bodyLabel)
                .append(END_STMT);

        code.append(endLabel).append(":\n");

        return code.toString();
    }

    private String visitForStmt(JmmNode node, Void unused) {
        var condLabel = ollirTypes.nextTemp("for_cond");
        var bodyLabel = ollirTypes.nextTemp("for_body");
        var endLabel = ollirTypes.nextTemp("for_end");

        StringBuilder code = new StringBuilder();

        var children = node.getChildren();

        /*
         * Grammar:
         * FOR '(' forAssignment? ';' expr? ';' forAssignment? ')' stmt
         *
         * The body statement is always the last child.
         * The optional init/condition/update appear before it.
         */
        var body = children.get(children.size() - 1);

        JmmNode init = null;
        JmmNode condition = null;
        JmmNode update = null;

        int childIndex = 0;
        int lastHeaderChild = children.size() - 1;

        if (childIndex < lastHeaderChild && FOR_ASSIGNMENT.check(children.get(childIndex))) {
            init = children.get(childIndex++);
        }

        if (childIndex < lastHeaderChild && !FOR_ASSIGNMENT.check(children.get(childIndex))) {
            condition = children.get(childIndex++);
        }

        if (childIndex < lastHeaderChild && FOR_ASSIGNMENT.check(children.get(childIndex))) {
            update = children.get(childIndex);
        }

        if (init != null) {
            code.append(buildForAssignment(init));
        }

        code.append(condLabel).append(":\n");

        if (condition != null) {
            var conditionResult = exprVisitor.visit(condition);

            code.append(conditionResult.getComputation());

            code.append("if (")
                    .append(conditionResult.getCode())
                    .append(") goto ")
                    .append(bodyLabel)
                    .append(END_STMT);

            code.append("goto ")
                    .append(endLabel)
                    .append(END_STMT);
        } else {
            code.append("goto ")
                    .append(bodyLabel)
                    .append(END_STMT);
        }

        code.append(bodyLabel).append(":\n");

        code.append(visit(body));

        if (update != null) {
            code.append(buildForAssignment(update));
        }

        code.append("goto ")
                .append(condLabel)
                .append(END_STMT);

        code.append(endLabel).append(":\n");

        return code.toString();
    }

    private String visitExprStmt(JmmNode node, Void unused) {
        var expr = exprVisitor.visitAsStatement(node.getChild(0));
        return expr.getComputation();
    }

    private String visitReturn(JmmNode node, Void unused) {
        if (currentMethod == null) {
            throw new RuntimeException("Return statement found outside method");
        }

        var retType = currentMethod.returnType();

        if (types.isVoid(retType) || node.getNumChildren() == 0) {
            return "ret.V;\n";
        }

        var expr = exprVisitor.visit(node.getChild(0));
        var retOllirType = ollirTypes.toOllirType(retType);

        StringBuilder code = new StringBuilder();

        code.append(expr.getComputation());

        code.append("ret")
                .append(retOllirType)
                .append(SPACE)
                .append(expr.getCode())
                .append(END_STMT);

        return code.toString();
    }

    private String toOllirVisibility(VisibilityModifier visibility) {
        return switch (visibility) {
            case PUBLIC -> "public ";
            case PRIVATE -> "private ";
            case PROTECTED -> "protected ";
            case DEFAULT -> "";
        };
    }

    private String indent(String code, String prefix) {
        if (code == null || code.isBlank()) {
            return "";
        }

        return code.lines()
                .map(line -> prefix + line)
                .collect(Collectors.joining("\n", "", "\n"));
    }

    /**
     * Default visitor. Visits every child node and returns an empty string.
     */
    private String defaultVisit(JmmNode node, Void unused) {
        for (var child : node.getChildren()) {
            visit(child);
        }

        return "";
    }
}
