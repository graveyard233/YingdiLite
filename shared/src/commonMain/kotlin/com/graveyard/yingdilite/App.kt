package com.graveyard.yingdilite

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.Composable
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.core.DataStore
import com.graveyard.core.data.di.repositoryModule
import com.graveyard.core.data.local.di.localStorageModule
import com.graveyard.core.data.network.di.networkModule
import com.graveyard.core.designsystem.theme.AppTheme
import com.graveyard.core.designsystem.webview.WebViewPoolProvider
import com.graveyard.core.utils.logging.Logger
import com.graveyard.feature.news.di.newsModule
import com.graveyard.feature.cards.di.cardsModule
import com.graveyard.feature.community.di.communityModule
import com.graveyard.feature.mine.di.mineModule
import com.graveyard.feature.news.viewmodel.CommentDraftStore
import com.graveyard.yingdilite.navigation.AppNavigation
import org.koin.compose.KoinApplication
import org.koin.dsl.koinConfiguration
import org.koin.dsl.module

private val sharedCommentEditorModule = module {
    single { CommentDraftStore() }
}

@Composable
fun App(
    dataStore: DataStore<Preferences>,
    enableNetworkDiagnosticBodies: Boolean = false,
) {
    val darkTheme = isSystemInDarkTheme()

    // 打开 DEBUG 级日志（含网络诊断），release 包保持 INFO 起步。setDebug 幂等，可随重组执行。
    Logger.setDebug(enableNetworkDiagnosticBodies)

    KoinApplication(
        configuration = koinConfiguration {
            modules(
                networkModule(enableNetworkDiagnosticBodies),
                localStorageModule(dataStore),
                repositoryModule,
                sharedCommentEditorModule,
                newsModule,
                cardsModule,
                communityModule,
                mineModule,
            )
        },
    ) {
        AppTheme(darkTheme = darkTheme) {
            WebViewPoolProvider {
                AppNavigation(darkTheme = darkTheme)
            }
        }
    }
}
