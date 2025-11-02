package vfcastro

import vfcastro.data.Expr
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertSame

/**
 * Tests for expression evaluation and constant folding.
 */
class ExprTest {

    @Test
    fun `test arithmetic plus folding`() {
        val expr = Expr.Plus(Expr.Const(5), Expr.Const(3))
        val result = expr.evaluate()

        assertIs<Expr.Const>(result)
        assertEquals(8, result.value)
    }

    @Test
    fun `test arithmetic plus without folding`() {
        val expr = Expr.Plus(Expr.Var("x"), Expr.Const(3))
        val result = expr.evaluate()

        // Should return itself since x is unknown
        assertSame(expr, result)
    }

    @Test
    fun `test arithmetic minus folding`() {
        val expr = Expr.Minus(Expr.Const(10), Expr.Const(3))
        val result = expr.evaluate()

        assertIs<Expr.Const>(result)
        assertEquals(7, result.value)
    }

    @Test
    fun `test arithmetic multiplication folding`() {
        val expr = Expr.Mul(Expr.Const(4), Expr.Const(5))
        val result = expr.evaluate()

        assertIs<Expr.Const>(result)
        assertEquals(20, result.value)
    }

    @Test
    fun `test arithmetic division folding`() {
        val expr = Expr.Div(Expr.Const(20), Expr.Const(4))
        val result = expr.evaluate()

        assertIs<Expr.Const>(result)
        assertEquals(5, result.value)
    }

    @Test
    fun `test equality comparison true`() {
        val expr = Expr.Eq(Expr.Const(5), Expr.Const(5))
        val result = expr.evaluate()

        assertIs<Expr.Const>(result)
        assertEquals(1, result.value) // 1 = true
    }

    @Test
    fun `test equality comparison false`() {
        val expr = Expr.Eq(Expr.Const(5), Expr.Const(3))
        val result = expr.evaluate()

        assertIs<Expr.Const>(result)
        assertEquals(0, result.value) // 0 = false
    }

    @Test
    fun `test not equal comparison true`() {
        val expr = Expr.NEq(Expr.Const(5), Expr.Const(3))
        val result = expr.evaluate()

        assertIs<Expr.Const>(result)
        assertEquals(1, result.value)
    }

    @Test
    fun `test not equal comparison false`() {
        val expr = Expr.NEq(Expr.Const(5), Expr.Const(5))
        val result = expr.evaluate()

        assertIs<Expr.Const>(result)
        assertEquals(0, result.value)
    }

    @Test
    fun `test less than comparison true`() {
        val expr = Expr.Lt(Expr.Const(3), Expr.Const(5))
        val result = expr.evaluate()

        assertIs<Expr.Const>(result)
        assertEquals(1, result.value)
    }

    @Test
    fun `test less than comparison false`() {
        val expr = Expr.Lt(Expr.Const(5), Expr.Const(3))
        val result = expr.evaluate()

        assertIs<Expr.Const>(result)
        assertEquals(0, result.value)
    }

    @Test
    fun `test greater than comparison true`() {
        val expr = Expr.Gt(Expr.Const(5), Expr.Const(3))
        val result = expr.evaluate()

        assertIs<Expr.Const>(result)
        assertEquals(1, result.value)
    }

    @Test
    fun `test greater than comparison false`() {
        val expr = Expr.Gt(Expr.Const(3), Expr.Const(5))
        val result = expr.evaluate()

        assertIs<Expr.Const>(result)
        assertEquals(0, result.value)
    }

    @Test
    fun `test less than or equal comparison true - less`() {
        val expr = Expr.LEt(Expr.Const(3), Expr.Const(5))
        val result = expr.evaluate()

        assertIs<Expr.Const>(result)
        assertEquals(1, result.value)
    }

    @Test
    fun `test less than or equal comparison true - equal`() {
        val expr = Expr.LEt(Expr.Const(5), Expr.Const(5))
        val result = expr.evaluate()

        assertIs<Expr.Const>(result)
        assertEquals(1, result.value)
    }

    @Test
    fun `test less than or equal comparison false`() {
        val expr = Expr.LEt(Expr.Const(7), Expr.Const(5))
        val result = expr.evaluate()

        assertIs<Expr.Const>(result)
        assertEquals(0, result.value)
    }

    @Test
    fun `test greater than or equal comparison true - greater`() {
        val expr = Expr.GEt(Expr.Const(7), Expr.Const(5))
        val result = expr.evaluate()

        assertIs<Expr.Const>(result)
        assertEquals(1, result.value)
    }

    @Test
    fun `test greater than or equal comparison true - equal`() {
        val expr = Expr.GEt(Expr.Const(5), Expr.Const(5))
        val result = expr.evaluate()

        assertIs<Expr.Const>(result)
        assertEquals(1, result.value)
    }

    @Test
    fun `test greater than or equal comparison false`() {
        val expr = Expr.GEt(Expr.Const(3), Expr.Const(5))
        val result = expr.evaluate()

        assertIs<Expr.Const>(result)
        assertEquals(0, result.value)
    }

    @Test
    fun `test const isTrue for non-zero`() {
        val const = Expr.Const(5)
        assertEquals(true, const.isTrue())
    }

    @Test
    fun `test const isTrue for zero`() {
        val const = Expr.Const(0)
        assertEquals(false, const.isTrue())
    }

    @Test
    fun `test const isTrue for negative`() {
        val const = Expr.Const(-1)
        assertEquals(true, const.isTrue())
    }

    @Test
    fun `test nested expression folding`() {
        // (2 + 3) * (5 - 1) = 5 * 4 = 20
        val expr = Expr.Mul(
            Expr.Plus(Expr.Const(2), Expr.Const(3)),
            Expr.Minus(Expr.Const(5), Expr.Const(1))
        )

        val result = expr.evaluate()
        assertIs<Expr.Const>(result)
        assertEquals(20, result.value)
    }

    @Test
    fun `test toString for const`() {
        assertEquals("42", Expr.Const(42).toString())
    }

    @Test
    fun `test toString for var`() {
        assertEquals("x", Expr.Var("x").toString())
    }

    @Test
    fun `test toString for plus`() {
        val expr = Expr.Plus(Expr.Var("x"), Expr.Const(5))
        assertEquals("(x + 5)", expr.toString())
    }

    @Test
    fun `test toString for comparison`() {
        val expr = Expr.Lt(Expr.Var("x"), Expr.Const(10))
        assertEquals("(x < 10)", expr.toString())
    }
}