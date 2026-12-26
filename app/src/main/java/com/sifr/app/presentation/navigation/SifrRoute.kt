package com.sifr.app.presentation.navigation

sealed class SifrRoute(val route: String) {
    data object Splash : SifrRoute("splash")
    data object Dashboard : SifrRoute("dashboard")
    data object AddRecord : SifrRoute("add_record")
    data object EditRecord : SifrRoute("edit_record/{recordId}") {
        fun createRoute(recordId: String): String = "edit_record/$recordId"
    }
    data object Pairing : SifrRoute("pairing")
    data object Synchronization : SifrRoute("synchronization")
    data object Backup : SifrRoute("backup")
    data object Settings : SifrRoute("settings")
}
