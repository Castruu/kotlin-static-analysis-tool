package vfcastro.data

sealed interface Statement {
    class Block(vararg val stmt: Statement) : Statement
    class Assign(val variable: Expr.Var, val value: Expr) : Statement
    class If(
        val cond: Expr,
        val thenStatement: Statement,
        val elseStatement: Statement? = null
    ) : Statement
    class Return(val result: Expr) : Statement
    class While(val cond: Expr, val body: Statement): Statement
}
