package br.ucsal.biblioteca.entity;

/** Situação do livro (no legado: coluna Status 0/1). */
public enum BookStatus {
    AVAILABLE("Disponível"),
    BORROWED("Emprestado");

    private final String label;

    BookStatus(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }
}
