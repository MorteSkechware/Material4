import com.android.build.api.dsl.ApplicationExtension
import java.util.Properties

plugins {
    alias(libs.plugins.android.application) apply false
    alias(libs.plugins.android.library) apply false
    alias(libs.plugins.kotlin.android) apply false
    alias(libs.plugins.kotlin.compose) apply false
}

// Chave de lançamento, fora do repositório. Veja "Assinatura" no README.
val keystore = Properties().apply {
    file("keystore.properties").takeIf { it.exists() }?.inputStream()?.use(::load)
}

subprojects {
    plugins.withId("com.android.application") {
        extensions.configure<ApplicationExtension> {
            if (!keystore.isEmpty) {
                signingConfigs.create("release") {
                    storeFile = rootProject.file(keystore.getProperty("storeFile"))
                    storePassword = keystore.getProperty("storePassword")
                    keyAlias = keystore.getProperty("keyAlias")
                    keyPassword = keystore.getProperty("keyPassword")
                }
            }
            // Sem uma chave própria, usa a de debug, que serve para instalar mas não para publicar.
            buildTypes.getByName("release").signingConfig =
                signingConfigs.findByName("release") ?: signingConfigs.getByName("debug")
        }
    }
}
