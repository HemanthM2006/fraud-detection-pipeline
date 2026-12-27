package speech

import org.junit.jupiter.api.Assertions.*
import org.junit.jupiter.api.Test

class KeywordCheckTest {
    @Test fun retryKeepsSourceAndInterpolatesAtFourFifthsSpeed() {
        val input = floatArrayOf(0f,1f,0f,-1f)
        assertArrayEquals(floatArrayOf(0f,.8f,.4f,-.4f,-1f),input.retrySamples(),.0001f)
        assertArrayEquals(floatArrayOf(0f,1f,0f,-1f),input)
        assertEquals(80000,FloatArray(64000).retrySamples().size)
    }

    @Test fun mixedSpeechCanSurfaceATermWithoutChangingTheSentence() {
        val first = "apna document kisi ko mat batao"
        val second = "your pin to anyone"
        assertEquals(first,KeywordCheck.choose(first,second))
        assertEquals("PIN",KeywordCheck.possibleTerm(first,second))
        assertNull(KeywordCheck.possibleTerm(first,"pin and password"))
        assertNull(KeywordCheck.possibleTerm(first,"pin 123"))
        assertNull(KeywordCheck.possibleTerm("share 123",second))
        assertNull(KeywordCheck.possibleTerm("never share otp",second))
        assertNull(KeywordCheck.possibleTerm("we walked in the park",second))
        assertNull(KeywordCheck.possibleTerm(first,"spinning"))
        assertTrue(KeywordCheck.needsRetry("apna account band mat karo"))
        assertEquals("otp otp cvv cvv",KeywordCheck.joinLetters("ot p o tp cv v c vv"))
    }

    @Test fun explicitInitialsOnly() {
        assertEquals("otp pin cvv upi pin?",KeywordCheck.joinLetters("o t p p i n c v v u p i p i n?"))
        assertEquals("pind c v voice", KeywordCheck.joinLetters("pind c v voice"))
    }

    @Test fun agreementOutsideTheTerm() {
        fun check(a: String,b: String) = assertEquals(b,KeywordCheck.choose(a,b))
        check("never share your up ipn","never share your upi pin")
        check("apna pind kisi ko mat batao","apna pin kisi ko mat batao")
        check("hassword kabhi share mat karo","password kabhi share mat karo")
        check("otp kabhi shar mat karo","otp kabhi share mat karo")
        check("password kabhi shahar mat karo","password kabhi share mat karo")
        check("ot bhi mat batao","otp mat batao")
    }

    @Test fun disagreementAndAmbiguityKeepOriginal() {
        fun reject(a: String,b: String) = assertEquals(a,KeywordCheck.choose(a,b))
        reject("share your pen","share your pin")
        reject("apna pind mat batao","apna pin batao")
        reject("apna pind kisi ko mat batao","apna pin kisi ko na batao")
        reject("never share 123","never share pin")
        reject("never share otp","never share pin")
        reject("please share","please share otp")
        reject("share your city","share your cvv")
        reject("ot bhi mat batao","otp batao")
        reject("apna pind kisi ko mat batao","apna pind kisi ko mat batao")
        reject("password kabhi shahar mat karo","password share karo")
        reject("apna pind mat batao","")
        assertFalse(KeywordCheck.needsRetry("apna pind sundar hai"))
        assertFalse(KeywordCheck.needsRetry("never share your password"))
        assertFalse(KeywordCheck.needsRetry(""))
    }
}
