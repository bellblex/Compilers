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

    private SymbolTableBuilderResult buildInternal() {


        var packageDecl = root.getChildren(PACKAGE_DECL).getFirst();
        var packagePathList = packageDecl.getObjectAsList("path", String.class);
        var packagePath = String.join(".", packagePathList);

        var classDecl = root.getObject("classNode", JmmNode.class);
        SpecsCheck.checkArgument(CLASS_DECL.check(classDecl), () -> "Expected a class declaration: " + classDecl);

        this.className = classDecl.get("name");
        var fullyQualifiedName = packagePath + "." + className;

        // Check if className is available
        if (declaredClasses.containsKey(className)) {
            reports.add(newError(root, "'" + className + "' is already defined in this compilation unit"));
        }

        // Extract Super Qualified name and add if has super
        var superClass = classDecl.getOptional("superName").orElse(null);

        declaredClasses.put(className, fullyQualifiedName);


        var methods = buildMethods(classDecl);

        var fields = buildFields(classDecl);

        var symbolTable = new JmmSymbolTable(imports, fullyQualifiedName, superClass, fields, methods, importer);

        return new SymbolTableBuilderResult(symbolTable, reports);
    }

    private List<Symbol> buildFields(JmmNode classDecl) {
        var typeUtils = TypeUtils.with(null);
        var seenNames = new java.util.HashSet<String>();
        var fields = new java.util.ArrayList<Symbol>();

        for (var varDecl : classDecl.getChildren(VAR_DECL)) {
            var name = varDecl.get(JmmAttributes.VAR_DECL.NAME);

            if (!seenNames.add(name)) {
                this.reports.add(pt.up.fe.comp.jmm.report.Report.newError(
                        pt.up.fe.comp.jmm.report.Stage.SEMANTIC,
                        Integer.parseInt(varDecl.get("lineStart")),
                        Integer.parseInt(varDecl.get("colStart")),
                        "Duplicate field name: " + name,
                        null));
                continue;
            }

            var typeNode = varDecl.getObject("typeNode", JmmNode.class);
            fields.add(new Symbol(typeUtils.convertType(typeNode), name));
        }

        return fields;
    }

    private List<MethodSymbol> buildMethods(JmmNode classDecl) {
        var methods = new ArrayList<MethodSymbol>();
        var seenMethodSignatures = new HashSet<String>();

        for (var methodDecl : classDecl.getChildren(METHOD_DECL)) {
            var signature = methodDecl.get("name"); // or full signature if needed

            if (!seenMethodSignatures.add(signature)) {
                reports.add(newError(methodDecl, "Duplicate method signature '" + signature + "'"));
                continue;
            }

            methods.add(buildMethod(methodDecl));
        }

            return methods;
    }

    private MethodSymbol buildMethod (JmmNode method){
        var methodName = method.get("name");
        var typeUtils = TypeUtils.with(null);

        var returnTypeNode = method.getObject("returnType", JmmNode.class);
        var returnType = typeUtils.convertType(returnTypeNode);

        var seenNames = new java.util.HashSet<String>();
        var params = new java.util.ArrayList<Symbol>();

        for (var paramNode : method.getChildren(PARAM)) {
            var name = paramNode.get(JmmAttributes.PARAM.NAME);
            if (!seenNames.add(name)) {
                this.reports.add(pt.up.fe.comp.jmm.report.Report.newError(
                        pt.up.fe.comp.jmm.report.Stage.SEMANTIC,
                        Integer.parseInt(paramNode.get("lineStart")),
                        Integer.parseInt(paramNode.get("colStart")),
                        "Duplicate parameter name: " + name,
                        null));
            }

            var paramTypeNode = paramNode.getObject("typeNode", JmmNode.class);
            params.add(new Symbol(typeUtils.convertType(paramTypeNode), name));
        }

        var locals = new java.util.ArrayList<Symbol>();
        for (var varDecl : method.getChildren(VAR_DECL)) {
            var name = varDecl.get(JmmAttributes.VAR_DECL.NAME);
            if (!seenNames.add(name)) {
                this.reports.add(pt.up.fe.comp.jmm.report.Report.newError(
                        pt.up.fe.comp.jmm.report.Stage.SEMANTIC,
                        Integer.parseInt(varDecl.get("lineStart")),
                        Integer.parseInt(varDecl.get("colStart")),
                        "Duplicate variable name: " + name,
                        null));
            }

            var localTypeNode = varDecl.getObject("typeNode", JmmNode.class);
            locals.add(new Symbol(typeUtils.convertType(localTypeNode), name));
        }

        var visibility = Visibility.PUBLIC;
        var isStatic = method.getBoolean(JmmAttributes.METHOD_DECL.IS_STATIC, false);

        return new MethodSymbol(methodName, returnType, params, locals, isStatic, visibility);
    }
}
