package vfcastro

import vfcastro.data.Expr
import vfcastro.data.Statement
import java.io.File

// Example: Compute sum of numbers from x to 10
// x = 0
// sum = 0
// final = 10
// while (x < final) {
//     if (x % 2 == 0) {
//         sum = sum + x
//     } else {
//         sum = sum + 1
//     }
//     x = x + 1
// }
// return sum
val whileLoopAST = Statement.Block(
    Statement.Assign(
        variable = Expr.Var("x"),
        value = Expr.Const(0)
    ),
    Statement.Assign(
        variable = Expr.Var("sum"),
        value = Expr.Const(0)
    ),
    Statement.Assign(
        variable = Expr.Var("final"),
        value = Expr.Const(10)
    ),
    Statement.While(
        cond = Expr.Lt(Expr.Var("x"), Expr.Var("final")),
        body = Statement.Block(
            Statement.If(
                cond = Expr.Eq(
                    Expr.Mod(Expr.Var("x"), Expr.Const(2)),
                    Expr.Const(0)
                ),
                thenStatement = Statement.Assign(
                    variable = Expr.Var("sum"),
                    value = Expr.Plus(Expr.Var("sum"), Expr.Var("x"))
                ),
                elseStatement = Statement.Assign(
                    variable = Expr.Var("sum"),
                    value = Expr.Plus(Expr.Var("sum"), Expr.Const(1))
                )
            ),
            Statement.Assign(
                variable = Expr.Var("x"),
                value = Expr.Plus(Expr.Var("x"), Expr.Const(1))
            )
        )
    ),
    Statement.Return(
        result = Expr.Var("sum")
    )
)

fun main() {
    val cfgParser = ControlFlowGraphParser()
    val cfg = cfgParser.parse(whileLoopAST)

    val graph = ControlFlowGraphVisualizer(ControlFlowGraphOptimizer.optimize(cfg)).toGraphviz()

    File("cfg.dot").writeText(graph)
}
