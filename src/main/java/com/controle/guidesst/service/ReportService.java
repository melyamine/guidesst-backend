package com.controle.guidesst.service;

import com.controle.guidesst.entity.Control;
import com.controle.guidesst.entity.ControlLegalReference;
import com.controle.guidesst.entity.ControlResult;
import com.controle.guidesst.entity.ControlResultStatus;
import com.controle.guidesst.entity.Inspection;
import com.controle.guidesst.repository.InspectionRepository;

import com.lowagie.text.Chunk;
import com.lowagie.text.Document;
import com.lowagie.text.DocumentException;
import com.lowagie.text.Element;
import com.lowagie.text.Font;
import com.lowagie.text.FontFactory;
import com.lowagie.text.Image;
import com.lowagie.text.ListItem;
import com.lowagie.text.PageSize;
import com.lowagie.text.Paragraph;
import com.lowagie.text.Phrase;
import com.lowagie.text.Rectangle;
import com.lowagie.text.pdf.PdfPCell;
import com.lowagie.text.pdf.PdfPTable;
import com.lowagie.text.pdf.PdfWriter;

import org.jfree.chart.ChartFactory;
import org.jfree.chart.JFreeChart;
import org.jfree.chart.plot.PlotOrientation;
import org.jfree.data.category.DefaultCategoryDataset;
import org.jfree.data.general.DefaultPieDataset;

import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.awt.Color;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.OffsetDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.NoSuchElementException;
import java.util.stream.Collectors;

/**
 * Génère le rapport d'inspection au format "lettre de mise en demeure"
 * (modèle de l'inspection du travail) suivi d'une annexe "tableau de bord".
 *
 * Les références juridiques sont reprises telles quelles depuis le référentiel
 * (libellé + article) : rien n'est reformulé ni inventé.
 */
@Service
public class ReportService {

    private static final DateTimeFormatter DATE_ONLY = DateTimeFormatter.ofPattern("dd/MM/yyyy");
    private static final DateTimeFormatter TIME_ONLY = DateTimeFormatter.ofPattern("HH 'h' mm");

    private static final String DOTS = "..........................";

    private final InspectionRepository inspectionRepository;
    private final FileStorageService fileStorageService;

    // Polices du courrier (Times, comme le modèle)
    private final Font body = FontFactory.getFont(FontFactory.TIMES_ROMAN, 11);
    private final Font bold = FontFactory.getFont(FontFactory.TIMES_BOLD, 11);
    private final Font boldUnderline = FontFactory.getFont(FontFactory.TIMES_BOLD, 11, Font.UNDERLINE);
    private final Font italic = FontFactory.getFont(FontFactory.TIMES_ITALIC, 11);

    // Polices de l'annexe
    private final Font sectionFont = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 14, Color.decode("#1F4E78"));
    private final Font annexLabel = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 9, Color.BLACK);
    private final Font annexText = FontFactory.getFont(FontFactory.HELVETICA, 9, Color.BLACK);
    private final Font annexSmall = FontFactory.getFont(FontFactory.HELVETICA, 8, Color.GRAY);

    public ReportService(InspectionRepository inspectionRepository, FileStorageService fileStorageService) {
        this.inspectionRepository = inspectionRepository;
        this.fileStorageService = fileStorageService;
    }

    @Transactional(readOnly = true)
    public byte[] generate(Integer inspectionId) {
        Inspection inspection = inspectionRepository.findById(inspectionId)
                .orElseThrow(() -> new NoSuchElementException("Inspection introuvable : " + inspectionId));

        List<ControlResult> results = inspection.getResults();

        List<ControlResult> nonConformes = results.stream()
                .filter(r -> r.getStatus() == ControlResultStatus.NON_CONFORME)
                .sorted(Comparator.comparing((ControlResult r) -> r.getControl().getId()))
                .toList();

        try {
            ByteArrayOutputStream out = new ByteArrayOutputStream();
            Document document = new Document(PageSize.A4, 56, 56, 40, 50);
            PdfWriter.getInstance(document, out);
            document.open();

            addLetter(document, inspection, nonConformes);
            addAnnex(document, results);

            document.close();
            return out.toByteArray();
        } catch (Exception e) {
            throw new IllegalStateException("Échec de la génération du rapport PDF.", e);
        }
    }

    // ------------------------------------------------------------------
    // Lettre (modèle mise en demeure)
    // ------------------------------------------------------------------

    private void addLetter(Document doc, Inspection inspection, List<ControlResult> nonConformes)
            throws DocumentException {

        String usineName = clean(inspection.getUsine().getName());
        String zoneName = clean(inspection.getZone().getName());
        String inspecteur = (inspection.getInspecteur() != null && !inspection.getInspecteur().isBlank())
                ? clean(inspection.getInspecteur()) : null;

        OffsetDateTime letterDate = inspection.getCompletedAt() != null
                ? inspection.getCompletedAt() : OffsetDateTime.now();

        // En-tête officiel (image extraite du modèle)
        Image header = loadHeader();
        if (header != null) {
            header.setSpacingAfter(14);
            doc.add(header);
        }

        // Date
        Paragraph dateLine = new Paragraph("Casablanca,  le " + letterDate.format(DATE_ONLY), bold);
        dateLine.setAlignment(Element.ALIGN_RIGHT);
        dateLine.setSpacingAfter(14);
        doc.add(dateLine);

        // Destinataire
        Paragraph to = new Paragraph(
                "A Monsieur le Directeur Général « " + usineName.toUpperCase(Locale.FRENCH) + " »", bold);
        to.setAlignment(Element.ALIGN_CENTER);
        to.setSpacingAfter(20);
        doc.add(to);

        // Objet
        Paragraph objet = new Paragraph();
        objet.add(new Chunk("Objet ", boldUnderline));
        objet.add(new Chunk(": ", bold));
        objet.add(new Chunk("Mise en demeure avec délai concernant les infractions aux dispositions de la "
                + "loi 65-99 relative au Code du travail et/ou à ses textes d'application.", body));
        objet.setAlignment(Element.ALIGN_JUSTIFIED);
        objet.setSpacingAfter(14);
        doc.add(objet);

        // Agents
        Paragraph agents = new Paragraph("Nous les agents chargés de l'inspection du travail :", body);
        agents.setSpacingAfter(4);
        doc.add(agents);
        doc.add(buildAgentsTable(inspecteur));

        // Préambule légal (texte du modèle)
        Paragraph preamble = new Paragraph(
                "En vertu des compétences qui nous sont attribuées dans le domaine du contrôle de "
                        + "l'application des dispositions législatives et réglementaires relatives au travail "
                        + "conformément à l'article 532 de la loi n° 65-99 susmentionnée et de la constatation "
                        + "des infractions à ces dispositions et de l'envoi des mises en demeure conformément à "
                        + "l'article 539 de la même loi ;", body);
        preamble.setAlignment(Element.ALIGN_JUSTIFIED);
        preamble.setSpacingBefore(10);
        preamble.setSpacingAfter(6);
        doc.add(preamble);

        // Visite
        String address = (inspection.getUsine().getAddress() != null && !inspection.getUsine().getAddress().isBlank())
                ? clean(inspection.getUsine().getAddress()) : DOTS;

        Paragraph visit = new Paragraph();
        visit.add(new Chunk("Et suite à la visite d'inspection effectuée à l'usine « ", body));
        visit.add(new Chunk(usineName.toUpperCase(Locale.FRENCH), bold));
        visit.add(new Chunk(" » situé à " + address + " (zone : " + zoneName + "), le "
                + inspection.getStartedAt().format(DATE_ONLY) + " à "
                + inspection.getStartedAt().format(TIME_ONLY) + " ;", body));
        visit.setAlignment(Element.ALIGN_JUSTIFIED);
        visit.setSpacingAfter(6);
        doc.add(visit);

        Paragraph constat = new Paragraph(
                nonConformes.isEmpty()
                        ? "Aucune infraction n'a été constatée lors de cette visite."
                        : "nous avons constaté les infractions suivantes :",
                body);
        constat.setSpacingAfter(10);
        doc.add(constat);

        // Infractions
        int index = 1;
        for (ControlResult r : nonConformes) {
            addInfraction(doc, index, r);
            index++;
        }

        // Registre de mise en demeure (texte du modèle) : seulement s'il y a des infractions
        if (!nonConformes.isEmpty()) {
            Paragraph h = new Paragraph();
            h.add(new Chunk(index + "- ", bold));
            h.add(new Chunk("Registre de mise en demeure", boldUnderline));
            h.add(new Chunk(" :", bold));
            h.setSpacingBefore(10);
            h.setSpacingAfter(4);
            doc.add(h);

            Paragraph reg = new Paragraph(
                    "Conformément à l'article 536 du code du travail, vous devez ouvrir un registre destiné à "
                            + "l'inscription, par l'agent chargé de l'inspection du travail, des mises en demeure "
                            + "et des observations qui vous sont éventuellement signifiées.", body);
            reg.setAlignment(Element.ALIGN_JUSTIFIED);
            reg.setSpacingAfter(12);
            doc.add(reg);
        }

        // Clôture + signature
        Paragraph fait = new Paragraph("Fait à Casablanca le " + letterDate.format(DATE_ONLY), body);
        fait.setSpacingBefore(10);
        fait.setSpacingAfter(4);
        doc.add(fait);

        Paragraph signature = new Paragraph("Signature", body);
        signature.setIndentationLeft(40);
        signature.setSpacingAfter(24);
        doc.add(signature);

        PdfPTable sig = new PdfPTable(2);
        sig.setWidthPercentage(100);
        sig.addCell(borderless(inspecteur != null ? "M. " + inspecteur : DOTS, italic, Element.ALIGN_CENTER));
        sig.addCell(borderless("", body, Element.ALIGN_CENTER));
        sig.addCell(borderless("Ingénieur chargé de l'inspection du travail", body, Element.ALIGN_CENTER));
        sig.addCell(borderless("Médecin chargé de l'inspection du travail", body, Element.ALIGN_CENTER));
        doc.add(sig);
    }

    private PdfPTable buildAgentsTable(String inspecteur) throws DocumentException {
        PdfPTable t = new PdfPTable(3);
        t.setWidthPercentage(100);
        t.setWidths(new float[]{2.2f, 3.4f, 2.0f});

        t.addCell(underlined("Nom prénom", body, Element.ALIGN_LEFT));
        t.addCell(underlined("Qualité", body, Element.ALIGN_LEFT));
        t.addCell(underlined("N° de la carte professionnelle", body, Element.ALIGN_CENTER));

        t.addCell(underlined(inspecteur != null ? inspecteur : DOTS, body, Element.ALIGN_LEFT));
        t.addCell(underlined("Ingénieur chargé de l'inspection du travail", body, Element.ALIGN_LEFT));
        t.addCell(underlined(DOTS, bold, Element.ALIGN_CENTER));

        t.addCell(underlined("", body, Element.ALIGN_LEFT));
        t.addCell(underlined("Médecin chargé de l'inspection du travail", body, Element.ALIGN_LEFT));
        t.addCell(underlined("", body, Element.ALIGN_CENTER));
        return t;
    }

    private void addInfraction(Document doc, int index, ControlResult r) throws DocumentException {
        Control control = r.getControl();

        // Titre de l'infraction
        Paragraph h = new Paragraph();
        h.add(new Chunk(index + "- " + clean(control.getDomaine()), boldUnderline));
        h.add(new Chunk(" :", bold));
        h.setSpacingBefore(10);
        h.setSpacingAfter(4);
        doc.add(h);

        // Constat de l'inspecteur
        if (notBlank(r.getComment())) {
            doc.add(labelled("Constat : ", r.getComment()));
        }
        if (notBlank(r.getGravite())) {
            doc.add(labelled("Gravité : ", r.getGravite()));
        }

        // Exigence + base juridique
        doc.add(labelled("Exigence réglementaire : ", control.getExigence()));

        if (!control.getLegalReferences().isEmpty()) {
            String refs = control.getLegalReferences().stream()
                    .map(this::formatReference)
                    .collect(Collectors.joining(" ; "));
            Paragraph legal = new Paragraph("et ce conformément à : " + clean(refs), body);
            legal.setAlignment(Element.ALIGN_JUSTIFIED);
            legal.setSpacingAfter(4);
            doc.add(legal);
        }

        doc.add(labelled("Risque encouru : ", control.getRisque()));

        // Mesures correctives
        addBullets(doc, "Mesures correctives :", control.getMesureCorrective());
        // Prévention technique
        addBullets(doc, "Prévention technique :", control.getPreventionTechnique());

        // Photo
        if (r.getPhotoPath() != null) {
            try {
                Path photoFile = fileStorageService.resolve(r.getPhotoPath());
                if (Files.exists(photoFile)) {
                    Image photo = Image.getInstance(photoFile.toString());
                    photo.scaleToFit(230, 170);
                    photo.setAlignment(Element.ALIGN_LEFT);
                    photo.setSpacingBefore(4);
                    photo.setSpacingAfter(6);
                    doc.add(photo);
                }
            } catch (Exception e) {
                doc.add(new Paragraph("(Photo non disponible : " + r.getPhotoPath() + ")", italic));
            }
        }
    }

    /** Libellé exact du référentiel + article, sans reformulation. */
    private String formatReference(ControlLegalReference clr) {
        String label = clr.getLegalReference().getRefLabel();
        String article = clr.getArticle();
        return (article != null && !article.isBlank()) ? label + ", " + article : label;
    }

    private Paragraph labelled(String label, String value) {
        Paragraph p = new Paragraph();
        p.add(new Chunk(label, bold));
        p.add(new Chunk(clean(value), body));
        p.setAlignment(Element.ALIGN_JUSTIFIED);
        p.setSpacingAfter(4);
        return p;
    }

    private void addBullets(Document doc, String title, String raw) throws DocumentException {
        List<String> items = splitItems(raw);
        if (items.isEmpty()) {
            return;
        }
        Paragraph t = new Paragraph(title, bold);
        t.setSpacingAfter(2);
        doc.add(t);

        com.lowagie.text.List list = new com.lowagie.text.List(false, 12);
        list.setListSymbol("\u2022 ");
        list.setIndentationLeft(14);
        for (String item : items) {
            ListItem li = new ListItem(item, body);
            li.setAlignment(Element.ALIGN_JUSTIFIED);
            list.add(li);
        }
        doc.add(list);

        Paragraph spacer = new Paragraph(" ", FontFactory.getFont(FontFactory.TIMES_ROMAN, 3));
        doc.add(spacer);
    }

    /** Les mesures du référentiel sont séparées par ";" : une puce par mesure. */
    private List<String> splitItems(String raw) {
        if (raw == null) {
            return List.of();
        }
        return Arrays.stream(clean(raw).split(";"))
                .map(String::trim)
                .filter(s -> !s.isEmpty())
                .map(s -> Character.toUpperCase(s.charAt(0)) + s.substring(1))
                .toList();
    }

    private Image loadHeader() {
        try (InputStream in = new ClassPathResource("report/header.png").getInputStream()) {
            Image img = Image.getInstance(in.readAllBytes());
            img.scaleToFit(PageSize.A4.getWidth() - 112, 120);
            img.setAlignment(Element.ALIGN_CENTER);
            return img;
        } catch (Exception e) {
            return null; // l'en-tête est optionnel : le rapport reste généré
        }
    }

    // ------------------------------------------------------------------
    // Annexe : tableau de bord
    // ------------------------------------------------------------------

    private void addAnnex(Document doc, List<ControlResult> results) throws DocumentException, IOException {
        doc.newPage();

        Paragraph title = new Paragraph("ANNEXE - SYNTHÈSE DE L'INSPECTION", sectionFont);
        title.setSpacingAfter(12);
        doc.add(title);

        long conforme = results.stream().filter(r -> r.getStatus() == ControlResultStatus.CONFORME).count();
        long nonConforme = results.stream().filter(r -> r.getStatus() == ControlResultStatus.NON_CONFORME).count();
        long nonApplicable = results.stream().filter(r -> r.getStatus() == ControlResultStatus.NON_APPLICABLE).count();
        long total = results.size();
        double taux = total > 0 ? (conforme * 100.0 / total) : 0;

        PdfPTable summary = new PdfPTable(4);
        summary.setWidthPercentage(100);
        summary.setSpacingAfter(12);
        addSummaryCell(summary, "Total évalués", String.valueOf(total));
        addSummaryCell(summary, "Conformes", String.valueOf(conforme));
        addSummaryCell(summary, "Non conformes", String.valueOf(nonConforme));
        addSummaryCell(summary, "Taux de conformité", String.format(Locale.FRENCH, "%.1f %%", taux));
        doc.add(summary);

        if (total == 0) {
            doc.add(new Paragraph("Aucun résultat enregistré pour cette inspection.", annexText));
            return;
        }

        DefaultPieDataset<String> pie = new DefaultPieDataset<>();
        if (conforme > 0) pie.setValue("Conforme (" + conforme + ")", conforme);
        if (nonConforme > 0) pie.setValue("Non conforme (" + nonConforme + ")", nonConforme);
        if (nonApplicable > 0) pie.setValue("Non applicable (" + nonApplicable + ")", nonApplicable);
        JFreeChart pieChart = ChartFactory.createPieChart("Répartition des résultats", pie, true, true, false);
        doc.add(chartToImage(pieChart, 420, 260));

        Map<String, Long> parCategorie = results.stream()
                .filter(r -> r.getStatus() == ControlResultStatus.NON_CONFORME)
                .collect(Collectors.groupingBy(r -> r.getControl().getCategory().getName(), Collectors.counting()));

        if (!parCategorie.isEmpty()) {
            DefaultCategoryDataset bars = new DefaultCategoryDataset();
            parCategorie.forEach((cat, count) -> bars.addValue(count, "Non-conformités", cat));
            JFreeChart barChart = ChartFactory.createBarChart("Non-conformités par catégorie", "Catégorie",
                    "Nombre", bars, PlotOrientation.VERTICAL, false, true, false);
            doc.add(chartToImage(barChart, 480, 260));
        }

        addSimpleList(doc, "Contrôles conformes", results, ControlResultStatus.CONFORME);
        addSimpleList(doc, "Contrôles non applicables", results, ControlResultStatus.NON_APPLICABLE);
    }

    private void addSummaryCell(PdfPTable table, String label, String value) {
        PdfPCell cell = new PdfPCell();
        cell.setPadding(8);
        cell.setBackgroundColor(Color.decode("#F2F2F2"));
        Paragraph p = new Paragraph();
        p.add(new Chunk(value + "\n", FontFactory.getFont(FontFactory.HELVETICA_BOLD, 14, Color.decode("#1F4E78"))));
        p.add(new Chunk(label, annexSmall));
        cell.addElement(p);
        table.addCell(cell);
    }

    private Image chartToImage(JFreeChart chart, int width, int height) throws IOException, DocumentException {
        BufferedImage awt = chart.createBufferedImage(width, height);
        Image image = Image.getInstance(awt, null);
        image.setAlignment(Element.ALIGN_CENTER);
        image.setSpacingAfter(12);
        return image;
    }

    private void addSimpleList(Document doc, String title, List<ControlResult> results, ControlResultStatus status)
            throws DocumentException {
        List<ControlResult> filtered = results.stream().filter(r -> r.getStatus() == status).toList();

        Paragraph section = new Paragraph(title + " (" + filtered.size() + ")", sectionFont);
        section.setSpacingBefore(10);
        section.setSpacingAfter(6);
        doc.add(section);

        if (filtered.isEmpty()) {
            doc.add(new Paragraph("Aucun.", annexText));
            return;
        }

        PdfPTable table = new PdfPTable(2);
        table.setWidthPercentage(100);
        table.setWidths(new float[]{1, 3});

        PdfPCell h1 = new PdfPCell(new Phrase("Domaine", annexLabel));
        PdfPCell h2 = new PdfPCell(new Phrase("Question", annexLabel));
        h1.setBackgroundColor(Color.decode("#F2F2F2"));
        h2.setBackgroundColor(Color.decode("#F2F2F2"));
        table.addCell(h1);
        table.addCell(h2);

        for (ControlResult r : filtered) {
            table.addCell(new Phrase(clean(r.getControl().getDomaine()), annexText));
            table.addCell(new Phrase(clean(r.getControl().getQuestion()), annexText));
        }
        doc.add(table);
    }

    // ------------------------------------------------------------------
    // Utilitaires
    // ------------------------------------------------------------------

    private PdfPCell underlined(String text, Font font, int align) {
        PdfPCell c = new PdfPCell(new Phrase(clean(text), font));
        c.setBorder(Rectangle.BOTTOM);
        c.setBorderWidth(0.5f);
        c.setHorizontalAlignment(align);
        c.setPadding(4);
        return c;
    }

    private PdfPCell borderless(String text, Font font, int align) {
        PdfPCell c = new PdfPCell(new Phrase(clean(text), font));
        c.setBorder(Rectangle.NO_BORDER);
        c.setHorizontalAlignment(align);
        c.setPadding(4);
        return c;
    }

    private boolean notBlank(String s) {
        return s != null && !s.isBlank();
    }

    /** Les polices PDF standard (Cp1252) n'ont pas ces symboles : on les remplace. */
    private String clean(String s) {
        if (s == null) {
            return "";
        }
        return s.replace("≥", ">=").replace("≤", "<=").replace("→", "->");
    }
}