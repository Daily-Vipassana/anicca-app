package com.dalmia.anicca.ui.nav

/** Every screen's address. One screen package per route under `ui/`. */
object Routes {
    const val WELCOME = "welcome"
    const val HOME = "home"
    const val SIT = "sit"
    const val PLAYER = "player"
    const val PROGRESS = "progress"
    const val CALENDAR = "calendar"
    const val ADD = "add"
    const val EDIT = "edit/{id}"
    const val PROFILE = "profile"
    const val SITTING = "sitting/{id}"
    const val SHARE = "share/{id}"

    fun sitting(id: String) = "sitting/$id"

    fun share(id: String) = "share/$id"

    fun edit(id: String) = "edit/$id"
}

/**
 * How screens move around. Screens call these and never touch the NavController,
 * so screen tests can pass a fake.
 */
interface AppNavigator {
    fun back()

    /** Clears the back stack and shows Home (after sign-in, or Done on a sitting). */
    fun home()

    /** Clears the back stack and shows the welcome screen (after log out). */
    fun welcome()

    fun sit()

    fun player()

    fun progress()

    fun calendar()

    fun add()

    /** The add form, filled in with a saved sitting, to change it. */
    fun edit(id: String)

    fun profile()

    fun sitting(id: String)

    fun share(id: String)
}
