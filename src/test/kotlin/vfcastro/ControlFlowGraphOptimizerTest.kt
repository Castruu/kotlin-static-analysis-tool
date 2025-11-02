package vfcastro

import vfcastro.data.Expr
import vfcastro.data.Node
import vfcastro.data.Statement
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs

/**
 * Tests for the Control Flow Graph Optimizer.
 * Ensures that constant propagation and constant folding work correctly.
 */
class ControlFlowGraphOptimizerTest {

    private val parser = ControlFlowGraphParser()

    @Test
    fun `test constant propagation in single assignment`() {
        // x = 5
        // return x
        val ast = Statement.Block(
            Statement.Assign(Expr.Var("x"), Expr.Const(5)),
            Statement.Return(Expr.Var("x"))
        )

        val cfg = parser.parse(ast)
        val optimized = ControlFlowGraphOptimizer.optimize(cfg)

        // Navigate to return statement
        val assign = optimized.entry as Node.Assign
        val returnNode = assign.next as Node.Return

        // x should be replaced with 5
        assertIs<Expr.Const>(returnNode.result)
        assertEquals(5, returnNode.result.value)
    }

    @Test
    fun `test constant folding in arithmetic expression`() {
        // x = 5
        // y = x + 3
        // return y
        val ast = Statement.Block(
            Statement.Assign(Expr.Var("x"), Expr.Const(5)),
            Statement.Assign(Expr.Var("y"), Expr.Plus(Expr.Var("x"), Expr.Const(3))),
            Statement.Return(Expr.Var("y"))
        )

        val cfg = parser.parse(ast)
        val optimized = ControlFlowGraphOptimizer.optimize(cfg)

        // Navigate: x = 5 -> y = ? -> return ?
        val xAssign = optimized.entry as Node.Assign
        val yAssign = xAssign.next as Node.Assign
        val returnNode = yAssign.next as Node.Return

        // y should be assigned 8 (5 + 3 folded)
        assertIs<Expr.Const>(yAssign.value)
        assertEquals(8, yAssign.value.value)

        // return should also have 8
        assertIs<Expr.Const>(returnNode.result)
        assertEquals(8, returnNode.result.value)
    }

    @Test
    fun `test constant propagation through multiple assignments`() {
        // x = 2
        // y = x * 3
        // z = y + x
        // return z
        val ast = Statement.Block(
            Statement.Assign(Expr.Var("x"), Expr.Const(2)),
            Statement.Assign(Expr.Var("y"), Expr.Mul(Expr.Var("x"), Expr.Const(3))),
            Statement.Assign(Expr.Var("z"), Expr.Plus(Expr.Var("y"), Expr.Var("x"))),
            Statement.Return(Expr.Var("z"))
        )

        val cfg = parser.parse(ast)
        val optimized = ControlFlowGraphOptimizer.optimize(cfg)

        // Navigate to final return
        var current: Node = optimized.entry
        while (current !is Node.Return) {
            current = when (current) {
                is Node.Assign -> current.next
                else -> break
            }
        }

        assertIs<Node.Return>(current)
        val returnNode = current

        // z = (2 * 3) + 2 = 8
        assertIs<Expr.Const>(returnNode.result)
        assertEquals(8, returnNode.result.value)
    }

    @Test
    fun `test dead branch elimination - true condition`() {
        // x = 1
        // if (x == 1) {
        //     y = 10
        // } else {
        //     y = 20
        // }
        // return y
        val ast = Statement.Block(
            Statement.Assign(Expr.Var("x"), Expr.Const(1)),
            Statement.If(
                cond = Expr.Eq(Expr.Var("x"), Expr.Const(1)),
                thenStatement = Statement.Assign(Expr.Var("y"), Expr.Const(10)),
                elseStatement = Statement.Assign(Expr.Var("y"), Expr.Const(20))
            ),
            Statement.Return(Expr.Var("y"))
        )

        val cfg = parser.parse(ast)
        val optimized = ControlFlowGraphOptimizer.optimize(cfg)

        // Navigate: x = 1 -> should skip directly to y = 10 (no condition node)
        val xAssign = optimized.entry as Node.Assign
        val next = xAssign.next

        // The condition should be eliminated, going directly to the true branch
        assertIs<Node.Assign>(next)
        assertEquals("y", next.variable.name)
        assertEquals(10, (next.value as Expr.Const).value)

        // Return should have 10
        val returnNode = next.next as Node.Return
        assertIs<Expr.Const>(returnNode.result)
        assertEquals(10, returnNode.result.value)
    }

    @Test
    fun `test dead branch elimination - false condition`() {
        // x = 1
        // if (x == 2) {
        //     y = 10
        // } else {
        //     y = 20
        // }
        // return y
        val ast = Statement.Block(
            Statement.Assign(Expr.Var("x"), Expr.Const(1)),
            Statement.If(
                cond = Expr.Eq(Expr.Var("x"), Expr.Const(2)),
                thenStatement = Statement.Assign(Expr.Var("y"), Expr.Const(10)),
                elseStatement = Statement.Assign(Expr.Var("y"), Expr.Const(20))
            ),
            Statement.Return(Expr.Var("y"))
        )

        val cfg = parser.parse(ast)
        val optimized = ControlFlowGraphOptimizer.optimize(cfg)

        // Navigate to the assignment after x = 1
        val xAssign = optimized.entry as Node.Assign
        val yAssign = xAssign.next as Node.Assign

        // Should take false branch: y = 20
        assertEquals("y", yAssign.variable.name)
        assertEquals(20, (yAssign.value as Expr.Const).value)
    }

    @Test
    fun `test while loop with constant false condition is eliminated`() {
        // x = 5
        // while (x < 5) {
        //     x = x + 1
        // }
        // return x
        val ast = Statement.Block(
            Statement.Assign(Expr.Var("x"), Expr.Const(5)),
            Statement.While(
                cond = Expr.Lt(Expr.Var("x"), Expr.Const(5)),
                body = Statement.Assign(Expr.Var("x"), Expr.Plus(Expr.Var("x"), Expr.Const(1)))
            ),
            Statement.Return(Expr.Var("x"))
        )

        val cfg = parser.parse(ast)
        val optimized = ControlFlowGraphOptimizer.optimize(cfg)

        // Navigate: x = 5 -> should skip while entirely
        val xAssign = optimized.entry as Node.Assign
        val next = xAssign.next

        // While loop should be eliminated (x < 5 is false when x = 5)
        assertIs<Node.Return>(next)
        assertEquals(5, (next.result as Expr.Const).value)
    }

    @Test
    fun `test state merging at join points - different values`() {
        // if (a) {
        //     x = 1
        // } else {
        //     x = 2
        // }
        // return x  // x is unknown here (different values from branches)
        val ast = Statement.Block(
            Statement.If(
                cond = Expr.Var("a"),
                thenStatement = Statement.Assign(Expr.Var("x"), Expr.Const(1)),
                elseStatement = Statement.Assign(Expr.Var("x"), Expr.Const(2))
            ),
            Statement.Return(Expr.Var("x"))
        )

        val cfg = parser.parse(ast)
        val optimized = ControlFlowGraphOptimizer.optimize(cfg)

        // Find the return node
        val condition = optimized.entry as Node.Condition
        val trueAssign = condition.nextIfTrue as Node.Assign
        val returnNode = trueAssign.next as Node.Return

        // x should remain a variable (not folded) because it has different values
        assertIs<Expr.Var>(returnNode.result)
        assertEquals("x", returnNode.result.name)
    }

    @Test
    fun `test state merging at join points - same values`() {
        // if (a) {
        //     x = 5
        // } else {
        //     x = 5
        // }
        // return x  // x is known to be 5
        val ast = Statement.Block(
            Statement.If(
                cond = Expr.Var("a"),
                thenStatement = Statement.Assign(Expr.Var("x"), Expr.Const(5)),
                elseStatement = Statement.Assign(Expr.Var("x"), Expr.Const(5))
            ),
            Statement.Return(Expr.Var("x"))
        )

        val cfg = parser.parse(ast)
        val optimized = ControlFlowGraphOptimizer.optimize(cfg)

        // Find the return node
        val condition = optimized.entry as Node.Condition
        val trueAssign = condition.nextIfTrue as Node.Assign
        val returnNode = trueAssign.next as Node.Return

        // x should be folded to 5 (both branches assign the same value)
        assertIs<Expr.Const>(returnNode.result)
        assertEquals(5, returnNode.result.value)
    }

    @Test
    fun `test complex constant folding with multiple operations`() {
        // x = 2
        // y = 3
        // z = (x + y) * (x - y) + x * y
        // return z
        // Expected: (2 + 3) * (2 - 3) + 2 * 3 = 5 * (-1) + 6 = -5 + 6 = 1
        val ast = Statement.Block(
            Statement.Assign(Expr.Var("x"), Expr.Const(2)),
            Statement.Assign(Expr.Var("y"), Expr.Const(3)),
            Statement.Assign(
                Expr.Var("z"),
                Expr.Plus(
                    Expr.Mul(
                        Expr.Plus(Expr.Var("x"), Expr.Var("y")),
                        Expr.Minus(Expr.Var("x"), Expr.Var("y"))
                    ),
                    Expr.Mul(Expr.Var("x"), Expr.Var("y"))
                )
            ),
            Statement.Return(Expr.Var("z"))
        )

        val cfg = parser.parse(ast)
        val optimized = ControlFlowGraphOptimizer.optimize(cfg)

        // Navigate to return
        var current: Node = optimized.entry
        while (current !is Node.Return) {
            current = when (current) {
                is Node.Assign -> current.next
                else -> break
            }
        }

        assertIs<Node.Return>(current)
        val returnNode = current
        assertIs<Expr.Const>(returnNode.result)
        assertEquals(1, returnNode.result.value)
    }

    @Test
    fun `test variable not constant propagated when reassigned`() {
        // x = 5
        // x = x + 1
        // return x
        val ast = Statement.Block(
            Statement.Assign(Expr.Var("x"), Expr.Const(5)),
            Statement.Assign(Expr.Var("x"), Expr.Plus(Expr.Var("x"), Expr.Const(1))),
            Statement.Return(Expr.Var("x"))
        )

        val cfg = parser.parse(ast)
        val optimized = ControlFlowGraphOptimizer.optimize(cfg)

        // Navigate to return
        val firstAssign = optimized.entry as Node.Assign
        val secondAssign = firstAssign.next as Node.Assign
        val returnNode = secondAssign.next as Node.Return

        // Second assignment should fold to x = 6
        assertIs<Expr.Const>(secondAssign.value)
        assertEquals(6, secondAssign.value.value)

        // Return should have 6
        assertIs<Expr.Const>(returnNode.result)
        assertEquals(6, returnNode.result.value)
    }

    @Test
    fun `test comparison operators constant folding`() {
        // Tests for Eq, NEq, Lt, Gt, LEt, GEt
        val testCases = listOf(
            Triple(Expr.Eq(Expr.Const(5), Expr.Const(5)), "==", 1),  // true
            Triple(Expr.Eq(Expr.Const(5), Expr.Const(3)), "==", 0),  // false
            Triple(Expr.NEq(Expr.Const(5), Expr.Const(3)), "!=", 1), // true
            Triple(Expr.Lt(Expr.Const(3), Expr.Const(5)), "<", 1),   // true
            Triple(Expr.Gt(Expr.Const(5), Expr.Const(3)), ">", 1),   // true
            Triple(Expr.LEt(Expr.Const(5), Expr.Const(5)), "<=", 1), // true
            Triple(Expr.GEt(Expr.Const(5), Expr.Const(5)), ">=", 1)  // true
        )

        testCases.forEach { (expr, op, expected) ->
            val ast = Statement.Block(
                Statement.Assign(Expr.Var("x"), expr),
                Statement.Return(Expr.Var("x"))
            )

            val cfg = parser.parse(ast)
            val optimized = ControlFlowGraphOptimizer.optimize(cfg)

            val assign = optimized.entry as Node.Assign
            val result = assign.value as Expr.Const
            assertEquals(expected, result.value, "Operator $op should fold correctly")
        }
    }
}
