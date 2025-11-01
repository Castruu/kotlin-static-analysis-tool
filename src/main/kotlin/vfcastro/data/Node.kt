package vfcastro.data

sealed interface Node {
    class Assign(
        val variable: Expr.Var,
        val value: Expr,
        val next: Node
    ): Node
    class Return(val result: Expr): Node
    class Condition(
        val cond: Expr,
        val nextIfTrue: Node,
        val nextIfFalse: Node
    ): Node
    class While(
        val cond: Expr,
        var nextIfTrue: Node,
        val next: Node,
    ): Node
    object Quit : Node
}
