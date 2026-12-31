package com.softstar.jaspercard.controller;

import com.softstar.jaspercard.config.CardProperties;
import com.softstar.jaspercard.dto.StudentCard;
import com.softstar.jaspercard.service.CardProblemException;
import com.softstar.jaspercard.service.StudentCardService;
import com.softstar.jaspercard.service.TemplateStore;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.dao.DataAccessResourceFailureException;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

import java.net.URI;
import java.util.List;

import static org.hamcrest.Matchers.containsString;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(controllers = StudentCardController.class, properties = "card.api-key=test-key")
@EnableConfigurationProperties(CardProperties.class)
class StudentCardControllerTest {

    private static final String DOWNLOAD = "/api/student-cards/1/download?schoolId=100&batchId=30";

    @Autowired
    private MockMvc mvc;
    @MockBean
    private StudentCardService cards;
    @MockBean
    private TemplateStore templates;

    @Test
    void downloadsTheCardAsAPdf() throws Exception {
        StudentCard card = new StudentCard("DEMO", "A", "SK-1", "KG", "2026-2027", "q", null);
        when(cards.designFor(100, null)).thenReturn("one");
        when(cards.card(100, 30, 1)).thenReturn(card);
        when(cards.renderPdf("one", card)).thenReturn(new byte[]{1, 2});
        when(cards.fileName(any(), any())).thenReturn("card.pdf");

        mvc.perform(withKey(get(DOWNLOAD)))
                .andExpect(status().isOk())
                .andExpect(content().contentType(MediaType.APPLICATION_PDF))
                .andExpect(header().string("Content-Disposition", containsString("card.pdf")))
                .andExpect(content().bytes(new byte[]{1, 2}));
    }

    @Test
    void refusesARequestWithoutTheKey() throws Exception {
        mvc.perform(get(DOWNLOAD)).andExpect(status().isUnauthorized());
        mvc.perform(get(DOWNLOAD).header("X-Api-Key", "wrong")).andExpect(status().isUnauthorized());
        // The key does not belong in a URL
        mvc.perform(get(DOWNLOAD + "&apiKey=test-key")).andExpect(status().isUnauthorized());
    }

    @Test
    void anUnusuallyWrittenPathNeedsTheKeyToo() throws Exception {
        mvc.perform(get(URI.create("/%61pi/student-cards/designs"))).andExpect(status().isUnauthorized());
    }

    @Test
    void saysWhatWentWrongAsJson() throws Exception {
        when(cards.designFor(100, null)).thenThrow(
                new CardProblemException(HttpStatus.CONFLICT, "No design.", "Set one."));
        mvc.perform(withKey(get(DOWNLOAD)))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.error").value("No design."))
                .andExpect(jsonPath("$.whatToDo").value("Set one."))
                .andExpect(jsonPath("$.reference").isNotEmpty());
    }

    @Test
    void saysWhatWentWrongToABrowserAsAnEscapedPage() throws Exception {
        when(cards.designFor(100, null)).thenThrow(
                new CardProblemException(HttpStatus.BAD_REQUEST, "<b>bad</b>", "Fix it."));
        mvc.perform(withKey(get(DOWNLOAD)).accept(MediaType.TEXT_HTML))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentTypeCompatibleWith(MediaType.TEXT_HTML))
                .andExpect(content().string(containsString("&lt;b&gt;bad&lt;/b&gt;")));
    }

    @Test
    void namesTheIdThatIsNotANumberAndTheOneThatIsMissing() throws Exception {
        mvc.perform(withKey(get("/api/student-cards/abc/download?schoolId=100&batchId=30")))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value(containsString("studentId")));
        mvc.perform(withKey(get("/api/student-cards/1/download?schoolId=100")))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value(containsString("batchId")));
    }

    @Test
    void aDatabaseThatIsDownIsNotABug() throws Exception {
        when(cards.designFor(100, null)).thenReturn("one");
        when(cards.card(100, 30, 1)).thenThrow(new DataAccessResourceFailureException("refused"));
        mvc.perform(withKey(get(DOWNLOAD))).andExpect(status().isServiceUnavailable());
    }

    @Test
    void listsTheDesigns() throws Exception {
        when(cards.designs()).thenReturn(List.of("one"));
        mvc.perform(withKey(get("/api/student-cards/designs")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.designs[0]").value("one"));
    }

    private static MockHttpServletRequestBuilder withKey(MockHttpServletRequestBuilder request) {
        return request.header("X-Api-Key", "test-key");
    }
}
