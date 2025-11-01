package vfcastro.data

sealed interface Expr {
    class Const(val value: Int) : Expr
    class Var(val name: String) : Expr
    class Eq(val left: Expr, val right: Expr) : Expr
    class NEq(val left: Expr, val right: Expr) : Expr
    class Lt(val left: Expr, val right: Expr) : Expr

    class Plus(val left: Expr, val right: Expr) : Expr
    class Minus(val left: Expr, val right: Expr) : Expr
    class Mul(val left: Expr, val right: Expr) : Expr
    class Div(val left: Expr, val right: Expr) : Expr
}
