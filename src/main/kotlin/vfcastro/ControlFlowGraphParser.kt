package vfcastro

import vfcastro.data.ControlFlowGraph
import vfcastro.data.Node
import vfcastro.data.Statement

class ControlFlowGraphParser {

    fun parse(entryStatement: Statement) = ControlFlowGraph(parseStatement(entryStatement))

    private fun parseStatement(statement: Statement): Node {
        return when (statement) {
            is Statement.If -> parseIfStatement(statement)
            is Statement.Block -> parseBlockStatement(statement)
            is Statement.Assign -> parseAssignStatement(statement)
            is Statement.Return -> parseReturnStatement(statement)
        }
    }

    private fun parseIfStatement(ifStatement: Statement.If) =
        Node.Condition(
            cond = ifStatement.cond,
            nextIfTrue = parseStatement(ifStatement.thenStatement),
            nextIfFalse = if (ifStatement.elseStatement != null)
                parseStatement(ifStatement.elseStatement)
            else Node.Quit
        )

    private fun parseBlockStatement(blockStatement: Statement.Block): Node {
        for(statement in blockStatement.stmt) {

        }
    }

    private fun parseAssignStatement(assignStatement: Statement.Assign): Node {
        return Node.Quit
    }

    private fun parseReturnStatement(returnStatement: Statement.Return) = Node.Return(returnStatement.result)

}
