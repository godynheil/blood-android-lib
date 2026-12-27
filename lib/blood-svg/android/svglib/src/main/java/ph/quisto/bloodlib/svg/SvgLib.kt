package ph.quisto.bloodlib.svg

import ph.quisto.bloodlib.core.BloodCore

/**
 * Kotlin facade over the Blood SVG library (libsvg.so).
 *
 * This is the only class in the SDK that knows about JNI. Consumers call
 * the methods below and never declare `external fun` or
 * `System.loadLibrary` themselves.
 *
 * The native side is `svg.blood` in this directory's parent, backed by
 * upstream `pkg/svg` (`svg.render`, `svg.probe_svg_viewport`) and
 * `pkg/xml` (`xml.Scanner`). A `ByteArray` arrives as a `jbyteArray`
 * handle, so the exports unmarshal it through a local JNI vtable
 * service; results that are strings come back as `jstring` handles,
 * which the JVM converts to Kotlin `String` automatically.
 *
 * Parse first, render second: upstream has no strict validate entry
 * point, so the native side gates every call on a `pkg/xml` scan that
 * requires the first element to be `<svg>`. `describe`, `countElements`
 * and `isValid` report only what that scan plus `probe_svg_viewport`
 * prove; `renderPixels` renders only documents that pass the same gate.
 *
 * Bad input returns `null` from the string/byte methods and `-1` from
 * the numeric ones. It never traps.
 */
object SvgLib {

    init {
        BloodCore.loadNative("svg")
    }

    /**
     * Describes [input] as `width=W height=H elements=N attrs=A
     * max_depth=D`, with dimensions from `probe_svg_viewport` at the
     * document's intrinsic size. Returns `null` when the input is not
     * a well-formed SVG document.
     */
    @JvmStatic
    external fun describe(input: ByteArray): String?

    /**
     * Counts the elements in [input], or `-1` when the input is not a
     * well-formed SVG document.
     */
    @JvmStatic
    external fun countElements(input: ByteArray): Long

    /**
     * `true` when [input] is well-formed XML whose first element is
     * `<svg>`, `false` otherwise. This is the parse gate every other
     * method uses.
     */
    @JvmStatic
    external fun isValidBytes(input: ByteArray): Long

    /**
     * Renders [input] to a 256x256 straight RGBA8 buffer (4 bytes per
     * pixel, top-to-bottom, left-to-right), or `null` when the input
     * fails the parse gate. Rendering is capped to this fixed size;
     * visual fidelity beyond a device-verified red-rect fill is not
     * claimed.
     */
    @JvmStatic
    external fun renderPixels(input: ByteArray): ByteArray?

    /** Convenience: describe a Kotlin string. */
    @JvmStatic
    fun describeText(input: String): String? = describe(input.toByteArray(Charsets.UTF_8))

    /** Convenience: count elements in a Kotlin string. */
    @JvmStatic
    fun countElementsText(input: String): Long =
        countElements(input.toByteArray(Charsets.UTF_8))

    /** Convenience: parse-check a Kotlin string. */
    @JvmStatic
    fun isValid(input: String): Boolean =
        isValidBytes(input.toByteArray(Charsets.UTF_8)) == 1L

    /** Convenience: render a Kotlin string to 256x256 RGBA8. */
    @JvmStatic
    fun renderPixelsText(input: String): ByteArray? =
        renderPixels(input.toByteArray(Charsets.UTF_8))
}
