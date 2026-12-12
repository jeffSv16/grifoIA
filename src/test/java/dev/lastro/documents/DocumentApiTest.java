package dev.lastro.documents;

import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDPage;
import org.apache.pdfbox.pdmodel.PDPageContentStream;
import org.apache.pdfbox.pdmodel.font.PDType1Font;
import org.apache.pdfbox.pdmodel.font.Standard14Fonts;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.web.servlet.MockMvc;

import java.io.ByteArrayOutputStream;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
class DocumentApiTest {

    @Autowired
    private MockMvc mvc;

    @Test
    void healthRunsTheLocalProvider() throws Exception {
        mvc.perform(get("/api/health"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.provider").value("local"))
                .andExpect(jsonPath("$.promptVersion").value("lastro-ask-v2"));
    }

    @Test
    void textUploadThenAskCitesTheDocument() throws Exception {
        mvc.perform(post("/api/documents/text")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"title":"Contrato","text":"O prazo de pagamento do contrato e de trinta dias apos a entrega."}
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.chunkCount").value(1));

        mvc.perform(post("/api/asks")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"question\":\"Qual e o prazo de pagamento do contrato?\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("ANSWERED"))
                .andExpect(jsonPath("$.citations[0].documentTitle").value("Contrato"))
                .andExpect(jsonPath("$.citations[0].excerpt").value(org.hamcrest.Matchers.containsString("trinta dias")));
    }

    @Test
    void blankQuestionIsRejected() throws Exception {
        mvc.perform(post("/api/asks")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"question\":\"  \"}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void pdfUploadKeepsTheClause() throws Exception {
        MockMultipartFile file = new MockMultipartFile(
                "file",
                "aditivo.pdf",
                "application/pdf",
                pdf("A multa por atraso e de dois por cento.")
        );

        mvc.perform(multipart("/api/documents/file").file(file))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.title").value("aditivo"))
                .andExpect(jsonPath("$.chunkCount").value(1));
    }

    @Test
    void deletesADocumentAndRecordsAskHistory() throws Exception {
        String body = mvc.perform(post("/api/documents/text")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"title":"Apagar","text":"Clausula unica para exclusao do documento."}
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").isString())
                .andReturn()
                .getResponse()
                .getContentAsString();

        String id = body.replaceAll("(?s).*\"id\"\\s*:\\s*\"([^\"]+)\".*", "$1");

        mvc.perform(post("/api/asks")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"question\":\"O que diz a clausula unica?\"}"))
                .andExpect(status().isOk());

        mvc.perform(get("/api/asks/history"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].question").value("O que diz a clausula unica?"));

        mvc.perform(delete("/api/documents/" + id))
                .andExpect(status().isNoContent());

        mvc.perform(get("/api/documents/" + id))
                .andExpect(status().isNotFound());
    }

    private static byte[] pdf(String text) throws Exception {
        try (PDDocument document = new PDDocument();
             ByteArrayOutputStream output = new ByteArrayOutputStream()) {
            PDPage page = new PDPage();
            document.addPage(page);
            try (PDPageContentStream stream = new PDPageContentStream(document, page)) {
                stream.beginText();
                stream.setFont(new PDType1Font(Standard14Fonts.FontName.HELVETICA), 12);
                stream.newLineAtOffset(50, 700);
                stream.showText(text);
                stream.endText();
            }
            document.save(output);
            return output.toByteArray();
        }
    }
}
