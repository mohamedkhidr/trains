package com.enr.trains

import androidx.compose.ui.window.ComposeUIViewController
import com.enr.trains.di.initKoin

fun MainViewController() = ComposeUIViewController(
    configure = {
        initKoin()
    },
) {
    App()
}
