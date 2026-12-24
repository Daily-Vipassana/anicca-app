package com.dalmia.anicca.ui.nav

/** Every screen's address. One screen package per route under `ui/`. */
object Routes {
    const val WELCOME = "welcome"

    /** Choosing the app's language, for someone signed in who has none saved. */
    const val LANGUAGE = "language"
    const val HOME = "home"
    const val SIT = "sit"
    const val PLAYER = "player"
    const val PROGRESS = "progress"
    const val CALENDAR = "calendar"
    const val ADD = "add"
    const val EDIT = "edit/{id}"
    const val PROFILE = "profile"
    const val SITTING = "sitting/{id}?petals={petals}"
    const val SHARE = "share/{id}"

    /** Naming a timed sitting and writing how it went, right after it is saved. */
    const val NOTE = "note/{id}"

    fun sitting(
        id: String,
        petals: Boolean,
    ) = "sitting/$id?petals=$petals"

    fun share(id: String) = "share/$id"

    fun edit(id: String) = "edit/$id"

    fun note(id: String) = "note/$id"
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

    /** One sitting's screen. Petals fall only right after it is saved, not when opened from Home. */
    fun sitting(
        id: String,
        petals: Boolean = true,
    )

    fun share(id: String)

    /** Name a just-saved timed sitting and write how it went, in place of the player. */
    fun note(id: String)
}
