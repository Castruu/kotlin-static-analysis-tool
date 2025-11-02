# Extending Kotlin static analysis

This project implements a Control Flow Graph (CFG) builder and optimizer for a simple imperative language represented as an Abstract Syntax Tree (AST)

## Overview

The project transforms AST representations into control flow graphs and applies optimization passes to eliminate dead code and fold constant expressions. This is similar to optimizations performed in real compilers, including the Kotlin compiler.

## Features

### Core Implementation
- **AST to CFG Conversion**: Transforms abstract syntax trees into control flow graphs
- **Control Flow Graph Representation**: Nodes represent statements/conditions, edges represent control flow
- **Support for**:
  - Variable assignments
  - If/else conditionals
  - While loops (with cyclic graph structure)
  - Return statements
  - Block statements
  - Arithmetic and comparison expressions

### Optimizations (Bonus Features)
- **Constant Propagation**: Tracks known variable values throughout the CFG
- **Constant Folding**: Evaluates expressions with constant operands at compile time
- **Dead Code Elimination**: Removes unreachable code branches when conditions are known at compile time
- **Graphviz Visualization**: Generates DOT format output for visualizing CFGs

## Project Structure

```
src/
    main/kotlin/vfcastro/
        data/
            Statement.kt          # AST node definitions (Statement, Block, Assign, If, While, Return)
            Expr.kt               # Expression definitions (Const, Var, binary operations)
            Node.kt               # CFG node definitions (Assign, Condition, While, Return, Quit)
            ControlFlowGraph.kt   # CFG wrapper with structural equality
        ControlFlowGraphParser.kt    # AST -> CFG transformation
        ControlFlowGraphOptimizer.kt # Optimization passes
        ControlFlowGraphVisualizer.kt # Graphviz export
        Main.kt                      # Example usage
    test/kotlin/vfcastro/
        ControlFlowGraphParserTest.kt    # Parser tests
        ControlFlowGraphOptimizerTest.kt # Optimizer tests
        ControlFlowGraphVisualizerTest.kt # Visualizer tests
        ExprTest.kt                      # Expression evaluation tests
```

## Getting Started

### Prerequisites
- JDK 21
- Kotlin 2.2.0
- Gradle (wrapper included)

### Building the Project

```bash
./gradlew build
```

### Running Tests

```bash
./gradlew test
```

### Running the Example

```bash
./gradlew run
```

This runs the example in `Main.kt`, which:
1. Builds an AST for a program that computes the sum of numbers from 0 to 10
2. Converts it to a CFG
3. Applies optimization passes
4. Generates a Graphviz visualization in `cfg.dot`

## Usage Example

### Creating an AST

```kotlin
// Represents:
// x = 0
// if (a) {
//     y = 5
// } else {
//     y = 1
// }
// return x * 2 + y

val program = Statement.Block(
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
```

### Converting to CFG

```kotlin
val parser = ControlFlowGraphParser()
val cfg = parser.parse(program)
```

### Optimizing the CFG

```kotlin
val optimized = ControlFlowGraphOptimizer.optimize(cfg)
```

This will:
- Propagate the constant `x = 0` through the graph
- Fold `x * 2` into `0 * 2 = 0`
- Simplify the return expression to `0 + y` (better simplification rules (e.g. `0 + x = x` definitions could generate only `y`)

### Visualizing with Graphviz

```kotlin
val visualizer = ControlFlowGraphVisualizer(optimized)
val dotCode = visualizer.toGraphviz()
File("cfg.dot").writeText(dotCode)
```

Then render with:
```bash
dot -Tpng cfg.dot -o cfg.png
```

## Implementation Details

### Control Flow Graph Parser

The `ControlFlowGraphParser` class implements a recursive descent approach:

1. **Block statements**: Processes statements in reverse order (easier to identify next node like that) to build the CFG chain
2. **If statements**: Creates a `Condition` node with separate branches for true/false paths
3. **While loops**: Creates a cyclic structure where the loop body points back to the condition node
4. **Assignments**: Creates an `Assign` node pointing to the next statement
5. **Returns**: Creates a terminal `Return` node

### Optimizer Algorithm

The `ControlFlowGraphOptimizer` implements a worklist-based dataflow analysis:

1. **Build predecessor map**: Identifies which nodes flow into each node
2. **Compute states**: Propagates known variable values through the graph
3. **Merge states**: At merge points (after if/while), values are only known if all predecessors agree
4. **Generate optimized graph**: Rebuilds the CFG with:
   - Constants replacing variables where values are known
   - Folded expressions (e.g., `2 + 3` becomes `5`)
   - Eliminated dead branches (e.g., `if (0)` always takes false branch)
5. For more aggressive optimization, you can increase the `optimizationLevel` parameter

#### Special Handling for While loops

- The condition may be statically unknown on first entry but become known after analyzing the loop body
- Forward state analysis considers only non-back-edge predecessors
- Dead code elimination can remove loops that never execute (condition is initially false)

## Testing

The test suite includes:

- **Parser tests**: Verify correct CFG structure for all statement types
- **Optimizer tests**: Validate constant propagation, folding, and dead code elimination
- **Expression tests**: Check arithmetic evaluation correctness
- **Visualizer tests**: Check if the graphviz string is generated correctly 

#### Disclaimer
The test suite was generated using `Claude Code`, it did prove to be very effective and tested a bunch of
edge cases.

## Visualization Example

The generated Graphviz output uses:
- **Diamonds** for conditional nodes (if, while)
- **Boxes** for assignment and return nodes
- **Labeled edges** showing true/false branches
- **Node cycles** for while loops

Sample output:
```dot
digraph CFG {
    n0 -> n1
    n0 [label = "assign -> x = 0", shape=box]
    n1 -> n2 [label="true"]
    n1 -> n3 [label="false"]
    n1 [label = "if -> a", shape=diamond]
    ...
}
```

## Implemented feature

- Core: AST to CFG conversion
- Bonus: Graphviz pretty printer
- Bonus: Comprehensive test suite
- Bonus: While loop support with cycles
- Extra Bonus: Constant propagation analysis
- Extra Bonus: Optimized CFG generation (with extra Dead Code Elimination :D)
- Extra Bonus: Constant folding
- Small extra: added support for Div (/) and Mod (%) operations
- Small extra: added support for Gt (>), GEt (>=), LEt (<=) operations

## Limitations & Future Work

- Expression types are limited to integers (no booleans, strings, etc.)
- No support for functions, scopes, or more complex control flow (break, continue)
- Other optimization techniques could be used -> Loop Invariant Code Motion, Inlining...
- Division by zero is not checked during constant folding -> Causing exception
