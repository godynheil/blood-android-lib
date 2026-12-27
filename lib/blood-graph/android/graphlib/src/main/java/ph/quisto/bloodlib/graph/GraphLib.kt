package ph.quisto.bloodlib.graph

import ph.quisto.bloodlib.core.BloodCore

/**
 * Kotlin facade over the Blood graph library (libgraph.so).
 *
 * This is the only class in the SDK that knows about JNI. Consumers call
 * the methods below and never declare `external fun` or
 * `System.loadLibrary` themselves.
 *
 * The native side is `graph.blood` in this directory's parent, backed by
 * upstream `pkg/graph` (`DiGraph`, `dijkstra_u64_to`, `bfs_tree`).
 * Every call is single-shot: the `edges` argument is a UTF-8 edge list,
 * one edge per line as `from,to,weight` (weight optional, default 1),
 * and the native side builds a fresh directed graph, answers one query,
 * and drops it. Node ids are dense `u64` indices; the graph gets
 * `max_id + 1` nodes.
 *
 * A `ByteArray` arrives as a `jbyteArray` handle, so the exports
 * unmarshal it through a local JNI vtable service; string results come
 * back as `jstring` handles, which the JVM converts to Kotlin `String`
 * automatically.
 *
 * Malformed input, invalid ids, and unreachable goals return `-1` from
 * the numeric methods and `null` from [shortestPath]. Calls never trap.
 */
object GraphLib {

    init {
        BloodCore.loadNative("graph")
    }

    /**
     * Weighted shortest-path cost from [start] to [goal] over [edges],
     * or `-1` when the edge list is malformed, an id is invalid, or
     * [goal] is unreachable from [start].
     */
    @JvmStatic
    external fun shortestPathLength(edges: ByteArray, start: Long, goal: Long): Long

    /**
     * Shortest path from [start] to [goal] as a comma-joined node-id
     * string (e.g. `"0,1,2"`), or `null` when the edge list is
     * malformed, an id is invalid, or [goal] is unreachable.
     */
    @JvmStatic
    external fun shortestPath(edges: ByteArray, start: Long, goal: Long): String?

    /**
     * Number of nodes reachable from [start], including [start] itself,
     * or `-1` when the edge list is malformed or [start] is invalid.
     */
    @JvmStatic
    external fun reachableCount(edges: ByteArray, start: Long): Long

    /**
     * BFS depth (edge count) from [start] to [goal], or `-1` when the
     * edge list is malformed, an id is invalid, or [goal] is
     * unreachable.
     */
    @JvmStatic
    external fun bfsDepth(edges: ByteArray, start: Long, goal: Long): Long

    /** Convenience: shortest-path cost from a Kotlin edge-list string. */
    @JvmStatic
    fun shortestPathLengthText(edges: String, start: Long, goal: Long): Long =
        shortestPathLength(edges.toByteArray(Charsets.UTF_8), start, goal)

    /** Convenience: shortest path from a Kotlin edge-list string. */
    @JvmStatic
    fun shortestPathText(edges: String, start: Long, goal: Long): String? =
        shortestPath(edges.toByteArray(Charsets.UTF_8), start, goal)

    /** Convenience: reachable count from a Kotlin edge-list string. */
    @JvmStatic
    fun reachableCountText(edges: String, start: Long): Long =
        reachableCount(edges.toByteArray(Charsets.UTF_8), start)

    /** Convenience: BFS depth from a Kotlin edge-list string. */
    @JvmStatic
    fun bfsDepthText(edges: String, start: Long, goal: Long): Long =
        bfsDepth(edges.toByteArray(Charsets.UTF_8), start, goal)
}
