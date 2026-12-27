package ph.quisto.bloodlib.lua.consumer

import android.app.Activity
import android.os.Bundle
import ph.quisto.bloodlib.lua.LuaLib

class MainActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setTheme(R.style.BloodTestTheme)
        // No external fun, no System.loadLibrary, no .so in this module.
        val arith = LuaLib.evalNumber("return 2 + 3 * 4")
        val bad = LuaLib.evalNumber("return 1 +")
        val frac = LuaLib.evalNumber("return 7 / 2")
        val str = LuaLib.evalString("return 'hello from lua'")
        val sorted = LuaLib.evalString("local t = {3, 1, 2}; table.sort(t); return table.concat(t, ',')")
        val runOk = LuaLib.runScript("local x = 1; x = x + 1; print(x)")
        val runBad = LuaLib.runScript("error('boom')")
        val result = """
            arith: $arith
            bad input: $bad
            fractional: $frac
            string: $str
            sorted: $sorted
            run ok: $runOk
            run bad: $runBad
        """.trimIndent()
        BloodTestLayout.show(this, "blood-lua", result)
    }
}
