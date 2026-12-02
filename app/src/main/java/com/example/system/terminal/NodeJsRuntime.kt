package com.example.system.terminal

import android.content.Context
import android.os.Handler
import android.os.Looper
import android.webkit.WebView
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit

class NodeJsRuntime(private val context: Context) {

    fun runNode(
        args: List<String>,
        cwd: File,
        envVars: Map<String, String>,
        resolvePath: (String) -> File
    ): ToolOutput {
        if (args.isEmpty()) {
            return ToolOutput(
                listOf(
                    "Node.js v20.15 (DeskDroid V8 / JS Bridge)",
                    "Usage: node -e \"<code>\"  or  node script.js"
                )
            )
        }
        if (args[0] == "-v" || args[0] == "--version") {
            return ToolOutput(listOf("v20.15.0"))
        }

        val code = if (args[0] == "-e" || args[0] == "--eval") {
            args.drop(1).joinToString(" ")
        } else {
            val f = resolvePath(args[0])
            if (!f.exists() || f.isDirectory) {
                return ToolOutput(listOf(AnsiParser.red("node: Error: Cannot find module '${args[0]}'")), 1)
            }
            f.readText()
        }

        if (!android.os.Build.FINGERPRINT.equals("robolectric", ignoreCase = true)) {
            val v8Result = runViaAndroidWebView(code, cwd, envVars, args)
            if (v8Result != null) return v8Result
        }

        // Fallback pure-Kotlin evaluator for headless JVM/Robolectric tests without Chromium WebView
        return runKotlinJsFallback(code)
    }

    private fun runViaAndroidWebView(
        code: String,
        cwd: File,
        envVars: Map<String, String>,
        args: List<String>
    ): ToolOutput? {
        val envJson = JSONObject(envVars).toString()
        val argvJson = JSONArray(listOf("node") + args).toString()
        val escapedCode = JSONObject.quote(code)
        val wrapperJs = """
            (function() {
                var __logs = [];
                var __err = null;
                var console = {
                    log: function() { __logs.push(Array.prototype.slice.call(arguments).map(function(a){ return typeof a === 'object' ? JSON.stringify(a) : String(a); }).join(' ')); },
                    info: function() { __logs.push(Array.prototype.slice.call(arguments).join(' ')); },
                    warn: function() { __logs.push(Array.prototype.slice.call(arguments).join(' ')); },
                    error: function() { __logs.push(Array.prototype.slice.call(arguments).join(' ')); }
                };
                var process = {
                    version: 'v20.15.0',
                    platform: 'android',
                    arch: 'arm64',
                    argv: $argvJson,
                    env: $envJson,
                    cwd: function() { return ${JSONObject.quote(cwd.absolutePath)}; }
                };
                try {
                    var __fn = new Function('console', 'process', $escapedCode);
                    var __res = __fn(console, process);
                    if (__res !== undefined && __logs.length === 0) {
                        __logs.push(typeof __res === 'object' ? JSON.stringify(__res) : String(__res));
                    }
                } catch (e) {
                    __err = (e && e.stack) ? String(e.message || e) : String(e);
                }
                return JSON.stringify({ logs: __logs, error: __err });
            })();
        """.trimIndent()

        var rawJson: String? = null
        val latch = CountDownLatch(1)
        runCatching {
            Handler(Looper.getMainLooper()).post {
                runCatching {
                    val wv = WebView(context.applicationContext)
                    wv.settings.javaScriptEnabled = true
                    wv.evaluateJavascript(wrapperJs) { result ->
                        rawJson = result
                        runCatching { wv.destroy() }
                        latch.countDown()
                    }
                }.onFailure {
                    latch.countDown()
                }
            }
            latch.await(2500, TimeUnit.MILLISECONDS)
        }
        val returned = rawJson?.takeIf { it != "null" && it.isNotBlank() } ?: return null
        return runCatching {
            val unquoted = JSONTokenerCompat.decodeStringOrRaw(returned)
            val obj = JSONObject(unquoted)
            val logs = obj.optJSONArray("logs")?.let { arr -> List(arr.length()) { arr.optString(it) } }.orEmpty()
            val err = obj.optString("error").takeIf { it.isNotBlank() && it != "null" }
            if (err != null) {
                ToolOutput(logs + AnsiParser.red("Uncaught $err"), 1)
            } else {
                ToolOutput(logs, 0)
            }
        }.getOrNull()
    }

    private fun runKotlinJsFallback(code: String): ToolOutput {
        val out = mutableListOf<String>()
        val vars = linkedMapOf<String, String>()
        val statements = code.replace("\r\n", "\n").split(Regex("[;\\n]")).map { it.trim() }.filter { it.isNotEmpty() }
        statements.forEach { st ->
            when {
                st.startsWith("const ") || st.startsWith("let ") || st.startsWith("var ") -> {
                    val body = st.substringAfter(' ').trim()
                    if (body.contains('=')) {
                        val k = body.substringBefore('=').trim()
                        val v = evalSimpleJsExpr(body.substringAfter('=').trim(), vars)
                        vars[k] = v
                    }
                }
                st.startsWith("console.log(") && st.endsWith(")") -> {
                    val inner = st.removePrefix("console.log(").removeSuffix(")").trim()
                    out.add(evalSimpleJsExpr(inner, vars))
                }
                else -> {
                    val eval = evalSimpleJsExpr(st, vars)
                    if (eval.isNotBlank() && st == statements.last()) out.add(eval)
                }
            }
        }
        return ToolOutput(out)
    }

    private fun evalSimpleJsExpr(expr: String, vars: Map<String, String>): String {
        val t = expr.trim()
        if ((t.startsWith("\"") && t.endsWith("\"")) || (t.startsWith("'") && t.endsWith("'"))) {
            return t.substring(1, t.length - 1)
        }
        if (t.startsWith("`") && t.endsWith("`")) {
            var b = t.substring(1, t.length - 1)
            vars.forEach { (k, v) -> b = b.replace("\${$k}", v) }
            return b
        }
        if (t in vars) return vars[t].orEmpty()
        var sub = t
        vars.forEach { (k, v) -> sub = sub.replace(Regex("\\b$k\\b"), v) }
        return runCatching {
            val r = UserspaceCliTools.evalBasicMath(sub)
            if (r % 1.0 == 0.0) r.toLong().toString() else r.toString()
        }.getOrDefault(sub)
    }

    private object JSONTokenerCompat {
        fun decodeStringOrRaw(raw: String): String {
            val t = raw.trim()
            if (t.startsWith("\"") && t.endsWith("\"")) {
                return org.json.JSONTokener(t).nextValue() as? String ?: t
            }
            return t
        }
    }
}
