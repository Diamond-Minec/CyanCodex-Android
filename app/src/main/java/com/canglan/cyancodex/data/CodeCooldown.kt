package com.canglan.cyancodex.data

import android.content.Context
import android.content.SharedPreferences

/**
 * 邮箱验证码发送冷却 (跨页面 / 跨进程持久化)
 *
 * 旧实现把倒计时存在 Compose 的 remember 里: 切页面、屏幕旋转、冷启动、发送失败都会归零,
 * 按钮立刻又能点, 用户只能反复点"发送验证码" -> 撞上服务端限流 -> 一直提示"操作过于频繁"。
 * 这里把"下一次可发送时间戳"落到 SharedPreferences, 按邮箱隔离, 界面永远显示真实剩余秒数。
 */
object CodeCooldown {
    private const val PREFS = "cyancodex_code_cooldown"

    /** 服务端没有回传 retry_after 时的默认冷却秒数 */
    const val DEFAULT_SECONDS = 60

    private fun sp(ctx: Context): SharedPreferences =
        ctx.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    private fun key(email: String) = "until_" + email.trim().lowercase()

    /** 该邮箱还剩多少秒才能再次发送 (0 = 现在可以发) */
    fun remain(ctx: Context, email: String): Int {
        val until = sp(ctx).getLong(key(email), 0L)
        val left = (until - System.currentTimeMillis() + 999L) / 1000L
        return if (left > 0L) left.toInt() else 0
    }

    /** 开始冷却: seconds 秒内该邮箱不可再次发送 */
    fun start(ctx: Context, email: String, seconds: Int) {
        if (seconds <= 0) return
        val until = System.currentTimeMillis() + seconds * 1000L
        sp(ctx).edit().putLong(key(email), until).apply()
    }

    fun clear(ctx: Context, email: String) {
        sp(ctx).edit().remove(key(email)).apply()
    }
}
