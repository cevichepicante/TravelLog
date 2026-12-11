package com.travellog.shared

import androidx.compose.ui.window.ComposeUIViewController
import com.travellog.core.network.NetworkConfig
import org.koin.core.context.startKoin
import platform.UIKit.UIViewController

/** iOS 진입점. Swift에서 `MainViewControllerKt.MainViewController(...)`로 호출한다. */
fun MainViewController(baseUrl: String, kakaoRestApiKey: String, enableLogging: Boolean): UIViewController {
    startKoin { modules(appModules(NetworkConfig(baseUrl, kakaoRestApiKey, enableLogging))) }
    return ComposeUIViewController { App() }
}
