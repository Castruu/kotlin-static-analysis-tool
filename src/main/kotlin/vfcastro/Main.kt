package vfcastro

import vfcastro.data.Expr
import vfcastro.data.Statement
import java.io.File

val whileLoopAST = Statement.Block(
    Statement.Assign(
        variable = Expr.Var("x"),
        value = Expr.Var("0")
    ),
    Statement.Assign(
        variable = Expr.Var("sum"),
        value = Expr.Var("0")
    ),
    Statement.While(
        cond = Expr.Var("x < 10"),
        body = Statement.Block(
            Statement.If(
                cond = Expr.Var("x % 2 == 0"),
                thenStatement = Statement.Assign(
                    variable = Expr.Var("sum"),
                    value = Expr.Var("sum + x")
                ),
                elseStatement = Statement.Assign(
                    variable = Expr.Var("sum"),
                    value = Expr.Var("sum + 1")
                )
            ),
            Statement.Assign(
                variable = Expr.Var("x"),
                value = Expr.Var("x + 1")
            )
        )
    ),
    Statement.Return(
        result = Expr.Var("sum")
    )
)

fun main() {
    val cfgParser = ControlFlowGraphParser()
    val dotGraph = ControlFlowGraphVisualizer(cfgParser.parse(whileLoopAST)).toGraphviz()

    File("cfg.dot").writeText(dotGraph)
}
