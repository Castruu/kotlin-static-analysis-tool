package vfcastro

import vfcastro.data.ControlFlowGraph
import vfcastro.data.Node
import vfcastro.data.Statement

class ControlFlowGraphParser {

    fun parse(entryStatement: Statement) = ControlFlowGraph(parseStatement(entryStatement, Node.Quit))

    private fun parseStatement(statement: Statement, next: Node): Node {
        return when (statement) {
            is Statement.If -> parseIfStatement(statement, next)
            is Statement.While -> parseWhileStatement(statement, next)
            is Statement.Block -> parseBlockStatement(statement, next)
            is Statement.Assign -> parseAssignStatement(statement, next)
            is Statement.Return -> parseReturnStatement(statement)
        }
    }

    private fun parseIfStatement(ifStatement: Statement.If, next: Node) =
        Node.Condition(
            cond = ifStatement.cond,
            nextIfTrue = parseStatement(ifStatement.thenStatement, next),
            nextIfFalse = if (ifStatement.elseStatement != null)
                parseStatement(ifStatement.elseStatement, next)
            else next
        )

    private fun parseWhileStatement(whileStatement: Statement.While, next: Node): Node {
        val node = Node.While(
            cond = whileStatement.cond,
            nextIfTrue = Node.Quit,
            next = next
        )
        node.nextIfTrue = parseStatement(whileStatement.body, node)
        return node
    }
    private fun parseBlockStatement(blockStatement: Statement.Block, next: Node): Node {
        return blockStatement.stmt.toList().foldRight(next) { statement, nextNode ->
            parseStatement(statement, nextNode)
        }
    }

    private fun parseAssignStatement(assignStatement: Statement.Assign, next: Node): Node {
        return Node.Assign(assignStatement.variable, assignStatement.value, next)
    }

    private fun parseReturnStatement(returnStatement: Statement.Return) = Node.Return(returnStatement.result)

}
