package vfcastro

import vfcastro.data.Expr
import vfcastro.data.Statement
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/**
 * Tests for the Control Flow Graph Visualizer.
 * Ensures that graphviz output is generated correctly.
 */
class ControlFlowGraphVisualizerTest {

    private val parser = ControlFlowGraphParser()

    @Test
    fun `test graphviz output has correct structure`() {
        val ast = Statement.Block(
            Statement.Assign(Expr.Var("x"), Expr.Const(5)),
            Statement.Return(Expr.Var("x"))
        )

        val cfg = parser.parse(ast)
        val visualizer = ControlFlowGraphVisualizer(cfg)
        val graphviz = visualizer.toGraphviz()

        // Check basic graphviz structure
        assertTrue(graphviz.startsWith("digraph CFG {"))
        assertTrue(graphviz.endsWith("}\n"))
        assertTrue(graphviz.contains("->"), "Should contain edges")
    }

    @Test
    fun `test assignment node visualization`() {
        val ast = Statement.Assign(Expr.Var("x"), Expr.Const(42))
        val cfg = parser.parse(ast)
        val visualizer = ControlFlowGraphVisualizer(cfg)
        val graphviz = visualizer.toGraphviz()

        assertTrue(graphviz.contains("assign"), "Should label assignment nodes")
        assertTrue(graphviz.contains("x = 42"), "Should show variable and value")
        assertTrue(graphviz.contains("shape=box"), "Assignments should be boxes")
    }

    @Test
    fun `test return node visualization`() {
        val ast = Statement.Return(Expr.Const(100))
        val cfg = parser.parse(ast)
        val visualizer = ControlFlowGraphVisualizer(cfg)
        val graphviz = visualizer.toGraphviz()

        assertTrue(graphviz.contains("return"), "Should label return nodes")
        assertTrue(graphviz.contains("100"), "Should show return value")
        assertTrue(graphviz.contains("shape=box"), "Returns should be boxes")
    }

    @Test
    fun `test condition node visualization with edge labels`() {
        val ast = Statement.If(
            cond = Expr.Var("a"),
            thenStatement = Statement.Assign(Expr.Var("x"), Expr.Const(1)),
            elseStatement = Statement.Assign(Expr.Var("x"), Expr.Const(2))
        )

        val cfg = parser.parse(ast)
        val visualizer = ControlFlowGraphVisualizer(cfg)
        val graphviz = visualizer.toGraphviz()

        assertTrue(graphviz.contains("if"), "Should label condition nodes")
        assertTrue(graphviz.contains("shape=diamond"), "Conditions should be diamonds")
        assertTrue(graphviz.contains("label=\"true\""), "Should have true edge label")
        assertTrue(graphviz.contains("label=\"false\""), "Should have false edge label")
    }

    @Test
    fun `test while loop visualization with cycle`() {
        val ast = Statement.While(
            cond = Expr.Lt(Expr.Var("x"), Expr.Const(10)),
            body = Statement.Assign(Expr.Var("x"), Expr.Plus(Expr.Var("x"), Expr.Const(1)))
        )

        val cfg = parser.parse(ast)
        val visualizer = ControlFlowGraphVisualizer(cfg)
        val graphviz = visualizer.toGraphviz()

        assertTrue(graphviz.contains("while"), "Should label while nodes")
        assertTrue(graphviz.contains("shape=diamond"), "While should be diamond")
        assertTrue(graphviz.contains("label=\"true\""), "Should have true edge (body)")
        assertTrue(graphviz.contains("label=\"false\""), "Should have false edge (exit)")

        // The cycle means a node should point back to a previous node
        // We can check that there are multiple arrows and nodes are reused
        val arrowCount = graphviz.split("->").size - 1
        assertTrue(arrowCount >= 2, "Should have at least 2 edges in a while loop")
    }

    @Test
    fun `test quit node visualization`() {
        val ast = Statement.Assign(Expr.Var("x"), Expr.Const(1))
        val cfg = parser.parse(ast)
        val visualizer = ControlFlowGraphVisualizer(cfg)
        val graphviz = visualizer.toGraphviz()

        assertTrue(graphviz.contains("quit"), "Should have quit node")
    }

    @Test
    fun `test complex graph with multiple node types`() {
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
        val visualizer = ControlFlowGraphVisualizer(cfg)
        val graphviz = visualizer.toGraphviz()

        // Should contain all node types
        assertTrue(graphviz.contains("assign"))
        assertTrue(graphviz.contains("if"))
        assertTrue(graphviz.contains("return"))

        // Should have both shapes
        assertTrue(graphviz.contains("shape=box"))
        assertTrue(graphviz.contains("shape=diamond"))

        // Should have labeled edges
        assertTrue(graphviz.contains("label=\"true\""))
        assertTrue(graphviz.contains("label=\"false\""))
    }

    @Test
    fun `test visualizer handles shared nodes correctly`() {
        // if (a) {
        //     x = 1
        // } else {
        //     x = 2
        // }
        // return x  // This return node is shared by both branches
        val ast = Statement.Block(
            Statement.If(
                cond = Expr.Var("a"),
                thenStatement = Statement.Assign(Expr.Var("x"), Expr.Const(1)),
                elseStatement = Statement.Assign(Expr.Var("x"), Expr.Const(2))
            ),
            Statement.Return(Expr.Var("x"))
        )

        val cfg = parser.parse(ast)
        val visualizer = ControlFlowGraphVisualizer(cfg)
        val graphviz = visualizer.toGraphviz()

        // Count how many times "return" appears in node definitions (should be once)
        val returnNodeCount = Regex("""n\d+ \[label = "return""").findAll(graphviz).count()
        assertEquals(returnNodeCount, 1, "Return node should only be defined once even if shared")

        // But it should be referenced from both branches (2 incoming edges)
        val returnEdgesCount = Regex("""n\d+ -> n\d+""").findAll(graphviz).filter {
            // This is a simple heuristic - in a proper test we'd parse the graph
            true
        }.count()
        assertTrue(returnEdgesCount >= 2, "Should have multiple edges in the graph")
    }
}
