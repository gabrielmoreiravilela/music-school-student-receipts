package br.com.recibos;

import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.lang.reflect.Modifier;
import java.nio.charset.StandardCharsets;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

/**
 * Teste de fumaça da base do projeto.
 *
 * <p>Confirma que o JUnit 5 e o Surefire executam testes no módulo e que a
 * classe {@link Main} está acessível e inicia sem falhas.
 */
class MainSmokeTest {

    /** O método {@code main} executa sem exceção e confirma a inicialização. */
    @Test
    void mainDeveIniciarEImprimirOk() {
        final PrintStream originalOut = System.out;
        final ByteArrayOutputStream buffer = new ByteArrayOutputStream();
        System.setOut(new PrintStream(buffer, true, StandardCharsets.UTF_8));
        try {
            Assertions.assertDoesNotThrow(() -> Main.main(new String[0]));
        } finally {
            System.setOut(originalOut);
        }

        final String saida = buffer.toString(StandardCharsets.UTF_8);
        Assertions.assertTrue(saida.contains("OK"), "A saída deve conter OK, mas foi: " + saida);
    }

    /** A classe {@link Main} fica no pacote base e não pode ser instanciada nem estendida. */
    @Test
    void mainDeveEstarNoPacoteBaseEUsarClasseUtilitaria() {
        Assertions.assertEquals("br.com.recibos", Main.class.getPackageName());
        Assertions.assertTrue(Modifier.isFinal(Main.class.getModifiers()), "Main deve ser final");
        Assertions.assertEquals(
                1, Main.class.getDeclaredConstructors().length, "Main deve ter só o construtor privado");
        Assertions.assertTrue(
                Modifier.isPrivate(Main.class.getDeclaredConstructors()[0].getModifiers()),
                "O construtor de Main deve ser privado");
    }
}
