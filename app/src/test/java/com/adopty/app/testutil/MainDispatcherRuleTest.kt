package com.adopty.app.testutil

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

/** Ejemplo mínimo de cómo se probarán los ViewModels (patrón que se repite en cada pantalla). */
class MainDispatcherRuleTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private class EjemploViewModel : ViewModel() {
        private val _estado = MutableStateFlow("inicial")
        val estado: StateFlow<String> = _estado
        fun cargar() = viewModelScope.launch { _estado.value = "cargado" }
    }

    @Test
    fun viewModelScopeFuncionaEnTests() {
        val viewModel = EjemploViewModel()
        viewModel.cargar()
        assertEquals("cargado", viewModel.estado.value)
    }
}
