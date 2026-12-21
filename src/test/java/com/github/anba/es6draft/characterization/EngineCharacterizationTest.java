/**
 * Copyright (c) André Bargull
 * Alle Rechte vorbehalten / All Rights Reserved.  Use is subject to license terms.
 *
 * <https://github.com/anba/es6draft>
 */
package com.github.anba.es6draft.characterization;

import static org.hamcrest.Matchers.*;
import static org.junit.Assert.assertThat;

import javax.script.ScriptEngine;
import javax.script.ScriptEngineManager;
import javax.script.ScriptException;

import org.junit.Before;
import org.junit.Test;

/**
 * Characterization tests exercising parser, code generator, interpreter and runtime library
 * through the JSR-223 engine. Results are compared as strings to avoid numeric type dependence.
 */
public final class EngineCharacterizationTest {
    private ScriptEngine engine;

    @Before
    public void setUp() {
        engine = new ScriptEngineManager().getEngineByName("es6draft");
        assertThat(engine, notNullValue());
    }

    private String eval(String script) throws ScriptException {
        return String.valueOf(engine.eval(script));
    }

    @Test
    public void arithmeticAndOperators() throws ScriptException {
        assertThat(eval("String(1 + 2 * 3)"), is("7"));
        assertThat(eval("String(7 % 4) + ',' + (2 ** 3)"), is("3,8"));
        assertThat(eval("String(5 / 2)"), is("2.5"));
        assertThat(eval("String(-5 >> 1) + ',' + (-5 >>> 28) + ',' + (5 << 2)"), is("-3,15,20"));
        assertThat(eval("'' + (1 + '2') + (3 - '1')"), is("122"));
        assertThat(eval("String(typeof null) + typeof void 0 + typeof (() => 1)"),
                is("objectundefinedfunction"));
        // Observed: under the JSR-223 engine the identifier 'undefined' resolves to an object.
        assertThat(eval("typeof undefined"), is("object"));
    }

    @Test
    public void statementsAndControlFlow() throws ScriptException {
        assertThat(eval("var s = 0; for (var i = 0; i < 5; ++i) { if (i == 3) continue; s += i; } String(s)"),
                is("7"));
        assertThat(eval("var r = ''; switch (2) { case 1: r += 'a'; case 2: r += 'b'; case 3: r += 'c'; break; default: r += 'd'; } r"),
                is("bc"));
        assertThat(eval("var o = {a: 1, b: 2}, k = []; for (var p in o) k.push(p); k.join()"), is("a,b"));
        assertThat(eval("var t = 0; for (let v of [1, 2, 3]) t += v; String(t)"), is("6"));
        assertThat(eval("var x = ''; try { throw new TypeError('boom'); } catch (e) { x = e.name + ':' + e.message; } finally { x += '!'; } x"),
                is("TypeError:boom!"));
        assertThat(eval("var n = 0; outer: while (true) { while (true) { n++; break outer; } } String(n)"),
                is("1"));
    }

    @Test
    public void functionsClassesGenerators() throws ScriptException {
        assertThat(eval("function f(a, b = 2, ...rest) { return a + b + rest.length; } String(f(1) + ',' + f(1, 5, 7, 8))"),
                is("3,8"));
        assertThat(eval("class A { constructor(x) { this.x = x; } get dbl() { return this.x * 2; } static s() { return 's'; } }"
                + " class B extends A { dbl2() { return super.dbl + 1; } } var b = new B(4); b.dbl2() + A.s()"),
                is("9s"));
        assertThat(eval("function* g() { yield 1; yield* [2, 3]; return 4; } Array.from(g()).join()"), is("1,2,3"));
        assertThat(eval("var {a, b: [c, d = 9]} = {a: 1, b: [2]}; [a, c, d].join()"), is("1,2,9"));
        assertThat(eval("`x${1 + 1}y`"), is("x2y"));
    }

    @Test
    public void arrayPrototype() throws ScriptException {
        assertThat(eval("[3, 1, 2].sort().join()"), is("1,2,3"));
        assertThat(eval("[1, 2, 3, 4].filter(function(x) { return x % 2 == 0; }).map(function(x) { return x * 10; }).join()"),
                is("20,40"));
        assertThat(eval("String([1, 2, 3].reduce(function(a, b) { return a + b; }))"), is("6"));
        assertThat(eval("var a = [1, 2, 3, 4, 5]; a.splice(1, 2, 'x'); a.join()"), is("1,x,4,5"));
        assertThat(eval("[1, 2, 3].reverse().concat([4]).slice(1).join()"), is("2,1,4"));
        assertThat(eval("String([1, 2, 3].indexOf(2)) + [1, 2, 3].includes(4)"), is("1false"));
        assertThat(eval("[1, [2, [3]]].toString()"), is("1,2,3"));
        assertThat(eval("String([5, 6].findIndex(function(x) { return x == 6; }))"), is("1"));
    }

    @Test
    public void stringPrototype() throws ScriptException {
        assertThat(eval("'Hello'.toUpperCase() + 'Hello'.toLowerCase()"), is("HELLOhello"));
        assertThat(eval("'a-b-c'.split('-').join('+')"), is("a+b+c"));
        assertThat(eval("'abcdef'.substring(1, 3) + 'abcdef'.slice(-2) + 'abcdef'.substr(2, 2)"), is("bcefcd"));
        assertThat(eval("'  x '.trim() + 'ab'.repeat(2) + 'abc'.padStart(5, '*')"), is("xabab**abc"));
        assertThat(eval("String('abc'.charCodeAt(1)) + 'abc'.indexOf('c') + 'abc'.startsWith('ab')"), is("982true"));
        assertThat(eval("'aXbX'.replace('X', '-') + 'aXbX'.replace(/X/g, '_')"), is("a-bXa_b_"));
        assertThat(eval("String('\\u{1F600}'.codePointAt(0))"), is("128512"));
    }

    @Test
    public void regExp() throws ScriptException {
        assertThat(eval("/(\\d+)-(\\d+)/.exec('ab 12-34 cd').slice(0, 3).join('|')"), is("12-34|12|34"));
        assertThat(eval("String(/^a.c$/i.test('AbC'))"), is("true"));
        assertThat(eval("'a1b22c333'.match(/\\d+/g).join()"), is("1,22,333"));
        assertThat(eval("'john smith'.replace(/(\\w+) (\\w+)/, '$2 $1')"), is("smith john"));
        assertThat(eval("var m = /(?:a|b)+?c/.exec('xabac'); m.index + ':' + m[0]"), is("1:abac"));
        assertThat(eval("String(/a{2,3}/.exec('caaaat')[0].length)"), is("3"));
        assertThat(eval("/x/gi.flags + /x/.source + new RegExp('a/b').source"), is("gixa\\/b"));
        assertThat(eval("String(/(?=a)a/.test('a')) + /[^a-c]/.test('b')"), is("truefalse"));
        assertThat(eval("'abc'.search(/c/) + ',' + 'a,b;c'.split(/[,;]/).length"), is("2,3"));
    }

    @Test
    public void objectsAndReflection() throws ScriptException {
        assertThat(eval("Object.keys({b: 1, a: 2, 1: 3}).join()"), is("1,b,a"));
        assertThat(eval("var o = {}; Object.defineProperty(o, 'x', {value: 1}); "
                + "JSON.stringify(Object.getOwnPropertyDescriptor(o, 'x'))"),
                is("{\"value\":1,\"writable\":false,\"enumerable\":false,\"configurable\":false}"));
        assertThat(eval("String(Reflect.ownKeys({z: 1, [Symbol.for('s')]: 2}).length)"), is("2"));
        assertThat(eval("var p = new Proxy({}, {get: function(t, k) { return 'got ' + String(k); }}); p.foo"),
                is("got foo"));
        assertThat(eval("var log = []; var p = new Proxy({}, {has: function(t, k) { log.push(k); return true; }}); "
                + "('q' in p) + log.join()"), is("trueq"));
        assertThat(eval("Object.freeze({a: 1}) === undefined ? 'u' : String(Object.isFrozen(Object.freeze({a: 1})))"),
                is("true"));
        assertThat(eval("Reflect.getPrototypeOf([]) === Array.prototype ? 'y' : 'n'"), is("y"));
        assertThat(eval("JSON.stringify(Reflect.parse ? 1 : 0)"), is("0"));
    }

    @Test
    public void typedArraysAndAtomics() throws ScriptException {
        assertThat(eval("var t = new Uint8Array([1, 2, 300]); t.join()"), is("1,2,44"));
        assertThat(eval("var t = new Int16Array(4); t.fill(7, 1, 3); t.join()"), is("0,7,7,0"));
        assertThat(eval("new Float64Array([3, 1, 2]).sort().join()"), is("1,2,3"));
        assertThat(eval("var t = new Uint8Array([1, 2, 3, 4]); t.subarray(1, 3).join() + t.slice(2).join()"),
                is("2,33,4"));
        assertThat(eval("new Uint8Array([1, 2, 3]).map(function(x) { return x * 2; }).join()"), is("2,4,6"));
        assertThat(eval("var t = new Int32Array(new ArrayBuffer(8)); t.set([5, 6]); t.indexOf(6) + ':' + t.byteLength"),
                is("1:8"));
        assertThat(eval("var ta = new Int32Array(2); try { Atomics.add(ta, 0, 5); 'ok'; } catch (e) { e.name + ':' + e.message; }"),
                is("TypeError:object not shared array buffer"));
    }

    @Test
    public void dateOperationsWithFixedValues() throws ScriptException {
        assertThat(eval("new Date(Date.UTC(2000, 0, 15, 10, 20, 30)).toISOString()"), is("2000-01-15T10:20:30.000Z"));
        assertThat(eval("String(Date.UTC(1970, 0, 1))"), is("0"));
        assertThat(eval("var d = new Date(0); d.setUTCFullYear(2020); d.setUTCMonth(1); d.setUTCDate(29); "
                + "d.getUTCFullYear() + '-' + d.getUTCMonth() + '-' + d.getUTCDate() + '-' + d.getUTCDay()"),
                is("2020-1-29-6"));
        assertThat(eval("String(Date.parse('2000-01-01T00:00:00Z'))"), is("946684800000"));
        assertThat(eval("String(new Date(NaN).getTime())"), is("NaN"));
    }

    @Test
    public void mathAndNumbers() throws ScriptException {
        assertThat(eval("Math.max(1, 5, 3) + ',' + Math.min() + ',' + Math.floor(-1.5)"), is("5,Infinity,-2"));
        assertThat(eval("(255).toString(16) + (0.5).toFixed(2) + parseInt('12px') + Number('0x10')"),
                is("ff0.501216"));
        assertThat(eval("String(0.1 + 0.2)"), is("0.30000000000000004"));
        assertThat(eval("String(Math.trunc(-4.7)) + Math.sign(-3) + Math.hypot(3, 4)"), is("-4-15"));
    }

    @Test
    public void symbolsMapsSetsPromises() throws ScriptException {
        assertThat(eval("var m = new Map([[1, 'a'], [2, 'b']]); m.set(3, 'c'); m.size + [...m.values()].join('')"),
                is("3abc"));
        assertThat(eval("var s = new Set([1, 1, 2]); s.size + ',' + s.has(2)"), is("2,true"));
        assertThat(eval("Symbol('d').toString() + Symbol.iterator.toString()"), is("Symbol(d)Symbol(Symbol.iterator)"));
        assertThat(eval("var r = 'none'; Promise.resolve(5).then(function(v) { r = v; }); r"), is("none"));
        assertThat(eval("var wm = new WeakMap(), k = {}; wm.set(k, 1); String(wm.get(k))"), is("1"));
    }

    @Test
    public void evalAndScoping() throws ScriptException {
        assertThat(eval("var v = 1; (function() { var v = 2; return String(eval('v + 1')); })()"), is("3"));
        assertThat(eval("(function() { 'use strict'; eval('var q = 1'); return typeof q; })()"), is("undefined"));
        assertThat(eval("(function() { eval('var q2 = 1'); return typeof q2; })()"), is("number"));
        assertThat(eval("let z = 10; { let z = 20; } String(z)"), is("10"));
        assertThat(eval("new Function('a', 'b', 'return a * b')(6, 7) + ''"), is("42"));
        assertThat(eval("with ({w: 3}) { String(w + 1) }"), is("4"));
    }

    @Test
    public void parseErrors() {
        String[] bad = { "var 1x;", "function (", "a +* b", "'unterminated", "let let = 1;", "({a:1,,})",
                "class { }", "for (;;", "/(/", "break;" };
        for (String script : bad) {
            try {
                engine.eval(script);
                throw new AssertionError("expected failure for: " + script);
            } catch (ScriptException e) {
                assertThat(e.getMessage(), notNullValue());
            }
        }
    }

    @Test
    public void runtimeErrors() throws ScriptException {
        assertThat(eval("try { undefinedVariable; } catch (e) { e.name; }"), is("ReferenceError"));
        assertThat(eval("try { null.x; } catch (e) { e.name; }"), is("TypeError"));
        assertThat(eval("try { new Array(-1); } catch (e) { e.name; }"), is("RangeError"));
        assertThat(eval("try { decodeURIComponent('%'); } catch (e) { e.name; }"), is("URIError"));
    }

    @Test
    public void modulesViaIntlAndSimd() throws ScriptException {
        assertThat(eval("typeof Intl"), is("object"));
        assertThat(eval("new Intl.NumberFormat('en-US').format(1234.5)"), is("1,234.5"));
        assertThat(eval("Intl.getCanonicalLocales('EN-us')[0]"), is("en-US"));
        assertThat(eval("new Intl.DateTimeFormat('en-US', {timeZone: 'UTC', year: 'numeric', month: 'numeric', day: 'numeric'}).format(new Date(0))"),
                is("1/1/1970"));
    }
}
