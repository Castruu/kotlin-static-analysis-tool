package vfcastro

import vfcastro.data.ControlFlowGraph
import vfcastro.data.Expr
import vfcastro.data.Node

data class AnalysisState(
    val knownValues: Map<String, Expr> = emptyMap()
)

class ControlFlowGraphOptimizer {
    companion object {
        fun optimize(cfg: ControlFlowGraph, optimizationLevel: Int = 3): ControlFlowGraph {
            var currentCfg = cfg

            (0 until optimizationLevel).forEach { _ ->
                val optimized = runOptimizationPass(currentCfg)

                if (currentCfg == optimized) {
                    return optimized
                }

                currentCfg = optimized
            }

            return currentCfg
        }

        private fun runOptimizationPass(cfg: ControlFlowGraph): ControlFlowGraph {
            val nodeStates = mutableMapOf<Node, AnalysisState>()
            val predecessors = mutableMapOf<Node, MutableSet<Node>>()

            buildPredecessors(cfg, predecessors)
            generateStates(cfg, nodeStates, predecessors)
            return generateOptimizedGraph(cfg, nodeStates, predecessors)
        }

        private fun generateOptimizedGraph(
            cfg: ControlFlowGraph,
            nodeStates: MutableMap<Node, AnalysisState>,
            predecessors: MutableMap<Node, MutableSet<Node>>
        ): ControlFlowGraph {
            val optimizedNodes = mutableMapOf<Node, Node>()
            val optimizedEntry = optimizeNode(cfg.entry, optimizedNodes, nodeStates, predecessors)
            return ControlFlowGraph(optimizedEntry)
        }

        private fun generateStates(
            cfg: ControlFlowGraph,
            nodeStates: MutableMap<Node, AnalysisState>,
            predecessors: MutableMap<Node, MutableSet<Node>>
        ) {
            val workList = ArrayDeque<Node>()
            workList.add(cfg.entry)

            while (workList.isNotEmpty()) {
                val node = workList.removeFirst()

                val inputState = getInputState(node, nodeStates, predecessors)
                val outputState = computeState(node, inputState)

                if (nodeStates[node] == outputState) continue

                nodeStates[node] = outputState

                workList.addAll(getSuccessorsForNode(node))
            }
        }

        private fun buildPredecessors(
            cfg: ControlFlowGraph,
            predecessors: MutableMap<Node, MutableSet<Node>>
        ) {
            val visited = mutableSetOf<Node>()
            val queue = ArrayDeque<Node>()

            queue.add(cfg.entry)
            visited.add(cfg.entry)

            while (queue.isNotEmpty()) {
                val node = queue.removeFirst()

                for (successor in getSuccessorsForNode(node)) {
                    addPredecessor(node, successor, predecessors)
                    if (successor !in visited) {
                        queue.add(successor)
                        visited.add(successor)
                    }
                }
            }
        }

        private fun optimizeNode(
            node: Node,
            optimizedNodes: MutableMap<Node, Node>,
            nodeStates: MutableMap<Node, AnalysisState>,
            predecessors: MutableMap<Node, MutableSet<Node>>
        ): Node {
            if (node in optimizedNodes) {
                return optimizedNodes[node]!!
            }

            val inputState = getInputState(node, nodeStates, predecessors)

            val optimized = when (node) {
                is Node.Assign -> {
                    val optimizedNext = optimizeNode(node.next, optimizedNodes, nodeStates, predecessors)

                    val optimizedValue = evaluate(node.value, inputState)

                    Node.Assign(node.variable, optimizedValue, optimizedNext)
                }

                is Node.Condition -> {
                    val optimizedCond = evaluate(node.cond, inputState)

                    if (optimizedCond is Expr.Const) {
                        return if (optimizedCond.isTrue())
                            optimizeNode(node.nextIfTrue, optimizedNodes, nodeStates, predecessors)
                        else optimizeNode(node.nextIfFalse, optimizedNodes, nodeStates, predecessors)
                    }

                    val optimizedTrue = optimizeNode(node.nextIfTrue, optimizedNodes, nodeStates, predecessors)
                    val optimizedFalse = optimizeNode(node.nextIfFalse, optimizedNodes, nodeStates, predecessors)

                    Node.Condition(optimizedCond, optimizedTrue, optimizedFalse)
                }

                is Node.While -> {
                    val forwardState = getForwardInputState(node, nodeStates, predecessors)
                    val optimizedCond = evaluate(node.cond, forwardState)

                    if (optimizedCond is Expr.Const && !optimizedCond.isTrue()) {
                        return optimizeNode(node.next, optimizedNodes, nodeStates, predecessors)
                    }

                    val optimizedCondWithInputState = evaluate(node.cond, inputState)
                    val optimizeNext = optimizeNode(node.next, optimizedNodes, nodeStates, predecessors)

                    /* not using optimized cond here because for the code:
                        a = 10
                        b = 20
                        while (a < b) { a++ }

                        the code would compile to

                        a = 10
                        b = 20
                        while(1) { a++ }

                        so, to change the condition after checking for DCE, we do a new simplification of the condition
                        that uses the input states
                     */
                    val optimizedWhile = Node.While(
                        optimizedCondWithInputState,
                        Node.Quit,
                        optimizeNext
                    )

                    optimizedNodes[node] = optimizedWhile

                    val optimizedBody = optimizeNode(node.nextIfTrue, optimizedNodes, nodeStates, predecessors)
                    optimizedWhile.nextIfTrue = optimizedBody

                    optimizedWhile
                }

                is Node.Return -> {
                    val optimizedResult = evaluate(node.result, inputState)
                    Node.Return(optimizedResult)
                }

                is Node.Quit -> Node.Quit
            }

            if (node !is Node.While) {
                optimizedNodes[node] = optimized
            }

            return optimized
        }

        private fun computeState(node: Node, inputState: AnalysisState): AnalysisState {
            val newState = inputState.knownValues.toMutableMap()
            when (node) {
                is Node.Assign -> {
                    newState[node.variable.name] = evaluate(node.value, inputState)
                }

                else -> {}
            }
            return AnalysisState(newState)
        }

        private fun getInputState(
            node: Node,
            nodeStates: MutableMap<Node, AnalysisState>,
            predecessors: MutableMap<Node, MutableSet<Node>>
        ): AnalysisState {
            val predecessorsState = predecessors[node]?.map { nodeStates[it] } ?: emptyList()

            if (predecessorsState.isEmpty()) return AnalysisState()

            if (predecessorsState.size == 1) {
                return predecessorsState.first() ?: AnalysisState()
            }

            return mergeStates(predecessorsState.filterNotNull())
        }

        private fun getForwardInputState(
            whileNode: Node.While,
            nodeStates: MutableMap<Node, AnalysisState>,
            predecessors: MutableMap<Node, MutableSet<Node>>
        ): AnalysisState {
            val loopNodes = getNodesInLoop(whileNode.nextIfTrue)

            val forwardPredecessors = predecessors[whileNode]?.filter { it !in loopNodes } ?: emptyList()
            val forwardStates = forwardPredecessors.mapNotNull { nodeStates[it] }

            if (forwardStates.isEmpty()) return AnalysisState()
            if (forwardStates.size == 1) return forwardStates.first()
            return mergeStates(forwardStates)
        }

        private fun getNodesInLoop(start: Node): Set<Node> {
            val result = mutableSetOf<Node>()
            val queue = ArrayDeque<Node>()
            queue.add(start)

            while (queue.isNotEmpty()) {
                val node = queue.removeFirst()
                if (node in result || node is Node.Quit) continue
                result.add(node)

                for (successor in getSuccessorsForNode(node)) {
                    if (successor !in result && successor !is Node.Quit) {
                        queue.add(successor)
                    }
                }
            }

            return result
        }

        private fun mergeStates(states: List<AnalysisState>): AnalysisState {
            if (states.isEmpty()) return AnalysisState()

            val result = states.first().knownValues.filter { (key, value) ->
                states.all { it.knownValues[key] == value }
            }

            return AnalysisState(result)
        }

        private fun getSuccessorsForNode(node: Node): List<Node> {
            return when (node) {
                is Node.Assign -> listOf(node.next)
                is Node.Condition -> listOf(node.nextIfTrue, node.nextIfFalse)
                is Node.While -> listOf(node.nextIfTrue, node.next)
                is Node.Return, is Node.Quit -> emptyList()
            }
        }

        private fun addPredecessor(
            parent: Node,
            child: Node,
            predecessors: MutableMap<Node, MutableSet<Node>>
        ) {
            predecessors.getOrPut(child) { mutableSetOf() }.add(parent)
        }

        private fun evaluate(expr: Expr, inputState: AnalysisState): Expr {
            return when (expr) {
                is Expr.Const -> {
                    expr
                }

                is Expr.Var -> {
                    inputState.knownValues[expr.name] ?: expr
                }

                is Expr.BinaryExpr -> {
                    val left = evaluate(expr.left, inputState)
                    val right = evaluate(expr.right, inputState)

                    val newExpr = when (expr) {
                        is Expr.Plus -> Expr.Plus(left, right)
                        is Expr.Minus -> Expr.Minus(left, right)
                        is Expr.Mul -> Expr.Mul(left, right)
                        is Expr.Div -> Expr.Div(left, right)
                        is Expr.Mod -> Expr.Mod(left, right)
                        is Expr.Eq -> Expr.Eq(left, right)
                        is Expr.NEq -> Expr.NEq(left, right)
                        is Expr.Lt -> Expr.Lt(left, right)
                        is Expr.Gt -> Expr.Gt(left, right)
                        is Expr.LEt -> Expr.LEt(left, right)
                        is Expr.GEt -> Expr.GEt(left, right)
                    }
                    newExpr.evaluate()
                }
            }
        }
    }
}
