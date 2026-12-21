package com.tekkeyah.pattern.template;

import jakarta.persistence.Column;
import jakarta.persistence.MappedSuperclass;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

/**
 * ============================================================================
 * PATTERN : TEMPLATE METHOD (this class is the AbstractClass)
 * PART    : DocumentGenerator, in the TEMPLATE METHOD box of the diagram
 * ----------------------------------------------------------------------------
 * WHAT IT IS
 *   Every document Tekkeyah hands out (Receipt, TaxDocument, and later
 *   VolunteerCertificate) has the same skeleton: header, body, footer, export.
 *   generate() is final and fixes that order; subclasses only override the
 *   steps that differ, so the letterhead and export code are written once.
 *
 *     generate()  =  renderHeader() -> renderBody() -> renderFooter() -> export()
 *                     (default)        (abstract)      (hook, empty)    (default)
 *
 * HOW IT CONNECTS
 *   - Receipt     overrides renderBody() + renderFooter() (tax-deductible line).
 *   - TaxDocument overrides renderHeader() (donor + tax year) + renderBody()
 *                 (table of receipts).
 *   - It is a JPA @MappedSuperclass, so title / issuedAt are columns of each
 *     subclass table; there is no "document_generators" table.
 *
 * DIFFERENCE FROM THE DIAGRAM
 *   The diagram shows generate(): File and exportPdf(): File. The project has
 *   no PDF library yet, so export() returns the rendered text and the
 *   controller serves it as a download. Swapping in a PDF library means
 *   overriding export() only; no subclass changes.
 *   The render steps receive the StringBuilder they write to instead of
 *   sharing a field, so one document can be rendered by two threads safely.
 * ============================================================================
 */
@MappedSuperclass
public abstract class DocumentGenerator {

    protected static final String ORGANIZATION = "Tekkeyah Foundation";
    private static final DateTimeFormatter STAMP = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");

    @Column(name = "title", nullable = false)
    protected String title;

    @Column(name = "issued_at", nullable = false)
    protected LocalDateTime issuedAt;

    protected DocumentGenerator() {
        this.issuedAt = LocalDateTime.now();
    }

    protected DocumentGenerator(String title) {
        this();
        this.title = title;
    }

    /** The template method: the order of the steps never changes. */
    public final String generate() {
        StringBuilder out = new StringBuilder();
        renderHeader(out);
        renderBody(out);
        renderFooter(out);
        return export(out);
    }

    /** Default letterhead; subclasses may extend it. */
    protected void renderHeader(StringBuilder out) {
        out.append(ORGANIZATION).append('\n')
           .append(title).append('\n')
           .append("Issued: ").append(issuedAt.format(STAMP)).append('\n')
           .append("----------------------------------------\n");
    }

    /** The part that is different for every document. */
    protected abstract void renderBody(StringBuilder out);

    /** Hook: nothing by default. */
    protected void renderFooter(StringBuilder out) {
        // intentionally empty
    }

    /** Final step; stands in for the diagram's exportPdf(). */
    protected String export(StringBuilder out) {
        return out.toString();
    }

    public String getTitle() { return title; }

    public LocalDateTime getIssuedAt() { return issuedAt; }
}
