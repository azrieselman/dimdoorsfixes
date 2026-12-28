package dev.tyty.dimdoorsfixes;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.HashSet;
import org.jgrapht.graph.DefaultDirectedGraph;
import org.jgrapht.graph.DefaultEdge;
import org.junit.jupiter.api.Test;

/** Shows the DimDoors bug behind RiftRegistryMixin, using the jgrapht version DimDoors ships. */
class LiveEdgeViewTest {
    @Test
    void edgeSetsAreEmptyAfterTheVertexIsRemovedUnlessCopied() {
        var graph = new DefaultDirectedGraph<String, DefaultEdge>(DefaultEdge.class);
        graph.addVertex("door");
        graph.addVertex("removed");
        var edge = graph.addEdge("door", "removed");

        var live = graph.incomingEdgesOf("removed");
        var copy = new HashSet<>(live);
        graph.removeVertex("removed");

        assertTrue(live.isEmpty());
        assertEquals(java.util.Set.of(edge), copy);
    }
}
