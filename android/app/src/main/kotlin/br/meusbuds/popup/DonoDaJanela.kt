package br.meusbuds.popup

import android.view.View
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.LifecycleRegistry
import androidx.lifecycle.setViewTreeLifecycleOwner
import androidx.savedstate.SavedStateRegistryController
import androidx.savedstate.SavedStateRegistryOwner
import androidx.savedstate.setViewTreeSavedStateRegistryOwner

class DonoDaJanela : LifecycleOwner, SavedStateRegistryOwner {
    private val vida = LifecycleRegistry(this)
    private val estado = SavedStateRegistryController.create(this)
    override val lifecycle: Lifecycle get() = vida
    override val savedStateRegistry get() = estado.savedStateRegistry

    fun assume(v: View) {
        estado.performRestore(null)
        v.setViewTreeLifecycleOwner(this)
        v.setViewTreeSavedStateRegistryOwner(this)
        vida.currentState = Lifecycle.State.RESUMED
    }

    fun encerra() {
        vida.currentState = Lifecycle.State.DESTROYED
    }
}
