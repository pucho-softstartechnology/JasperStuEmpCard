package com.softstar.jaspercard.controller;

import com.softstar.jaspercard.config.CardProperties;
import com.softstar.jaspercard.dto.EmployeeCard;
import com.softstar.jaspercard.service.CardProblemException;
import com.softstar.jaspercard.service.EmployeeCardService;
import com.softstar.jaspercard.service.TemplateStore;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.jdbc.BadSqlGrammarException;
import org.springframework.test.web.servlet.MockMvc;

import java.sql.SQLException;

import static org.hamcrest.Matchers.containsString;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(controllers = EmployeeCardController.class, properties = "card.api-key=test-key")
@EnableConfigurationProperties(CardProperties.class)
class EmployeeCardControllerTest {

    private static final String DOWNLOAD = "/api/employee-cards/7/download?schoolId=100";

    @Autowired
    private MockMvc mvc;
    @MockBean
    private EmployeeCardService cards;
    @MockBean
    private TemplateStore templates;

    @Test
    void downloadsTheCardAsAPdf() throws Exception {
        EmployeeCard card = new EmployeeCard("DEMO", "A", "EMP-7", "1", "Developer", "a@example.com", null);
        when(cards.designFor(100, null)).thenReturn("one");
        when(cards.card(100, 7)).thenReturn(card);
        when(cards.renderPdf("one", card)).thenReturn(new byte[]{1, 2});
        when(cards.fileName(any(), any())).thenReturn("card.pdf");

        mvc.perform(get(DOWNLOAD).header("X-Api-Key", "test-key"))
                .andExpect(status().isOk())
                .andExpect(content().contentType(MediaType.APPLICATION_PDF))
                .andExpect(header().string("Content-Disposition", containsString("card.pdf")))
                .andExpect(content().bytes(new byte[]{1, 2}));
    }

    @Test
    void refusesARequestWithoutTheKey() throws Exception {
        mvc.perform(get(DOWNLOAD)).andExpect(status().isUnauthorized());
    }

    @Test
    void saysWhenTheEmployeeIsNotFound() throws Exception {
        when(cards.designFor(100, null)).thenReturn("one");
        when(cards.card(100, 7)).thenThrow(new CardProblemException(HttpStatus.NOT_FOUND, "Nobody.", "Check."));
        mvc.perform(get(DOWNLOAD).header("X-Api-Key", "test-key"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.error").value("Nobody."));
    }

    @Test
    void namesAColumnTheDatabaseDoesNotHave() throws Exception {
        when(cards.designFor(100, null)).thenReturn("one");
        when(cards.card(100, 7)).thenThrow(new BadSqlGrammarException("query", "SELECT ...",
                new SQLException("Unknown column 'e.registrationId' in 'field list'")));
        mvc.perform(get(DOWNLOAD).header("X-Api-Key", "test-key"))
                .andExpect(status().isInternalServerError())
                .andExpect(jsonPath("$.error").value(containsString("e.registrationId")));
    }
}
