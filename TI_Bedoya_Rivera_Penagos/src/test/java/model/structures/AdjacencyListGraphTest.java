package model.structures;

/** Runs every test of {@link GraphContractTest} on the adjacency-list representation. */
class AdjacencyListGraphTest extends GraphContractTest {

    @Override
    protected IGraph<String> newGraph() {
        return new AdjacencyListGraph<>();
    }
}
