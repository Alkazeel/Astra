package pt.weightwatcher.app

import org.junit.Assert.assertEquals
import org.junit.Test
import pt.weightwatcher.app.data.fmtUpTo
import pt.weightwatcher.app.data.kg
import pt.weightwatcher.app.data.signedKg
import pt.weightwatcher.app.data.toDecimal

class FormatTest {
    @Test fun weightKeepsTwoDecimals() {
        assertEquals("82,35", 82.35.kg())
        assertEquals("82,4", 82.4.kg())
        assertEquals("82,0", 82.0.kg())
        assertEquals("82,35", "82,35".toDecimal()!!.kg())
        assertEquals("82,35", "82.35".toDecimal()!!.kg())
    }

    @Test fun signedWeight() {
        assertEquals("+0,05", (82.35 - 82.3).signedKg())
        assertEquals("-1,25", (-1.25).signedKg())
        assertEquals("0,0", 0.001.signedKg())
    }

    @Test fun visceralWithoutDecimals() {
        assertEquals("9", 9.0.fmtUpTo(2, 0))
        assertEquals("9,5", 9.5.fmtUpTo(2, 0))
    }
}
