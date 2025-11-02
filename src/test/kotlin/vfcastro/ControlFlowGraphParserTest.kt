package vfcastro

import vfcastro.data.Expr
import vfcastro.data.Node
import vfcastro.data.Statement
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs

/**
 * Tests for the Control Flow Graph Parser.
 * Ensures that AST statements are correctly converted to CFG nodes.
 */
class ControlFlowGraphParserTest {

    private val parser = ControlFlowGraphParser()

    @Test
    fun `test simple assignment`() {
        // x = 5
        val ast = Statement.Assign(
            variable = Expr.Var("x"),
            value = Expr.Const(5)
        )

        val cfg = parser.parse(ast)

        // Should create: Assign -> Quit
        assertIs<Node.Assign>(cfg.entry)
        val assign = cfg.entry
        assertEquals("x", assign.variable.name)
        assertIs<Expr.Const>(assign.value)
        assertEquals(5, assign.value.value)
        assertIs<Node.Quit>(assign.next)
    }

    @Test
    fun `test simple return`() {
        // return 42
        val ast = Statement.Return(Expr.Const(42))

        val cfg = parser.parse(ast)

        assertIs<Node.Return>(cfg.entry)
        val returnNode = cfg.entry
        assertIs<Expr.Const>(returnNode.result)
        assertEquals(42, returnNode.result.value)
    }

    @Test
    fun `test block with multiple assignments`() {
        // x = 1
        // y = 2
        // z = 3
        val ast = Statement.Block(
            Statement.Assign(Expr.Var("x"), Expr.Const(1)),
            Statement.Assign(Expr.Var("y"), Expr.Const(2)),
            Statement.Assign(Expr.Var("z"), Expr.Const(3))
        )

        val cfg = parser.parse(ast)

        // Should create: x=1 -> y=2 -> z=3 -> Quit
        assertIs<Node.Assign>(cfg.entry)
        val x = cfg.entry
        assertEquals("x", x.variable.name)

        assertIs<Node.Assign>(x.next)
        val y = x.next
        assertEquals("y", y.variable.name)

        assertIs<Node.Assign>(y.next)
        val z = y.next
        assertEquals("z", z.variable.name)

        assertIs<Node.Quit>(z.next)
    }

    @Test
    fun `test if statement with both branches`() {
        // if (a) {
        //     x = 1
        // } else {
        //     x = 2
        // }
        val ast = Statement.If(
            cond = Expr.Var("a"),
            thenStatement = Statement.Assign(Expr.Var("x"), Expr.Const(1)),
            elseStatement = Statement.Assign(Expr.Var("x"), Expr.Const(2))
        )

        val cfg = parser.parse(ast)

        assertIs<Node.Condition>(cfg.entry)
        val condition = cfg.entry
        assertIs<Expr.Var>(condition.cond)
        assertEquals("a", condition.cond.name)

        // True branch: x = 1
        assertIs<Node.Assign>(condition.nextIfTrue)
        val trueAssign = condition.nextIfTrue
        assertEquals("x", trueAssign.variable.name)
        assertEquals(1, (trueAssign.value as Expr.Const).value)

        // False branch: x = 2
        assertIs<Node.Assign>(condition.nextIfFalse)
        val falseAssign = condition.nextIfFalse
        assertEquals("x", falseAssign.variable.name)
        assertEquals(2, (falseAssign.value as Expr.Const).value)

        // Both branches should merge to Quit
        assertIs<Node.Quit>(trueAssign.next)
        assertIs<Node.Quit>(falseAssign.next)
    }

    @Test
    fun `test if statement without else branch`() {
        // if (a) {
        //     x = 1
        // }
        val ast = Statement.If(
            cond = Expr.Var("a"),
            thenStatement = Statement.Assign(Expr.Var("x"), Expr.Const(1)),
            elseStatement = null
        )

        val cfg = parser.parse(ast)

        assertIs<Node.Condition>(cfg.entry)
        val condition = cfg.entry

        // True branch has assignment
        assertIs<Node.Assign>(condition.nextIfTrue)

        // False branch goes directly to Quit
        assertIs<Node.Quit>(condition.nextIfFalse)
    }

    @Test
    fun `test while loop creates cycle`() {
        // while (x < 10) {
        //     x = x + 1
        // }
        val ast = Statement.While(
            cond = Expr.Lt(Expr.Var("x"), Expr.Const(10)),
            body = Statement.Assign(
                Expr.Var("x"),
                Expr.Plus(Expr.Var("x"), Expr.Const(1))
            )
        )

        val cfg = parser.parse(ast)

        assertIs<Node.While>(cfg.entry)
        val whileNode = cfg.entry

        // Check condition
        assertIs<Expr.Lt>(whileNode.cond)

        // True branch should be the body
        assertIs<Node.Assign>(whileNode.nextIfTrue)
        val body = whileNode.nextIfTrue as Node.Assign

        // Body should loop back to the while node (cycle!)
        assertEquals(whileNode, body.next, "While body should loop back to while node")

        // False branch exits the loop
        assertIs<Node.Quit>(whileNode.next)
    }

    @Test
    fun `test complex example from assignment description`() {
        // x = 0
        // if (a) {
        //     y = 5
        // } else {
        //     y = 1
        // }
        // return x * 2 + y
        val ast = Statement.Block(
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

        val cfg = parser.parse(ast)

        // First node should be x = 0
        assertIs<Node.Assign>(cfg.entry)
        val xAssign = cfg.entry
        assertEquals("x", xAssign.variable.name)

        // Next should be the if condition
        assertIs<Node.Condition>(xAssign.next)
        val condition = xAssign.next

        // Both branches assign to y
        assertIs<Node.Assign>(condition.nextIfTrue)
        assertIs<Node.Assign>(condition.nextIfFalse)

        val yTrue = condition.nextIfTrue
        val yFalse = condition.nextIfFalse

        assertEquals("y", yTrue.variable.name)
        assertEquals("y", yFalse.variable.name)

        // Both branches should converge to the return statement
        assertIs<Node.Return>(yTrue.next)
        assertIs<Node.Return>(yFalse.next)

        // Both returns should be the same node (merged)
        assertEquals(yTrue.next, yFalse.next, "Both branches should converge to same return node")
    }

    @Test
    fun `test nested if statements`() {
        // if (a) {
        //     if (b) {
        //         x = 1
        //     }
        // }
        val ast = Statement.If(
            cond = Expr.Var("a"),
            thenStatement = Statement.If(
                cond = Expr.Var("b"),
                thenStatement = Statement.Assign(Expr.Var("x"), Expr.Const(1))
            )
        )

        val cfg = parser.parse(ast)

        assertIs<Node.Condition>(cfg.entry)
        val outerIf = cfg.entry

        // Inner if should be in the true branch
        assertIs<Node.Condition>(outerIf.nextIfTrue)
        val innerIf = outerIf.nextIfTrue

        // Innermost assignment
        assertIs<Node.Assign>(innerIf.nextIfTrue)
    }

    @Test
    fun `test while loop with block body`() {
        // while (x < 10) {
        //     y = y + 1
        //     x = x + 1
        // }
        val ast = Statement.While(
            cond = Expr.Lt(Expr.Var("x"), Expr.Const(10)),
            body = Statement.Block(
                Statement.Assign(Expr.Var("y"), Expr.Plus(Expr.Var("y"), Expr.Const(1))),
                Statement.Assign(Expr.Var("x"), Expr.Plus(Expr.Var("x"), Expr.Const(1)))
            )
        )

        val cfg = parser.parse(ast)

        assertIs<Node.While>(cfg.entry)
        val whileNode = cfg.entry

        // Body should be first assignment
        assertIs<Node.Assign>(whileNode.nextIfTrue)
        val firstAssign = whileNode.nextIfTrue as Node.Assign
        assertEquals("y", firstAssign.variable.name)

        // Second assignment follows
        assertIs<Node.Assign>(firstAssign.next)
        val secondAssign = firstAssign.next
        assertEquals("x", secondAssign.variable.name)

        // Second assignment loops back to while
        assertEquals(whileNode, secondAssign.next)
    }

    @Test
    fun `test empty block`() {
        val ast = Statement.Block()

        val cfg = parser.parse(ast)

        // Empty block should just be Quit
        assertIs<Node.Quit>(cfg.entry)
    }
}
