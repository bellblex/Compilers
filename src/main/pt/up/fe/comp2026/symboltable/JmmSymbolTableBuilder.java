package pt.up.fe.comp2026.symboltable;

import pt.up.fe.comp.jmm.analysis.table.MethodSymbol;
import pt.up.fe.comp.jmm.analysis.table.Symbol;
import pt.up.fe.comp.jmm.analysis.table.Visibility;
import pt.up.fe.comp.jmm.analysis.table.reflection.Importer;
import pt.up.fe.comp.jmm.analysis.table.type.JmmType;
import pt.up.fe.comp.jmm.analysis.table.type.impls.JmmArrayType;
import pt.up.fe.comp.jmm.analysis.table.type.impls.JmmClassType;
import pt.up.fe.comp.jmm.analysis.table.type.impls.JmmPrimitiveType;
import pt.up.fe.comp.jmm.ast.JmmNode;
import pt.up.fe.comp.jmm.report.Report;
import pt.up.fe.comp.jmm.report.Stage;
import pt.up.fe.comp2026.ast.NodeUtils;
import pt.up.fe.comp2026.jmm.ast.JmmAttributes;
import pt.up.fe.specs.util.SpecsCheck;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;

import static pt.up.fe.comp2026.jmm.ast.JmmKind.*;

public class JmmSymbolTableBuilder {

    private final JmmNode root;
    private final Importer importer;
    public String className;
    private String classQualifiedName;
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

        var importSet = new LinkedHashSet<String>();
        for (var importDecl : root.getChildren(IMPORT_DECL)) {
            var importPath = String.join(".", importDecl.getObjectAsList("path", String.class));
            importSet.add(importPath);

            if (importer.getSymbolTableOf(importPath).isEmpty()) {
                reports.add(newError(importDecl, "Imported class '" + importPath + "' could not be resolved"));
            }
        }
        imports.addAll(importSet);

        var classDecl = root.getObject("classNode", JmmNode.class);
        SpecsCheck.checkArgument(CLASS_DECL.check(classDecl), () -> "Expected a class declaration: " + classDecl);

        this.className = classDecl.get("name");
        this.classQualifiedName = packagePath + "." + className;

        if (declaredClasses.containsKey(className)) {
            reports.add(newError(root, "'" + className + "' is already defined in this compilation unit"));
        }
        declaredClasses.put(className, classQualifiedName);

        var superQualifiedName = buildSuperQualifiedName(classDecl);
        var fields = buildFields(classDecl);
        var methods = buildMethods(classDecl);

        var symbolTable = new JmmSymbolTable(imports, classQualifiedName, superQualifiedName, fields, methods, importer);

        return new SymbolTableBuilderResult(symbolTable, reports);
    }

    private String buildSuperQualifiedName(JmmNode classDecl) {
        var superNameOpt = classDecl.getOptional("superName");
        if (superNameOpt.isEmpty()) {
            return null;
        }

        var superName = superNameOpt.get();

        if (superName.equals(className)) {
            reports.add(newError(classDecl, "Class '" + className + "' cannot extend itself"));
            return null;
        }

        var importedSuper = getImportedFullyQualifiedName(superName);
        if (importedSuper.isPresent()) {
            return importedSuper.get();
        }

        return importer.tryImplicitImport(superName)
                .map(st -> st.getFullyQualifiedName())
                .orElseGet(() -> {
                    reports.add(newError(classDecl, "Superclass '" + superName + "' is not imported"));
                    return null;
                });
    }

    private List<Symbol> buildFields(JmmNode classDecl) {

        var fields = new ArrayList<Symbol>();
        var seenNames = new HashSet<String>();

        for (var fieldDecl : classDecl.getChildren(VAR_DECL)) {
            var fieldName = fieldDecl.get("name");

            if (!seenNames.add(fieldName)) {
                reports.add(newError(fieldDecl, "Duplicate field name: " + fieldName));
                continue;
            }

            fields.add(new Symbol(resolveType(fieldDecl.getChild(0)), fieldName));
        }

        return fields;
    }

    private List<MethodSymbol> buildMethods(JmmNode classDecl) {

        var methods = new ArrayList<MethodSymbol>();
        var seenSignatures = new HashSet<String>();

        for (var methodDecl : classDecl.getChildren(METHOD_DECL)) {
            var method = buildMethod(methodDecl);
            var signatureKey = method.signature().toString();

            if (!seenSignatures.add(signatureKey)) {
                reports.add(newError(methodDecl, "Duplicate method declaration: " + signatureKey));
                continue;
            }

            methods.add(method);
        }

        return methods;
    }

    private MethodSymbol buildMethod(JmmNode method) {
        var methodName = method.get("name");
        var returnType = resolveType(method.getChild(0));

        var seenNames = new HashSet<String>();
        var params = new ArrayList<Symbol>();

        for (var paramNode : method.getChildren(PARAM)) {
            var name = paramNode.get("name");
            if (!seenNames.add(name)) {
                reports.add(newError(paramNode, "Duplicate parameter name: " + name));
                continue;
            }
            params.add(new Symbol(resolveType(paramNode.getChild(0)), name));
        }

        var locals = new ArrayList<Symbol>();
        for (var varDecl : method.getChildren(VAR_DECL)) {
            var name = varDecl.get("name");
            if (!seenNames.add(name)) {
                reports.add(newError(varDecl, "Duplicate variable name: " + name));
                continue;
            }
            locals.add(new Symbol(resolveType(varDecl.getChild(0)), name));
        }

        var visibility = getVisibility(method);
        var isStatic = method.getBoolean(JmmAttributes.METHOD_DECL.IS_STATIC, false);

        return new MethodSymbol(methodName, returnType, params, locals, isStatic, visibility);
    }

    private Visibility getVisibility(JmmNode methodDecl) {
        var explicitVisibility = methodDecl.getOptional("visibility")
                .map(v -> v.toUpperCase(Locale.ROOT))
                .orElse("");

        if (!explicitVisibility.isBlank()) {
            try {
                return Visibility.valueOf(explicitVisibility);
            } catch (IllegalArgumentException ignored) {
                // Fallback for grammars that only expose isPublic.
            }
        }

        if (NodeUtils.getBooleanAttribute(methodDecl, "isPublic", "false")) {
            return Visibility.PUBLIC;
        }

        return Visibility.PACKAGE_PROTECTED;
    }

    private JmmType resolveType(JmmNode typeNode) {
        SpecsCheck.checkArgument(TYPE.check(typeNode), () -> "Expected TYPE node, got: " + typeNode);

        var name = typeNode.get("name");
        var isArray = typeNode.getOptional("isArray").isPresent();

        var primitive = JmmPrimitiveType.fromString(name);
        if (primitive.isPresent()) {
            return isArray ? new JmmArrayType(primitive.get(), 1) : primitive.get();
        }

        JmmType classType;
        if (name.equals(className) || name.equals(classQualifiedName)) {
            classType = JmmClassType.ofInstance(classQualifiedName, false);
        } else if (getImportedFullyQualifiedName(name).isPresent() || importer.isImplicitImport(name)) {
            classType = new JmmClassType(name, true, false);
        } else {
            classType = new JmmClassType(name, false, false);
        }

        return isArray ? new JmmArrayType(classType, 1) : classType;
    }

    private Optional<String> getImportedFullyQualifiedName(String simpleName) {
        var dottedSimpleName = "." + simpleName;
        return imports.stream()
                .filter(importPath -> importPath.equals(simpleName) || importPath.endsWith(dottedSimpleName))
                .findFirst();
    }
}
