package pt.up.fe.comp2026.optimization;

import pt.up.fe.comp.jmm.analysis.JmmSemanticsResult;
import pt.up.fe.comp.jmm.ollir.JmmOptimization;
import pt.up.fe.comp.jmm.ollir.OllirResult;


import java.util.Collections;

public class JmmOptimizationImpl implements JmmOptimization {

    @Override
    public OllirResult toOllir(JmmSemanticsResult semanticsResult) {

        // Create visitor that will generate the OLLIR code
        var visitor = new OllirGeneratorVisitor(semanticsResult.getSymbolTable());

        // Visit the AST and obtain OLLIR code
        var ollirCode = visitor.visit(semanticsResult.getRootNode());

//        System.out.println("\nOLLIR:\n\n" + ollirCode);

        return new OllirResult(semanticsResult, ollirCode, Collections.emptyList());
    }

    @Override
    public JmmSemanticsResult transformAst(JmmSemanticsResult semanticsResult) {

        var root = semanticsResult.getRootNode();

        /*
         * Normalization should always run.
         *
         * These transformations are not optional optimizations. They simplify the AST
         * for OLLIR generation and can prevent invalid OLLIR.
         */
        var normalizer = new AstNormalization(semanticsResult.getSymbolTable());
        normalizer.normalize(root);

        var config = semanticsResult.config();

        var optimize = config.getOrDefault("optimize", "false").equals("true")
                || config.getOrDefault("o", "false").equals("true");

        if (optimize) {
            var optimizer = new AstOptimizationFoldingPropagation(semanticsResult.getSymbolTable());
            optimizer.optimize(root);

            /*
             * Run normalization again because optimizations such as branch elimination
             * can change the final statement of a void method.
             */
            normalizer.normalize(root);
        }

        return semanticsResult;
    }

    @Override
    public OllirResult transformOllir(OllirResult ollirResult) {

        if (ollirResult.config().getOrDefault("debug", "false").equals("true")) {
            System.out.println("OLLIR CODE:");
            System.out.println(ollirResult.getOllirCode());
        }

        //TODO: Do your OLLIR-based optimizations here

        return ollirResult;
    }

}
