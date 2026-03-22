package pt.up.fe.comp2026.symboltable;

import pt.up.fe.comp.jmm.analysis.table.MethodSymbol;
import pt.up.fe.comp.jmm.analysis.table.Symbol;
import pt.up.fe.comp.jmm.analysis.table.Visibility;
import pt.up.fe.comp.jmm.analysis.table.reflection.Importer;
import pt.up.fe.comp.jmm.analysis.table.type.impls.JmmPrimitiveType;
import pt.up.fe.comp.jmm.analysis.table.type.JmmType;
import pt.up.fe.comp.jmm.analysis.table.type.impls.JmmArrayType;
import pt.up.fe.comp.jmm.analysis.table.type.impls.JmmClassType;
import pt.up.fe.comp.jmm.ast.JmmNode;
import pt.up.fe.comp.jmm.report.Report;
import pt.up.fe.comp.jmm.report.Stage;
import pt.up.fe.comp.jmm.utils.Attributes;
import pt.up.fe.comp2026.ast.NodeUtils;
import pt.up.fe.comp2026.ast.TypeUtils;
import pt.up.fe.comp2026.jmm.ast.JmmAttributes;
import pt.up.fe.specs.util.SpecsCheck;

import java.util.*;

import static pt.up.fe.comp2026.jmm.ast.JmmKind.*;

public class JmmSymbolTableBuilder {

    private final JmmNode root;
    private final Importer importer;
    public String className;
    private final List<Report> reports;
    private final List<String> imports;
    private final Map<String, String> declaredClasses;

    /**
     * Only build() can create new instances, this ensures that each instance is used only once,
     * and we do not have to worry about "cleaning state".
     */
    private JmmSymbolTableBuilder(JmmNode root) {
        this.root = root;
        reports = new ArrayList<>();
        imports = new ArrayList<>();
        declaredClasses = new HashMap<>();
        this.importer = Importer.fromThisClassPath();
    }

    private static Report newError(JmmNode node, String message) {
        return Report.newError(
                Stage.SEMANTIC,
                NodeUtils.getLine(node),
                NodeUtils.getColumn(node),
                message,
                null);
    }

    public static SymbolTableBuilderResult build(JmmNode root) {
        return new JmmSymbolTableBuilder(root).buildInternal();
    }

    private List<String> buildImports(JmmNode root) {
        var result = new ArrayList<String>();

        for (var importDecl : root.getChildren(IMPORT_DECL)) {
            var path = importDecl.getObjectAsList("path", String.class);
            var qualifiedName = String.join(".", path);

            result.add(qualifiedName);

            if (!importer.inClassPath(qualifiedName)) {
                reports.add(newError(importDecl, "Imported class '" + qualifiedName + "' does not exist"));
            }
        }

        return result;
    }

    private String buildSuperQualifiedName(JmmNode classDecl, List<String> imports) {
        if (!classDecl.hasAttribute("superName")) {
            return null;
        }

        var superSimpleName = classDecl.get("superName");

        if (superSimpleName.equals(className)) {
            reports.add(newError(classDecl, "Class cannot extend itself"));
            return null;
        }

        var importedSuper = imports.stream()
                .filter(i -> i.equals(superSimpleName) || i.endsWith("." + superSimpleName))
                .findFirst();

        if (importedSuper.isPresent()) {
            return importedSuper.get();
        }

        if (importer.isImplicitImport(superSimpleName)) {
            // safe assumption for implicit java.lang imports
            return "java.lang." + superSimpleName;
        }

        reports.add(newError(classDecl, "Superclass '" + superSimpleName + "' is not imported"));
        return null;
    }

    private List<Symbol> buildFields(JmmNode classDecl) {
        var typeUtils = TypeUtils.with(null);
        var fields = new ArrayList<Symbol>();
        var seen = new HashSet<String>();

        for (var varDecl : classDecl.getChildren(VAR_DECL)) {
            var name = varDecl.get(JmmAttributes.VAR_DECL.NAME);

            if (!seen.add(name)) {
                reports.add(newError(varDecl, "Duplicate field name: " + name));
            }

            fields.add(new Symbol(typeUtils.convertType(varDecl.getChild(0)), name));
        }

        return fields;
    }

    private SymbolTableBuilderResult buildInternal() {


        var packageDecl = root.getChildren(PACKAGE_DECL).getFirst();
        var packagePathList = packageDecl.getObjectAsList("path", String.class);
        var packagePath = String.join(".", packagePathList);
        var imports = buildImports(root);
        var classDecl = root.getObject("classNode", JmmNode.class);
        SpecsCheck.checkArgument(CLASS_DECL.check(classDecl), () -> "Expected a class declaration: " + classDecl);

        this.className = classDecl.get("name");
        var fullyQualifiedName = packagePath + "." + className;

        // Check if className is available
        if (declaredClasses.containsKey(className)) {
            reports.add(newError(root, "'" + className + "' is already defined in this compilation unit"));
        }
        declaredClasses.put(className, fullyQualifiedName);

        var superQualifiedName = buildSuperQualifiedName(classDecl, imports);
        var fields = buildFields(classDecl);
        var methods = buildMethods(classDecl);

        var symbolTable = new JmmSymbolTable(imports, fullyQualifiedName,superQualifiedName, fields, methods, importer);

        return new SymbolTableBuilderResult(symbolTable, reports);
    }

    private List<MethodSymbol> buildMethods(JmmNode classDecl) {

        return classDecl.getChildren(METHOD_DECL).stream()
                .map(this::buildMethod)
                .toList();

    }

    private MethodSymbol buildMethod(JmmNode method) {
        var methodName = method.get("name");
        var typeUtils = TypeUtils.with(null);
        var returnType = typeUtils.convertType(method.getChild(0));

        var seenNames = new java.util.HashSet<String>();
        var params = new java.util.ArrayList<Symbol>();

        for (var paramNode : method.getChildren(PARAM)) {
            var name = paramNode.get(JmmAttributes.PARAM.NAME);
            if (!seenNames.add(name)) {
                this.reports.add(pt.up.fe.comp.jmm.report.Report.newError(
                        pt.up.fe.comp.jmm.report.Stage.SEMANTIC,
                        Integer.parseInt(paramNode.get("lineStart")),
                        Integer.parseInt(paramNode.get("columnStart")),
                        "Duplicate parameter name: " + name,
                        null));
            }
            params.add(new Symbol(typeUtils.convertType(paramNode.getChild(0)), name));
        }

        var locals = new java.util.ArrayList<Symbol>();
        for (var varDecl : method.getChildren(VAR_DECL)) {
            var name = varDecl.get(JmmAttributes.VAR_DECL.NAME);
            if (!seenNames.add(name)) {
                this.reports.add(pt.up.fe.comp.jmm.report.Report.newError(
                        pt.up.fe.comp.jmm.report.Stage.SEMANTIC,
                        Integer.parseInt(varDecl.get("lineStart")),
                        Integer.parseInt(varDecl.get("columnStart")),
                        "Duplicate variable name: " + name,
                        null));
            }
            locals.add(new Symbol(typeUtils.convertType(varDecl.getChild(0)), name));
        }

        var visibility = Visibility.PUBLIC;
        var isStatic = method.getBoolean(JmmAttributes.METHOD_DECL.IS_STATIC, false);

        return new MethodSymbol(methodName, returnType, params, locals, isStatic, visibility);
    }


}
