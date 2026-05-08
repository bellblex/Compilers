package pt.up.fe.comp2026.analysis;

import pt.up.fe.comp.jmm.analysis.JmmAnalysis;
import pt.up.fe.comp.jmm.analysis.JmmSemanticsResult;
import pt.up.fe.comp.jmm.analysis.table.SymbolTable;
import pt.up.fe.comp.jmm.ast.JmmNode;
import pt.up.fe.comp.jmm.parser.JmmParserResult;
import pt.up.fe.comp.jmm.report.Report;
import pt.up.fe.comp.jmm.report.ReportType;
import pt.up.fe.comp.jmm.report.Stage;
import pt.up.fe.comp2026.symboltable.JmmSymbolTableBuilder;

import java.util.ArrayList;
import java.util.List;

/**
 * Implementation of the semantic analysis stage.
 */
public class JmmAnalysisImpl implements JmmAnalysis {


    /**
     * Analysis passes that will be applied to the AST.
     *
     * @param table
     * @return
     */
    private List<AnalysisPass> buildPasses(SymbolTable table) {
        return List.of(
                new ImplicitThisPass(table),
                new StaticContextPass(table),
                new MethodCallsAnalysis(table),
                new UndeclaredVariablePass(table),
                new InvalidClassReferencePass(table),
                new InvalidVoidTypePass(table),
                new InvalidConditionPass(table),
                new InvalidReturnPass(table),
                new InvalidAssignmentPass(table),
                new InvalidFieldInitializerPass(table),
                new InvalidOperationPass(table),
                new ArrayPass(table)
        );
    }

    @Override
    public JmmSemanticsResult buildSymbolTable(JmmParserResult parserResult) {
        JmmNode rootNode = parserResult.rootNode();
        var symbolTableBuilderResults = JmmSymbolTableBuilder.build(rootNode);

        SymbolTable table = symbolTableBuilderResults.table();
        List<Report> reports = symbolTableBuilderResults.reports();

        return new JmmSemanticsResult(parserResult, table, reports);
    }

    @Override
    public JmmSemanticsResult semanticAnalysis(JmmSemanticsResult semanticsResult) {

        var table = semanticsResult.getSymbolTable();

        var analysisVisitors = buildPasses(table);

        var rootNode = semanticsResult.getRootNode();

        var reports = new ArrayList<Report>();

        for (var analysisVisitor : analysisVisitors) {
            try {
                var passReports = analysisVisitor.analyze(rootNode, table);

                var hasSymbolTableErrors = passReports.stream()
                        .anyMatch(report -> report.getType() == ReportType.ERROR);


                reports.addAll(passReports);

                if (hasSymbolTableErrors) {
                    System.out.println("Found errors: " + reports);
                    return new JmmSemanticsResult(semanticsResult, reports);
                }

            } catch (Exception e) {
                reports.add(Report.newError(Stage.SEMANTIC,
                        -1,
                        -1,
                        "Problem while executing analysis pass '" + analysisVisitor.getClass() + "'",
                        e)
                );
                System.out.println("Exception: " + reports);
            }

        }


        return new JmmSemanticsResult(semanticsResult, reports);
    }


}
