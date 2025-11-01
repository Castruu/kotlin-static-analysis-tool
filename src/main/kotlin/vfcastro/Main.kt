package vfcastro

import vfcastro.data.Expr
import vfcastro.data.Statement
import java.io.File

val complexAST = Statement.Block(
    Statement.Assign(
        variable = Expr.Var("x"),
        value = Expr.Var("0")
    ),
    Statement.Assign(
        variable = Expr.Var("y"),
        value = Expr.Var("10")
    ),
    Statement.If(
        cond = Expr.Var("x < y"),
        thenStatement = Statement.Block(
            Statement.If(
                cond = Expr.Var("x == 0"),
                thenStatement = Statement.Block(
                    Statement.Assign(
                        variable = Expr.Var("x"),
                        value = Expr.Var("1")
                    ),
                    Statement.Assign(
                        variable = Expr.Var("y"),
                        value = Expr.Var("y - 1")
                    )
                ),
                elseStatement = Statement.Assign(
                    variable = Expr.Var("x"),
                    value = Expr.Var("x + 1")
                )
            ),
            Statement.Assign(
                variable = Expr.Var("z"),
                value = Expr.Var("x + y")
            )
        ),
        elseStatement = Statement.Block(
            Statement.If(
                cond = Expr.Var("y > 5"),
                thenStatement = Statement.Block(
                    Statement.Assign(
                        variable = Expr.Var("y"),
                        value = Expr.Var("5")
                    ),
                    Statement.Return(
                        result = Expr.Var("y")
                    )
                ),
                elseStatement = Statement.Assign(
                    variable = Expr.Var("x"),
                    value = Expr.Var("y")
                )
            )
        )
    ),
    Statement.Return(
        result = Expr.Var("x + y")
    )
)

fun main() {
    val cfgParser = ControlFlowGraphParser()
    val dotGraph = ControlFlowGraphVisualizer(cfgParser.parse(complexAST)).toGraphviz()

    File("cfg.dot").writeText(dotGraph)
}
