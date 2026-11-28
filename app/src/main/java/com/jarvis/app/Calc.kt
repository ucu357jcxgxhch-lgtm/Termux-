package com.jarvis.app

import java.util.Locale

// बोले गए हिसाब को हल करता है। eval नहीं, अपना सुरक्षित parser है।
object Calc {

    // लंबे शब्द पहले रखे हैं, ताकि "जोड़ो" को "जोड़" से पहले पकड़ा जाए
    private val words = listOf(
        "जोड़ना" to "+", "जोड़ो" to "+", "जोड़" to "+", "प्लस" to "+", "plus" to "+",
        "घटाना" to "-", "घटाओ" to "-", "घटा" to "-", "माइनस" to "-", "minus" to "-",
        "गुणा" to "*", "गुना" to "*", "इनटू" to "*", "into" to "*",
        "multiply" to "*", "times" to "*", "×" to "*",
        "divided by" to "/", "divide" to "/", "भाग" to "/", "÷" to "/"
    )

    // हिसाब न हो तो null लौटाता है
    fun answer(cmd: String): String? {
        if (!cmd.any { it.isDigit() }) return null

        var expr = cmd
        for ((word, symbol) in words) {
            expr = expr.replace(word, symbol)
        }

        val clean = expr.filter { it in "0123456789.+-*/()" }
        if (clean.none { it in "+-*/" }) return null

        return try {
            "जवाब है " + format(Parser(clean).eval())
        } catch (e: ArithmeticException) {
            "शून्य से भाग नहीं हो सकता"
        } catch (e: Exception) {
            null
        }
    }

    private fun format(d: Double): String {
        return if (d == Math.floor(d) && Math.abs(d) < 1e15) {
            d.toLong().toString()
        } else {
            String.format(Locale.US, "%.4f", d).trimEnd('0').trimEnd('.')
        }
    }

    private class Parser(private val s: String) {
        private var pos = 0

        fun eval(): Double {
            val v = parseExpr()
            if (pos != s.length) throw IllegalArgumentException("extra")
            return v
        }

        private fun parseExpr(): Double {
            var v = parseTerm()
            while (pos < s.length && (s[pos] == '+' || s[pos] == '-')) {
                val op = s[pos++]
                val r = parseTerm()
                v = if (op == '+') v + r else v - r
            }
            return v
        }

        private fun parseTerm(): Double {
            var v = parseFactor()
            while (pos < s.length && (s[pos] == '*' || s[pos] == '/')) {
                val op = s[pos++]
                val r = parseFactor()
                if (op == '*') {
                    v *= r
                } else {
                    if (r == 0.0) throw ArithmeticException("zero")
                    v /= r
                }
            }
            return v
        }

        private fun parseFactor(): Double {
            if (pos < s.length && s[pos] == '-') {
                pos++
                return -parseFactor()
            }
            if (pos < s.length && s[pos] == '+') {
                pos++
                return parseFactor()
            }
            if (pos < s.length && s[pos] == '(') {
                pos++
                val v = parseExpr()
                if (pos >= s.length || s[pos] != ')') throw IllegalArgumentException("paren")
                pos++
                return v
            }
            val start = pos
            while (pos < s.length && (s[pos].isDigit() || s[pos] == '.')) pos++
            if (start == pos) throw IllegalArgumentException("number")
            return s.substring(start, pos).toDouble()
        }
    }
}
