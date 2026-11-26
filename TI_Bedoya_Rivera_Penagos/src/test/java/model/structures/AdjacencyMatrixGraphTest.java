package model.structures;

/** Runs every test of {@link GraphContractTest} on the adjacency-matrix representation. */
class AdjacencyMatrixGraphTest extends GraphContractTest {

    @Override
    protected IGraph<String> newGraph() {
        return new AdjacencyMatrixGraph<>();
    }
}
