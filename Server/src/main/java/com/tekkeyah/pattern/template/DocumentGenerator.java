package com.tekkeyah.pattern.template;

import jakarta.persistence.Column;
import jakarta.persistence.MappedSuperclass;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

/**
 * ============================================================================
 * PATTERN : TEMPLATE METHOD (AbstractClass)
 * PART    : DocumentGenerator, in the TEMPLATE METHOD box of the diagram
 * ----------------------------------------------------------------------------
 * generate() is final and fixes the order of the steps:
 *     renderHeader() -> renderBody() -> renderFooter() -> export()
 *     (default)         (abstract)      (hook, empty)     (default)
 * Receipt and TaxDocument override only the steps that differ.
 *
 * The project has no PDF library, so export() returns the rendered text and
 * DonationController serves it as a download (the diagram's exportPdf(): File
 * and download()).
 * ============================================================================
 */
@MappedSuperclass
public abstract class DocumentGenerator {

    protected static final String ORGANIZATION = "Tekkeyah Foundation";
    private static final DateTimeFormatter STAMP = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");

    @Column(name = "title")
    protected String title;

    @Column(name = "issued_at", nullable = false)
    protected LocalDateTime issuedAt = LocalDateTime.now();

    protected DocumentGenerator() {}

    protected DocumentGenerator(String title) {
        this.title = title;
    }

    /** The template method. */
    public final String generate() {
        StringBuilder out = new StringBuilder();
        renderHeader(out);
        renderBody(out);
        renderFooter(out);
        return export(out);
    }

    protected void renderHeader(StringBuilder out) {
        out.append(ORGANIZATION).append('\n')
           .append(title).append('\n')
           .append("Issued: ").append(issuedAt.format(STAMP)).append('\n')
           .append("----------------------------------------\n");
    }

    protected abstract void renderBody(StringBuilder out);

    /** Hook: nothing by default. */
    protected void renderFooter(StringBuilder out) {
    }

    protected String export(StringBuilder out) {
        return out.toString();
    }

    public String getTitle() { return title; }

    public LocalDateTime getIssuedAt() { return issuedAt; }
}
