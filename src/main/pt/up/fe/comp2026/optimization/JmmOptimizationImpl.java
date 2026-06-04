package pt.up.fe.comp2026.optimization;

import pt.up.fe.comp.jmm.analysis.JmmSemanticsResult;
import pt.up.fe.comp.jmm.ollir.JmmOptimization;
import pt.up.fe.comp.jmm.ollir.OllirResult;
import pt.up.fe.comp2026.CompilerConfig;
import pt.up.fe.comp2026.optimization.ast.AstNormalization;
import pt.up.fe.comp2026.optimization.ast.constprop.AstOptimizationFoldingPropagation;
import pt.up.fe.comp2026.optimization.ollir.OllirConditionTempElimination;
import pt.up.fe.comp2026.optimization.ollir.OllirGeneratorVisitor;
import pt.up.fe.comp2026.optimization.registerallocation.OllirRegisterAllocator;

import java.util.Collections;

public class JmmOptimizationImpl implements JmmOptimization {

    @Override
    public OllirResult toOllir(JmmSemanticsResult semanticsResult) {

        var visitor = new OllirGeneratorVisitor(semanticsResult.getSymbolTable());
        var ollirCode = visitor.visit(semanticsResult.getRootNode());

        return new OllirResult(semanticsResult, ollirCode, Collections.emptyList());
    }

    @Override
    public JmmSemanticsResult transformAst(JmmSemanticsResult semanticsResult) {

        var root = semanticsResult.getRootNode();

        /*
         * Always normalize before OLLIR generation.
         */
        var normalizer = new AstNormalization(semanticsResult.getSymbolTable());
        normalizer.normalize(root);

        if (CompilerConfig.getOptimize(semanticsResult.config())) {
            var optimizer = new AstOptimizationFoldingPropagation(semanticsResult.getSymbolTable());
            optimizer.optimize(root);

            /*
             * Optimize can change the final structure of methods/statements,
             * so normalize again afterwards.
             */
            normalizer.normalize(root);
        }

        return semanticsResult;
    }

    @Override
    public OllirResult transformOllir(OllirResult ollirResult) {

        var registerAllocation = CompilerConfig.getRegisterAllocation(ollirResult.config());

        if (registerAllocation >= 0) {
            var conditionTempElimination = new OllirConditionTempElimination();
            conditionTempElimination.optimize(ollirResult);
            var allocator = new OllirRegisterAllocator(registerAllocation);
            allocator.optimize(ollirResult);
        }

        return ollirResult;
    }
}