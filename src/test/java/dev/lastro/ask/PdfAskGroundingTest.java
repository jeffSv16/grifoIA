package dev.lastro.ask;

import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDPage;
import org.apache.pdfbox.pdmodel.PDPageContentStream;
import org.apache.pdfbox.pdmodel.font.PDType1Font;
import org.apache.pdfbox.pdmodel.font.Standard14Fonts;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.web.servlet.MockMvc;

import java.io.ByteArrayOutputStream;
import java.util.List;

import static org.hamcrest.Matchers.allOf;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@DirtiesContext(classMode = DirtiesContext.ClassMode.BEFORE_EACH_TEST_METHOD)
class PdfAskGroundingTest {

    @Autowired
    private MockMvc mvc;

    @Test
    void pdfAskReadsTheDocumentAndDoesNotInventOrDump() throws Exception {
        MockMultipartFile file = new MockMultipartFile(
                "file",
                "curriculo-jeferson-vasselai-atualizado.pdf",
                "application/pdf",
                pdf(List.of(
                        "Jeferson Vasselai Desenvolvedor Full Stack",
                        "04 PROJETOS EM DESTAQUE",
                        "Casal Bank - projeto em desenvolvimento",
                        "05 FORMACAO ACADEMICA",
                        "Bacharelado em Sistemas de Informacao - UNIFEBE (cursando)",
                        "Tecnico em Desenvolvimento de Sistemas - SENAI",
                        "Operador de Tecnologia - Visual Treinamentos"
                ))
        );

        mvc.perform(multipart("/api/documents/file").file(file))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.chunkCount").value(org.hamcrest.Matchers.greaterThanOrEqualTo(1)));

        mvc.perform(post("/api/asks")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"question\":\"Do que se trata?\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("ANSWERED"))
                .andExpect(jsonPath("$.answer").value(containsString("currículo")))
                .andExpect(jsonPath("$.answer").value(containsString("Jeferson Vasselai")))
                .andExpect(jsonPath("$.answer").value(not(containsString("UNIVALI"))))
                .andExpect(jsonPath("$.answer").value(not(containsString("UNIFEBE"))))
                .andExpect(jsonPath("$.answer").value(not(containsString("Casal Bank"))));

        mvc.perform(post("/api/asks")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"question\":\"ele e formado no que?\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("ANSWERED"))
                .andExpect(jsonPath("$.answer").value(allOf(
                        containsString("UNIFEBE"),
                        containsString("SENAI"),
                        not(containsString("UNIVALI")),
                        not(containsString("Casal Bank")),
                        not(containsString("FORMACAO ACADEMICA"))
                )));

        mvc.perform(post("/api/asks")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"question\":\"Qual e o prazo de pagamento do contrato?\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("NO_SOURCE"));
    }

    private static byte[] pdf(List<String> lines) throws Exception {
        try (PDDocument document = new PDDocument();
             ByteArrayOutputStream output = new ByteArrayOutputStream()) {
            PDPage page = new PDPage();
            document.addPage(page);
            try (PDPageContentStream stream = new PDPageContentStream(document, page)) {
                stream.beginText();
                stream.setFont(new PDType1Font(Standard14Fonts.FontName.HELVETICA), 12);
                stream.setLeading(16);
                stream.newLineAtOffset(50, 720);
                for (String line : lines) {
                    stream.showText(line);
                    stream.newLine();
                }
                stream.endText();
            }
            document.save(output);
            return output.toByteArray();
        }
    }
}
