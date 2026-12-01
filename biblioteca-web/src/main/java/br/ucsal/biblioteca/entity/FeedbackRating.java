package br.ucsal.biblioteca.entity;

/** As cinco opções de avaliação do legado (LibraryGUI.java:694). */
public enum FeedbackRating {
    EXCELLENT("Excelente"),
    VERY_GOOD("Muito bom"),
    GOOD("Bom"),
    AVERAGE("Regular"),
    SATISFACTORY("Satisfatório");

    private final String label;

    FeedbackRating(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }
}
