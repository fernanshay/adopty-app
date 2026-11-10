// Archivo de build raíz: declara los plugins que usan los módulos (sin aplicarlos aquí).
plugins {
    alias(libs.plugins.android.application) apply false
    alias(libs.plugins.kotlin.compose) apply false
}
