// SPDX-FileCopyrightText: 2024-2026 Eclipse 2 contributors
// SPDX-FileCopyrightText: 2026 eclipse2-reseam contributors
// SPDX-License-Identifier: AGPL-3.0-or-later

@file:JvmName("Shim")

package app.reseam.instagram.shim

import android.util.Log
import app.reseam.runtime.Export

private const val TAG = "Eclipse2"

/**
 * Reflection facade mirroring the Xposed helpers Eclipse-2 uses, so ported hook bodies keep the
 * same call shape. Everything here runs inside Instagram.
 *
 * The patch DSL calls these through the generated `app.reseam.instagram.shim.bindings.Shim`.
 */

@Export
fun classOf(target: Any?): Class<*>? =
    when (target) {
        null -> null
        is Class<*> -> target
        else -> target.javaClass
    }

@Export
fun classNameOf(target: Any?): String? = classOf(target)?.name

@Export
fun findClass(name: String): Class<*>? {
    val loaders =
        sequenceOf(
            Thread.currentThread().contextClassLoader,
            ClassLoader.getSystemClassLoader(),
        )
    for (loader in loaders) {
        if (loader == null) continue
        try {
            return Class.forName(name, false, loader)
        } catch (_: Throwable) {
            // Try the next loader.
        }
    }
    return null
}

@Export
fun getField(target: Any?, name: String): Any? {
    val field = findField(target, name) ?: return null
    return try {
        field.get(if (target is Class<*>) null else target)
    } catch (t: Throwable) {
        Log.w(TAG, "getField($name) failed", t)
        null
    }
}

@Export
fun setField(target: Any?, name: String, value: Any?): Boolean {
    val field = findField(target, name) ?: return false
    return try {
        field.set(if (target is Class<*>) null else target, value)
        true
    } catch (t: Throwable) {
        Log.w(TAG, "setField($name) failed", t)
        false
    }
}

@Export
fun getIntField(target: Any?, name: String): Int = (getField(target, name) as? Number)?.toInt() ?: 0

@Export
fun getLongField(target: Any?, name: String): Long = (getField(target, name) as? Number)?.toLong() ?: 0L

@Export
fun getBooleanField(target: Any?, name: String): Boolean = getField(target, name) as? Boolean ?: false

@Export
fun setIntField(target: Any?, name: String, value: Int): Boolean = setField(target, name, value)

@Export
fun setBooleanField(target: Any?, name: String, value: Boolean): Boolean = setField(target, name, value)

@Export
fun call0(target: Any?, name: String): Any? = call(target, name, emptyArray())

@Export
fun call1(target: Any?, name: String, a: Any?): Any? = call(target, name, arrayOf(a))

@Export
fun call2(target: Any?, name: String, a: Any?, b: Any?): Any? = call(target, name, arrayOf(a, b))

@Export
fun call3(target: Any?, name: String, a: Any?, b: Any?, c: Any?): Any? = call(target, name, arrayOf(a, b, c))

@Export
fun callStatic0(className: String, name: String): Any? = callStatic(className, name, emptyArray())

@Export
fun callStatic1(className: String, name: String, a: Any?): Any? = callStatic(className, name, arrayOf(a))

@Export
fun callStatic2(className: String, name: String, a: Any?, b: Any?): Any? =
    callStatic(className, name, arrayOf(a, b))

@Export
fun callStatic3(className: String, name: String, a: Any?, b: Any?, c: Any?): Any? =
    callStatic(className, name, arrayOf(a, b, c))

/** True when the current stack contains a frame with one of [names]. */
@Export
fun calledFrom(vararg names: String): Boolean {
    val wanted = names.toSet()
    return Thread.currentThread().stackTrace.any { it.methodName in wanted }
}

@Export
fun calledFromDoubleTap(): Boolean = calledFrom("onDoubleTap", "onDoubleTapEvent")

@Export
fun log(message: String) {
    Log.i(TAG, message)
}

private fun call(target: Any?, name: String, args: Array<Any?>): Any? {
    val owner = classOf(target) ?: return null
    val method = findMethod(owner, name, args, static = target is Class<*>) ?: return null
    return try {
        method.isAccessible = true
        method.invoke(if (target is Class<*>) null else target, *args)
    } catch (t: Throwable) {
        Log.w(TAG, "call($owner.$name) failed", t)
        null
    }
}

private fun callStatic(className: String, name: String, args: Array<Any?>): Any? {
    val owner = findClass(className) ?: return null
    val method = findMethod(owner, name, args, static = true) ?: return null
    return try {
        method.isAccessible = true
        method.invoke(null, *args)
    } catch (t: Throwable) {
        Log.w(TAG, "callStatic($className.$name) failed", t)
        null
    }
}

private fun findField(target: Any?, name: String): java.lang.reflect.Field? {
    var type = classOf(target) ?: return null
    while (true) {
        try {
            return type.getDeclaredField(name).apply { isAccessible = true }
        } catch (_: NoSuchFieldException) {
            type = type.superclass ?: return null
        }
    }
}

private fun findMethod(
    owner: Class<*>,
    name: String,
    args: Array<Any?>,
    static: Boolean,
): java.lang.reflect.Method? {
    var type: Class<*>? = owner
    while (type != null) {
        val candidates =
            type.declaredMethods.filter { method ->
                method.name == name &&
                    method.parameterCount == args.size &&
                    java.lang.reflect.Modifier.isStatic(method.modifiers) == static
            }
        val exact = candidates.firstOrNull { method -> matches(method.parameterTypes, args) }
        if (exact != null) return exact
        type = type.superclass
    }
    // Interfaces and inherited defaults.
    return owner.methods.firstOrNull { method ->
        method.name == name &&
            method.parameterCount == args.size &&
            java.lang.reflect.Modifier.isStatic(method.modifiers) == static &&
            matches(method.parameterTypes, args)
    }
}

private fun matches(types: Array<Class<*>>, args: Array<Any?>): Boolean {
    if (types.size != args.size) return false
    for (i in types.indices) {
        val arg = args[i]
        if (arg == null) {
            if (types[i].isPrimitive) return false
        } else if (!boxed(types[i]).isAssignableFrom(arg.javaClass)) {
            return false
        }
    }
    return true
}

private fun boxed(type: Class<*>): Class<*> =
    when (type) {
        java.lang.Boolean.TYPE -> java.lang.Boolean::class.java
        java.lang.Byte.TYPE -> java.lang.Byte::class.java
        java.lang.Character.TYPE -> java.lang.Character::class.java
        java.lang.Short.TYPE -> java.lang.Short::class.java
        java.lang.Integer.TYPE -> java.lang.Integer::class.java
        java.lang.Long.TYPE -> java.lang.Long::class.java
        java.lang.Float.TYPE -> java.lang.Float::class.java
        java.lang.Double.TYPE -> java.lang.Double::class.java
        else -> type
    }

/** The app's own `kotlin.Unit.INSTANCE`, for composable lambdas that must return it. */
@Export
fun kotlinUnit(): Any? = findClass("kotlin.Unit")?.getField("INSTANCE")?.get(null)
