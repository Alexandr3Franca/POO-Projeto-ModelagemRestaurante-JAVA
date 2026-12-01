package ui;

/**
 * Ponto de entrada para rodar a tela pela IDE (botão Run do VS Code).
 * Evita o erro "JavaFX runtime components are missing", que acontece quando
 * a classe main estende Application.
 */
public class Launcher {
    public static void main(String[] args) {
        AppFX.main(args);
    }
}