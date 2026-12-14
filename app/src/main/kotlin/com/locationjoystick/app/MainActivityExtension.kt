package com.locationjoystick.app

import androidx.activity.ComponentActivity
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import dagger.multibindings.Multibinds

/** A flavor hook on [MainActivity]. Play binds the review prompt; GitHub binds none, so main never references Play-only code. */
interface MainActivityExtension {
    fun attach(activity: ComponentActivity)
}

@Module
@InstallIn(SingletonComponent::class)
abstract class MainActivityExtensionsModule {
    @Multibinds
    abstract fun mainActivityExtensions(): Set<MainActivityExtension>
}
