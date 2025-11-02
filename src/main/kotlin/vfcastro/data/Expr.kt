package vfcastro.data

sealed interface Expr {
    sealed interface BinaryExpr : Expr {
        val left: Expr
        val right: Expr

        fun compute(left: Int, right: Int): Int
        fun reconstruct(left: Expr, right: Expr): BinaryExpr

        fun evaluate(): Expr {
            val evalLeft = if (left is BinaryExpr) (left as BinaryExpr).evaluate() else left
            val evalRight = if (right is BinaryExpr) (right as BinaryExpr).evaluate() else right

            if(evalLeft is Const && evalRight is Const) {
                return Const(compute(evalLeft.value, evalRight.value))
            }

            if (evalLeft !== left || evalRight !== right) {
                return reconstruct(evalLeft, evalRight)
            }
            return this
        }
    }

    data class Const(val value: Int) : Expr {
        override fun toString(): String {
            return value.toString()
        }

        fun isTrue() = value != 0
    }

    data class Var(val name: String) : Expr {
        override fun toString(): String {
            return name
        }
    }

    data class Eq(override val left: Expr, override val right: Expr) : BinaryExpr {
        override fun toString() = "($left == $right)"
        override fun compute(left: Int, right: Int) = if(left == right) 1 else 0
        override fun reconstruct(left: Expr, right: Expr) = Eq(left, right)
    }

    data class NEq(override val left: Expr, override val right: Expr) : BinaryExpr {
        override fun toString() = "($left != $right)"
        override fun compute(left: Int, right: Int) = if(left != right) 1 else 0
        override fun reconstruct(left: Expr, right: Expr) = NEq(left, right)
    }

    data class Lt(override val left: Expr, override val right: Expr) : BinaryExpr {
        override fun toString() = "($left < $right)"
        override fun compute(left: Int, right: Int) = if(left < right) 1 else 0
        override fun reconstruct(left: Expr, right: Expr) = Lt(left, right)
    }

    data class Gt(override val left: Expr, override val right: Expr) : BinaryExpr {
        override fun toString() = "($left > $right)"
        override fun compute(left: Int, right: Int) = if(left > right) 1 else 0
        override fun reconstruct(left: Expr, right: Expr) = Gt(left, right)
    }

    data class LEt(override val left: Expr, override val right: Expr) : BinaryExpr {
        override fun toString() = "($left <= $right)"
        override fun compute(left: Int, right: Int) = if(left <= right) 1 else 0
        override fun reconstruct(left: Expr, right: Expr) = LEt(left, right)
    }

    data class GEt(override val left: Expr, override val right: Expr) : BinaryExpr {
        override fun toString() = "($left >= $right)"
        override fun compute(left: Int, right: Int) = if(left >= right) 1 else 0
        override fun reconstruct(left: Expr, right: Expr) = GEt(left, right)
    }

    data class Plus(override val left: Expr, override val right: Expr) : BinaryExpr {
        override fun toString() = "($left + $right)"
        override fun compute(left: Int, right: Int) = left + right
        override fun reconstruct(left: Expr, right: Expr) = Plus(left, right)
    }

    data class Minus(override val left: Expr, override val right: Expr) : BinaryExpr {
        override fun toString() = "($left - $right)"
        override fun compute(left: Int, right: Int) = left - right
        override fun reconstruct(left: Expr, right: Expr) = Minus(left, right)
    }

    data class Mul(override val left: Expr, override val right: Expr) : BinaryExpr {
        override fun toString() = "($left * $right)"
        override fun compute(left: Int, right: Int) = left * right
        override fun reconstruct(left: Expr, right: Expr) = Mul(left, right)
    }

    data class Div(override val left: Expr, override val right: Expr) : BinaryExpr {
        override fun toString() = "($left / $right)"
        override fun compute(left: Int, right: Int) = left / right
        override fun reconstruct(left: Expr, right: Expr) = Div(left, right)
    }

    data class Mod(override val left: Expr, override val right: Expr) : BinaryExpr {
        override fun toString() = "($left % $right)"
        override fun compute(left: Int, right: Int) = left / right
        override fun reconstruct(left: Expr, right: Expr) = Mod(left, right)
    }
}
