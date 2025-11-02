package vfcastro.data

data class ControlFlowGraph(val entry: Node) {

    override fun equals(other: Any?): Boolean {
        if(other !is ControlFlowGraph) return false
        return nodesAreEqual(this.entry, other.entry)
    }

    override fun hashCode(): Int {
        return entry.hashCode()
    }

    private fun nodesAreEqual(node1: Node, node2: Node, visited: MutableSet<Pair<Node, Node>> = mutableSetOf()): Boolean {
        val pair = Pair(node1, node2)
        if (pair in visited) return true
        visited.add(pair)

        return when {
            node1::class != node2::class -> false
            node1 is Node.Assign && node2 is Node.Assign -> {
                node1.variable == node2.variable &&
                node1.value == node2.value &&
                nodesAreEqual(node1.next, node2.next, visited)
            }
            node1 is Node.Condition && node2 is Node.Condition -> {
                node1.cond == node2.cond &&
                nodesAreEqual(node1.nextIfTrue, node2.nextIfTrue, visited) &&
                nodesAreEqual(node1.nextIfFalse, node2.nextIfFalse, visited)
            }
            node1 is Node.While && node2 is Node.While -> {
                node1.cond == node2.cond &&
                nodesAreEqual(node1.nextIfTrue, node2.nextIfTrue, visited) &&
                nodesAreEqual(node1.next, node2.next, visited)
            }
            node1 is Node.Return && node2 is Node.Return -> {
                node1.result == node2.result
            }
            node1 is Node.Quit && node2 is Node.Quit -> true
            else -> false
        }
    }
}
