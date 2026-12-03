package com.softcode.irisadam

/**
 * Checks the spoken unlock code word. Speech-to-text often writes Hindi speech in Devanagari
 * ("मैंगो" for "mango"), so both sides are turned into rough Latin letters and compared by sound.
 */
object CodeWord {
    private val dev = mapOf(
        'अ' to "a", 'आ' to "a", 'इ' to "i", 'ई' to "i", 'उ' to "u", 'ऊ' to "u", 'ए' to "e", 'ऐ' to "ai", 'ओ' to "o", 'औ' to "au", 'ऋ' to "ri",
        'ऑ' to "o", 'ॲ' to "e",
        'क' to "k", 'ख' to "kh", 'ग' to "g", 'घ' to "gh", 'ङ' to "n", 'च' to "ch", 'छ' to "chh", 'ज' to "j", 'झ' to "jh", 'ञ' to "n",
        'ट' to "t", 'ठ' to "th", 'ड' to "d", 'ढ' to "dh", 'ण' to "n", 'त' to "t", 'थ' to "th", 'द' to "d", 'ध' to "dh", 'न' to "n",
        'प' to "p", 'फ' to "f", 'ब' to "b", 'भ' to "bh", 'म' to "m", 'य' to "y", 'र' to "r", 'ल' to "l", 'व' to "v",
        'श' to "sh", 'ष' to "sh", 'स' to "s", 'ह' to "h", 'ळ' to "l",
        'ा' to "a", 'ि' to "i", 'ी' to "i", 'ु' to "u", 'ू' to "u", 'े' to "e", 'ै' to "ai", 'ो' to "o", 'ौ' to "au", 'ृ' to "ri",
        'ॉ' to "o", 'ॅ' to "e", 'ं' to "n", 'ँ' to "n", 'ः' to "h", '्' to "", '़' to ""
    )

    /** Rough Latin spelling, words separated by single spaces. */
    fun latin(s: String): String {
        val b = StringBuilder()
        for (ch in s.lowercase()) {
            val m = dev[ch]
            when {
                m != null -> b.append(m)
                ch in 'a'..'z' || ch in '0'..'9' -> b.append(ch)
                else -> b.append(' ')
            }
        }
        return b.toString().split(' ').filter { it.isNotBlank() }.joinToString(" ")
    }

    /** Sound skeleton: first letter plus consonants, similar sounds merged. */
    private fun skel(w: String): String {
        var t = w.replace("ch", "C").replace("ph", "f").replace("ck", "k").replace("x", "ks")
            .replace('w', 'v').replace('z', 'j').replace('q', 'k').replace('c', 'k')
        t = t.replace(Regex("([kgtdbpCsj])h"), "$1")
        if (t.isEmpty()) return ""
        val first = t[0]
        val rest = t.drop(1).filter { it !in "aeiouy" }
        val out = StringBuilder().append(first)
        for (c in rest) if (out.last() != c) out.append(c)
        return out.toString()
    }

    private fun lev(a: String, b: String): Int {
        val d = IntArray(b.length + 1) { it }
        for (i in 1..a.length) {
            var prev = d[0]
            d[0] = i
            for (j in 1..b.length) {
                val tmp = d[j]
                d[j] = minOf(d[j] + 1, d[j - 1] + 1, prev + if (a[i - 1] == b[j - 1]) 0 else 1)
                prev = tmp
            }
        }
        return d[b.length]
    }

    private fun same(heard: String, code: String): Boolean {
        if (heard == code) return true
        if (heard.isEmpty() || heard[0] != code[0] && skel(heard).firstOrNull() != skel(code).firstOrNull()) return false
        val sh = skel(heard)
        val sc = skel(code)
        if (sh == sc && (sc.length >= 3 || lev(heard, code) <= 2)) return true
        return lev(heard, code) <= if (code.length >= 6) 2 else 1
    }

    /** Did [said] contain the code word? */
    fun matches(code: String, said: String): Boolean {
        val c = latin(code)
        if (c.replace(" ", "").length < 3 || said.isBlank()) return false
        val words = latin(said).split(' ').filter { it.isNotBlank() }
        if (words.isEmpty()) return false
        if (words.joinToString("").contains(c.replace(" ", ""))) return true
        return c.split(' ').all { part -> words.any { same(it, part) } }
    }
}
