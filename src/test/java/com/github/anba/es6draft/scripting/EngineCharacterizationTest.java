/**
 * Copyright (c) André Bargull
 * Alle Rechte vorbehalten / All Rights Reserved.  Use is subject to license terms.
 *
 * <https://github.com/anba/es6draft>
 */
package com.github.anba.es6draft.scripting;

import static org.hamcrest.Matchers.*;
import static org.junit.Assert.assertThat;
import static org.junit.Assert.fail;

import javax.script.ScriptEngine;
import javax.script.ScriptEngineManager;
import javax.script.ScriptException;

import org.junit.Before;
import org.junit.Test;

/**
 * Characterization tests: evaluate scripts through the JSR-223 engine, which exercises the parser,
 * code generators, realm setup and built-in objects (Array, String, RegExp, Date, Reflect, ...).
 */
public final class EngineCharacterizationTest {
    private ScriptEngine engine;

    @Before
    public void setUp() {
        engine = new ScriptEngineManager().getEngineByName("es6draft");
        assertThat(engine, notNullValue());
    }

    private String str(String script) throws ScriptException {
        Object result = engine.eval(script);
        // numbers are returned as Double; normalise integral values
        if (result instanceof Double && ((Double) result) == Math.rint((Double) result)
                && Math.abs((Double) result) < 1e15) {
            return Long.toString(((Double) result).longValue());
        }
        return String.valueOf(result);
    }

    @Test
    public void arithmeticAndOperators() throws ScriptException {
        assertThat(str("1 + 2 * 3"), is("7"));
        assertThat(str("'a' + 1 + 2"), is("a12"));
        assertThat(str("typeof null"), is("object"));
        assertThat(str("7 % -3"), is("1"));
        assertThat(str("2 ** 10"), is("1024"));
        assertThat(str("(1 << 31) >>> 0"), is("2147483648"));
        assertThat(str("[1,2,3] + ''"), is("1,2,3"));
    }

    @Test
    public void statementsAndControlFlow() throws ScriptException {
        assertThat(str("var s = 0; for (var i = 0; i < 5; ++i) { if (i == 3) continue; s += i; } s"), is("7"));
        assertThat(str("var r = ''; switch (3) { case 1: r += 'a'; case 3: r += 'b'; case 4: r += 'c'; break; default: r += 'd'; } r"), is("bc"));
        assertThat(str("var t = ''; try { throw new TypeError('x'); } catch (e) { t = e.name + e.message; } finally { t += '!'; } t"), is("TypeErrorx!"));
        assertThat(str("var o = {a:1,b:2}, k = ''; for (var p in o) k += p; k"), is("ab"));
        assertThat(str("var n = 0; outer: for (var i = 0; i < 3; i++) for (var j = 0; j < 3; j++) { if (j == 1) continue outer; n++; } n"), is("3"));
    }

    @Test
    public void functionsClassesAndDestructuring() throws ScriptException {
        assertThat(str("function f(a, b = 2, ...c) { return a + b + c.length; } f(1)"), is("3"));
        assertThat(str("var [x, , y = 5, ...z] = [1, 2, undefined, 4, 5]; x + ',' + y + ',' + z"), is("1,null,4,5"));
        assertThat(str("var {a, b: {c}} = {a: 1, b: {c: 2}}; a + c"), is("3"));
        assertThat(str("class A { constructor(x) { this.x = x; } get d() { return this.x * 2; } static s() { return 's'; } }"
                + " class B extends A { get d() { return super.d + 1; } } new B(4).d + A.s()"), is("9s"));
        assertThat(str("var g = (a, b) => a * b; g(3, 4)"), is("12"));
        assertThat(str("function* gen() { yield 1; yield* [2, 3]; } Array.from(gen()).join('-')"), is("1-2-3"));
        assertThat(str("`a${1 + 1}b`"), is("a2b"));
        assertThat(str("var sym = Symbol('q'); sym.toString()"), is("Symbol(q)"));
    }

    @Test
    public void syntaxErrors() {
        for (String bad : new String[] { "var;", "1 +", "function (", "let let = 1;", "({a:1} = 1" }) {
            try {
                engine.eval(bad);
                fail("expected syntax error for: " + bad);
            } catch (ScriptException e) {
                assertThat(e.getMessage(), notNullValue());
            }
        }
    }

    @Test
    public void arrayPrototype() throws ScriptException {
        assertThat(str("[3,1,2].sort().join()"), is("1,2,3"));
        assertThat(str("[10,9,1].sort().join()"), is("1,10,9"));
        assertThat(str("[1,2,3,4].slice(1,3).join()"), is("2,3"));
        assertThat(str("var a = [1,2,3,4,5]; a.splice(1,2,'x'); a.join()"), is("1,x,4,5"));
        assertThat(str("[1,2,3].map(function(v){return v*2;}).join()"), is("2,4,6"));
        assertThat(str("[1,2,3].reduce(function(a,b){return a+b;})"), is("6"));
        assertThat(str("[1,2,3].indexOf(2) + ',' + [1,2,3].includes(4)"), is("1,false"));
        assertThat(str("[[1,[2]],3].concat([4]).toString()"), is("1,2,3,4"));
        assertThat(str("[1,2,3].reverse().join()"), is("3,2,1"));
        assertThat(str("[1,2,3,4].copyWithin(0,2).join()"), is("3,4,3,4"));
        assertThat(str("[1,2,3].fill(0,1).join()"), is("1,0,0"));
        assertThat(str("[1,2,3].find(function(v){return v>1;}) + ',' + [1,2,3].findIndex(function(v){return v>5;})"), is("2,-1"));
        assertThat(str("var a = []; a[5] = 1; a.length"), is("6"));
        assertThat(str("Array.isArray([]) + ',' + Array.of(7).length"), is("true,1"));
    }

    @Test
    public void stringPrototype() throws ScriptException {
        assertThat(str("'abc'.toUpperCase()"), is("ABC"));
        assertThat(str("'a-b-c'.split('-').length"), is("3"));
        assertThat(str("'abc'.padStart(5, '*')"), is("**abc"));
        assertThat(str("'abc'.repeat(2)"), is("abcabc"));
        assertThat(str("'  x '.trim() + '|'"), is("x|"));
        assertThat(str("'hello'.substring(1, 3) + 'hello'.substr(-2) + 'hello'.slice(-3, -1)"), is("elloll"));
        assertThat(str("'abc'.charCodeAt(1) + ',' + 'abc'.codePointAt(2)"), is("98,99"));
        assertThat(str("'abcabc'.lastIndexOf('b') + ',' + 'abc'.startsWith('b', 1) + ',' + 'abc'.endsWith('b', 2)"), is("4,true,true"));
        assertThat(str("String.fromCodePoint(0x1F600).length"), is("2"));
        assertThat(str("'a\\u0301'.normalize('NFC').length"), is("1"));
        assertThat(str("'x'.concat(1, 2)"), is("x12"));
    }

    @Test
    public void regExp() throws ScriptException {
        assertThat(str("/a(b+)c/.exec('xabbcx').join()"), is("abbc,bb"));
        assertThat(str("'aBc'.replace(/b/i, '[$&]')"), is("a[B]c"));
        assertThat(str("'a1b22c'.match(/\\d+/g).join()"), is("1,22"));
        assertThat(str("/(?:a|b)+/.test('abab') + ',' + /^\\d{3}$/.test('12')"), is("true,false"));
        assertThat(str("'a,b;c'.split(/[,;]/).join('|')"), is("a|b|c"));
        assertThat(str("var re = /a/g; re.test('aa'); re.lastIndex"), is("1"));
        assertThat(str("/x/gi.flags + ',' + /x/.source"), is("gi,x"));
        assertThat(str("/(\\w)\\1/.test('aa')"), is("true"));
        assertThat(str("/a(?=b)/.test('ab') + ',' + /a(?!b)/.test('ab')"), is("true,false"));
        assertThat(str("'\\u{1F600}'.match(/./u)[0].length"), is("2"));
        assertThat(str("'abc'.search(/c/)"), is("2"));
    }

    @Test
    public void regExpSyntaxError() {
        try {
            engine.eval("new RegExp('(')");
            fail("expected error");
        } catch (ScriptException e) {
            assertThat(e.getMessage(), containsString("SyntaxError"));
        }
    }

    @Test
    public void dateFixedValues() throws ScriptException {
        assertThat(str("new Date(0).toISOString()"), is("1970-01-01T00:00:00.000Z"));
        assertThat(str("Date.UTC(2000, 1, 29, 12, 30, 15, 500)"), is("951827415500"));
        assertThat(str("new Date(Date.UTC(2016, 11, 31)).getUTCDay()"), is("6"));
        assertThat(str("new Date(NaN).getTime()"), is("NaN"));
        assertThat(str("Date.parse('2000-01-01T00:00:00Z')"), is("946684800000"));
        assertThat(str("var d = new Date(0); d.setUTCFullYear(2001); d.toISOString()"), is("2001-01-01T00:00:00.000Z"));
        assertThat(str("new Date(0).toUTCString()"), is("Thu, 01 Jan 1970 00:00:00 GMT"));
    }

    @Test
    public void typedArraysAndAtomics() throws ScriptException {
        assertThat(str("new Uint8Array([1,2,300]).join()"), is("1,2,44"));
        assertThat(str("new Int8Array([127, 128]).join()"), is("127,-128"));
        assertThat(str("var t = new Float32Array(3); t.fill(1.5); t.join()"), is("1.5,1.5,1.5"));
        assertThat(str("new Uint8Array([3,1,2]).sort().join()"), is("1,2,3"));
        assertThat(str("new Uint8Array([1,2,3,4]).subarray(1,3).join()"), is("2,3"));
        assertThat(str("new Uint16Array(new ArrayBuffer(8)).length"), is("4"));
        assertThat(str("new Uint8Array([1,2,3]).map(function(v){return v*2;}).join()"), is("2,4,6"));
        assertThat(str("var v = new DataView(new ArrayBuffer(4)); v.setInt16(0, 258); v.getUint8(0) + ',' + v.getUint8(1)"), is("1,2"));
        assertThat(str("var i = new Int32Array(new SharedArrayBuffer(8)); Atomics.add(i, 0, 5); Atomics.load(i, 0)"), is("5"));
    }

    @Test
    public void reflectProxyAndObjects() throws ScriptException {
        assertThat(str("Reflect.ownKeys({b:1, a:2, 1:3, 0:4}).join()"), is("0,1,b,a"));
        assertThat(str("Reflect.has({x:1}, 'x') + ',' + Reflect.getPrototypeOf([]) === Array.prototype"), is("false"));
        assertThat(str("var log = []; var p = new Proxy({}, { get: function(t, k) { log.push(k); return 42; } }); p.foo + ',' + log"), is("42,foo"));
        assertThat(str("Object.keys(new Proxy({a:1}, {})).join()"), is("a"));
        assertThat(str("var o = Object.freeze({a:1}); Object.isFrozen(o) + ',' + Reflect.set(o, 'a', 2)"), is("true,false"));
        assertThat(str("Reflect.apply(Math.max, null, [1, 5, 3])"), is("5"));
        assertThat(str("JSON.stringify(Reflect.getOwnPropertyDescriptor({a:1}, 'a'))"),
                is("{\"value\":1,\"writable\":true,\"enumerable\":true,\"configurable\":true}"));
        assertThat(str("Reflect.parse === undefined"), anyOf(is("true"), is("false")));
    }

    @Test
    public void mapSetPromiseSymbolIterators() throws ScriptException {
        assertThat(str("var m = new Map([[1,'a'],[2,'b']]); Array.from(m.keys()).join() + m.size"), is("1,22"));
        assertThat(str("Array.from(new Set([3,1,3,2])).join()"), is("3,1,2"));
        assertThat(str("var r = ''; for (var c of 'ab') r += c; r"), is("ab"));
        assertThat(str("[...'abc'].length"), is("3"));
        assertThat(str("var ws = new WeakMap(); var k = {}; ws.set(k, 1); ws.get(k)"), is("1"));
        assertThat(str("typeof Promise.resolve(1).then"), is("function"));
    }

    @Test
    public void globalFunctionsAndErrors() throws ScriptException {
        assertThat(str("parseInt('0x1f') + ',' + parseFloat('3.5abc') + ',' + isNaN('x')"), is("31,3.5,true"));
        assertThat(str("encodeURIComponent('a b&c')"), is("a%20b%26c"));
        assertThat(str("decodeURIComponent('%41')"), is("A"));
        assertThat(str("escape('a b')"), is("a%20b"));
        assertThat(str("new Function('a', 'b', 'return a - b')(5, 3)"), is("2"));
        assertThat(str("(1.005).toFixed(2) + ',' + (255).toString(16) + ',' + (0.1 + 0.2)"), is("1.00,ff,0.30000000000000004"));
        assertThat(str("Math.hypot(3, 4) + ',' + Math.sign(-3) + ',' + Math.trunc(-1.5) + ',' + Math.clz32(1)"), is("5,-1,-1,31"));
        try {
            engine.eval("undefinedVariable");
            fail("expected ReferenceError");
        } catch (ScriptException e) {
            assertThat(e.getMessage(), containsString("ReferenceError"));
        }
        try {
            engine.eval("null.x");
            fail("expected TypeError");
        } catch (ScriptException e) {
            assertThat(e.getMessage(), containsString("TypeError"));
        }
    }

    @Test
    public void intlFixedLocale() throws ScriptException {
        assertThat(str("typeof Intl"), is("object"));
        assertThat(str("new Intl.NumberFormat('en-US').format(1234567.891)"), is("1,234,567.891"));
        assertThat(str("new Intl.DateTimeFormat('en-US', {timeZone: 'UTC'}).format(new Date(0))"), is("1/1/1970"));
        assertThat(str("Intl.DateTimeFormat('en-US', {timeZone: 'UTC', year: 'numeric', month: 'long'}).format(new Date(0))"),
                is("January 1970"));
        assertThat(str("new Intl.Collator('en').compare('a', 'b')"), is("-1"));
    }

    @Test
    public void modulesAndStrictMode() throws ScriptException {
        assertThat(str("'use strict'; (function() { return this === undefined; })()"), is("false"));
        assertThat(str("(function() { return typeof this; })()"), is("object"));
        try {
            engine.eval("'use strict'; undeclared = 1;");
            fail("expected ReferenceError");
        } catch (ScriptException e) {
            assertThat(e.getMessage(), containsString("ReferenceError"));
        }
    }
}
