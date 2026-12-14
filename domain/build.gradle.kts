// Camada Domain: Kotlin/JVM puro. Não pode depender de Android, Room nem Compose —
// o próprio módulo impede (não há essas dependências no classpath).
plugins {
    `java-library`
    // Fakes compartilhados (repositório em memória) para os testes deste módulo e dos ViewModels do app.
    `java-test-fixtures`
    alias(libs.plugins.kotlin.jvm)
}

java {
    toolchain { languageVersion.set(JavaLanguageVersion.of(17)) }
}

dependencies {
    // Flow aparece nas interfaces de repositório, então faz parte da API do módulo.
    api(libs.kotlinx.coroutines.core)

    testImplementation(libs.junit)
    testImplementation(libs.mockk)
    testImplementation(libs.truth)
    testImplementation(libs.kotlinx.coroutines.test)
}

tasks.test {
    useJUnit()
}
