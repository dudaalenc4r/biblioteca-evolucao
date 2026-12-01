package br.ucsal.biblioteca.dto.book;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;

/** Dados para cadastrar um livro (somente ADMIN). */
public class BookCreateRequest {

    @NotBlank(message = "Informe o código do livro.")
    @Size(max = 35, message = "O código pode ter no máximo 35 caracteres.")
    @Pattern(regexp = "[A-Za-z0-9-]+", message = "Use apenas letras, números e hífen no código.")
    private String code;

    @Size(max = 20, message = "O número de série pode ter no máximo 20 caracteres.")
    private String serialNumber;

    @NotBlank(message = "Informe o título.")
    @Size(max = 150, message = "O título pode ter no máximo 150 caracteres.")
    private String title;

    @NotBlank(message = "Informe o autor.")
    @Size(max = 100, message = "O autor pode ter no máximo 100 caracteres.")
    private String author;

    @NotNull(message = "Informe o custo.")
    @DecimalMin(value = "0.00", message = "O custo não pode ser negativo.")
    @Digits(integer = 8, fraction = 2, message = "Custo inválido (até 2 casas decimais).")
    private BigDecimal cost;

    @NotBlank(message = "Informe a seção.")
    @Size(max = 60, message = "A seção pode ter no máximo 60 caracteres.")
    private String section;

    @NotBlank(message = "Informe a prateleira.")
    @Size(max = 10, message = "A prateleira pode ter no máximo 10 caracteres.")
    private String shelf;

    public String getCode() {
        return code;
    }

    public void setCode(String code) {
        this.code = code;
    }

    public String getSerialNumber() {
        return serialNumber;
    }

    public void setSerialNumber(String serialNumber) {
        this.serialNumber = serialNumber;
    }

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = title;
    }

    public String getAuthor() {
        return author;
    }

    public void setAuthor(String author) {
        this.author = author;
    }

    public BigDecimal getCost() {
        return cost;
    }

    public void setCost(BigDecimal cost) {
        this.cost = cost;
    }

    public String getSection() {
        return section;
    }

    public void setSection(String section) {
        this.section = section;
    }

    public String getShelf() {
        return shelf;
    }

    public void setShelf(String shelf) {
        this.shelf = shelf;
    }
}
