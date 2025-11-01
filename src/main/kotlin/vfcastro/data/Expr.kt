package vfcastro.data

sealed interface Expr {
    class Const(val value: Int) : Expr {
        override fun toString(): String {
            return value.toString()
        }
    }
    class Var(val name: String) : Expr {
        override fun toString(): String {
            return name
        }
    }
    class Eq(val left: Expr, val right: Expr) : Expr {
        override fun toString(): String {
            return "($left == $right)"
        }
    }
    class NEq(val left: Expr, val right: Expr) : Expr {
        override fun toString(): String {
            return "($left != $right)"
        }
    }
    class Lt(val left: Expr, val right: Expr) : Expr {
        override fun toString(): String {
            return "($left < $right)"
        }
    }

    class Plus(val left: Expr, val right: Expr) : Expr {
        override fun toString(): String {
            return "($left + $right)"
        }
    }
    class Minus(val left: Expr, val right: Expr) : Expr {
        override fun toString(): String {
            return "($left - $right)"
        }
    }
    class Mul(val left: Expr, val right: Expr) : Expr {
        override fun toString(): String {
            return "($left * $right)"
        }
    }
    class Div(val left: Expr, val right: Expr) : Expr {
        override fun toString(): String {
            return "($left / $right)"
        }
    }
}
