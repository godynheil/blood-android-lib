package ph.quisto.bloodlib.graph.consumer

import android.app.Activity
import android.os.Bundle
import ph.quisto.bloodlib.graph.GraphLib

class MainActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setTheme(R.style.BloodTestTheme)
        // No external fun, no System.loadLibrary, no .so in this module.
        // Weighted edges: 0->1 (3), 1->2 (4), 0->2 (10), 2->3 (2).
        // Dijkstra 0->2 prefers 0,1,2 (cost 7) over the direct edge (10).
        val edges = "0,1,3\n1,2,4\n0,2,10\n2,3,2\n"
        val length = GraphLib.shortestPathLengthText(edges, 0L, 2L)
        val path = GraphLib.shortestPathText(edges, 0L, 2L)
        val reachable = GraphLib.reachableCountText(edges, 0L)
        val depth = GraphLib.bfsDepthText(edges, 0L, 3L)
        // Reverse direction is unreachable: edges are directed.
        val reverse = GraphLib.shortestPathLengthText(edges, 3L, 0L)
        val result = """
            shortest path length: $length
            shortest path: $path
            reachable from 0: $reachable
            bfs depth to 3: $depth
            reverse (unreachable): $reverse
        """.trimIndent()
        BloodTestLayout.show(this, "blood-graph", result)
    }
}
