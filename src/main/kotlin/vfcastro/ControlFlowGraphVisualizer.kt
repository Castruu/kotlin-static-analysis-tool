package vfcastro

import vfcastro.data.ControlFlowGraph
import vfcastro.data.Node
import java.util.LinkedList
import java.util.Queue

class ControlFlowGraphVisualizer(val cfg: ControlFlowGraph) {
    private val visited = mutableSetOf<Node>()
    private val nodeId = mutableMapOf<Node, Int>()
    private val queue: Queue<Node> = LinkedList()
    private val sb = StringBuilder()

    fun toGraphviz(): String {
        sb.clear()
        nodeId[cfg.entry] = 0
        queue.add(cfg.entry)
        visited.add(cfg.entry)


        sb.appendLine("digraph CFG {")

        while(queue.isNotEmpty()) {
            val next = queue.poll()

            val str = when(next) {
                is Node.Assign -> {
                    processChild(next, next.next)
                    "[label = \"assign -> ${next.variable} = ${next.value}\", shape=box]"
                }
                is Node.Return -> {
                    "[label = \"return -> ${next.result}\", shape=box]"
                }
                is Node.Condition -> {
                    processChild(next, next.nextIfTrue, "true")
                    processChild(next, next.nextIfFalse, "false")
                    "[label = \"if -> ${next.cond}\", shape=diamond]"
                }
                is Node.While -> {
                    processChild(next, next.nextIfTrue, "true")
                    processChild(next, next.next, "false")
                    "[label = \"while -> ${next.cond}\", shape=diamond]"
                }
                is Node.Quit -> {
                    "[label = \"quit\", shape=box]"
                }
            }

            sb.appendLine("n${nodeId[next]} $str")
        }

        sb.appendLine("}")
        return sb.toString()
    }

    private fun getOrCreateId(node: Node): Int {
        return nodeId.getOrPut(node) { nodeId.size }
    }

    private fun processChild(parent: Node, child: Node, edgeLabel: String? = null) {
        val childId = getOrCreateId(child)
        val label = if (edgeLabel != null) " [label=\"$edgeLabel\"]" else ""
        sb.appendLine("n${getOrCreateId(parent)} -> n$childId$label")

        if (child !in visited) {
            queue.add(child)
            visited.add(child)
        }
    }

}
