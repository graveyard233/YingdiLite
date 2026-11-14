package com.graveyard.core.data.local.di

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import com.graveyard.core.data.auth.LoginTrace
import com.graveyard.core.data.local.preferences.DefaultUserSettings
import com.graveyard.core.data.local.preferences.UserSettings
import com.graveyard.core.utils.logging.Logger
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import org.koin.core.qualifier.named
import org.koin.dsl.module
import org.koin.dsl.onClose

/**
 * 本地存储模块。DataStore 实例由平台入口创建后注入（同一文件只允许一个实例）。
 *
 * UserSettings 标记 createdAtStart：Koin 启动即创建并开始后台预热语言缓存，
 * 保证非 suspend 调用方（如网络签名插件）尽早能取到磁盘值。
 * authScope 与这些 Koin 单例共用生命周期，不能随 Activity 的 Compose 组合销毁而取消。
 */
fun localStorageModule(
    dataStore: DataStore<Preferences>,
) = module {
    single { dataStore }
    single<CoroutineScope>(named("authScope")) {
        CoroutineScope(SupervisorJob() + Dispatchers.Default).also {
            Logger.i(LoginTrace.TAG, "event=auth_scope_created owner=koin")
        }
    } onClose { authScope ->
        if (authScope != null) {
            Logger.i(LoginTrace.TAG, "event=auth_scope_disposed reason=koin_definition_closed")
            authScope.cancel()
        }
    }
    single<UserSettings>(createdAtStart = true) {
        // Json 单例由 networkModule 提供（ignoreUnknownKeys，兼容存储字段演进）。
        DefaultUserSettings(
            dataStore = get(),
            json = get(),
            scope = get(named("authScope")),
        )
    }
}
