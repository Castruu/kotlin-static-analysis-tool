package vfcastro

import vfcastro.data.Expr
import vfcastro.data.Statement

val program: Statement = Statement.Block(
    Statement.Assign(Expr.Var("x"), Expr.Const(0)),
    Statement.If(
        Expr.Var("a"),
        Statement.Assign(Expr.Var("y"), Expr.Const(5)),
        Statement.Assign(Expr.Var("y"), Expr.Const(1))
    ),
    Statement.Return(
        Expr.Plus(
            Expr.Mul(Expr.Var("x"), Expr.Const(2)),
            Expr.Var("y")
        )
    )
)

fun main() {
    val cfgParser = ControlFlowGraphParser()
    println(cfgParser.parse(program))
}
